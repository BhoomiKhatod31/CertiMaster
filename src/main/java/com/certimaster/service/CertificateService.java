package com.certimaster.service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.slf4j.Logger;

import com.certimaster.model.Certificate;
import com.certimaster.model.GenerationOptions;
import com.certimaster.model.Recipient;
import com.certimaster.util.FileUtil;
import com.certimaster.util.ImageUtil;
import com.certimaster.util.LoggerUtil;
import com.certimaster.util.SVGUtil;

/**
 * Core certificate generation pipeline. For a given recipient and SVG
 * template, this service:
 * <ol>
 *   <li>Replaces {@code {{PLACEHOLDER}}} tokens with the recipient's data</li>
 *   <li>Optionally injects a QR code, digital signature, and/or watermark
 *       directly into the SVG markup as embedded base64 {@code <image>}/{@code <text>} elements</li>
 *   <li>Exports the result as SVG, rasterized PNG, or a single-page PDF</li>
 * </ol>
 * Overlays are injected into the SVG text itself (rather than composited
 * onto a raster image) so that SVG-format exports also carry the QR code,
 * signature, and watermark, not just PNG/PDF exports.
 */
public class CertificateService {

    private static final Logger LOGGER = LoggerUtil.getLogger(CertificateService.class);

    private final QRCodeService qrCodeService;
    private final PDFService pdfService;

    public CertificateService(QRCodeService qrCodeService, PDFService pdfService) {
        this.qrCodeService = qrCodeService;
        this.pdfService = pdfService;
    }

    /**
     * Generates a single certificate for one recipient.
     *
     * @param recipient      the recipient to generate a certificate for
     * @param templateContent the raw SVG template markup
     * @param templatePath   the path of the template file (recorded on the result, for audit purposes)
     * @param options        format and overlay configuration
     * @param outputDir      the directory to write the generated file into
     * @return a {@link Certificate} describing the outcome (success or failure)
     */
    public Certificate generate(Recipient recipient, String templateContent, String templatePath,
                                 GenerationOptions options, Path outputDir) {
        Certificate certificate = new Certificate(recipient, templatePath, options.getFormat());

        try {
            Map<String, String> placeholders = buildPlaceholderMap(recipient);
            String replaced = SVGUtil.replacePlaceholders(templateContent, placeholders);
            String withOverlays = injectOverlays(replaced, options, recipient);

            FileUtil.ensureDirectoryExists(outputDir);
            String baseName = FileUtil.sanitizeFileName(recipient.getName() + "_" + recipient.getUniqueId());
            String fileName = FileUtil.generateUniqueFileName(baseName, options.getFormat().getExtension());
            Path outputFile = outputDir.resolve(fileName);

            switch (options.getFormat()) {
                case SVG -> SVGUtil.saveSvg(outputFile, withOverlays);
                case PNG -> {
                    BufferedImage image = rasterize(withOverlays);
                    ImageUtil.saveAsPng(image, outputFile);
                }
                case PDF -> {
                    BufferedImage image = rasterize(withOverlays);
                    pdfService.exportCertificate(image, outputFile);
                }
            }

            certificate.markSuccess(outputFile.toAbsolutePath().toString());
            LOGGER.info("Generated certificate for {} -> {}", recipient.getUniqueId(), outputFile);
        } catch (Exception e) {
            certificate.markFailure(LoggerUtil.formatError(e));
            LOGGER.error("Failed to generate certificate for {}: {}", recipient.getUniqueId(), e.getMessage(), e);
        }

        return certificate;
    }

    /**
     * Generates certificates for a batch of recipients, invoking a
     * callback after each one completes (for progress UI) and honoring a
     * cancellation check between recipients.
     *
     * @param recipients      the recipients to generate certificates for
     * @param templateContent the raw SVG template markup
     * @param templatePath    the path of the template file
     * @param options         format and overlay configuration
     * @param outputDir       the directory to write generated files into
     * @param onCertificateComplete callback invoked after each certificate is processed; may be {@code null}
     * @param cancelledSupplier    checked before each recipient; if it returns {@code true}, generation stops early; may be {@code null}
     * @return the list of {@link Certificate} results produced before completion or cancellation
     */
    public List<Certificate> generateBatch(List<Recipient> recipients, String templateContent, String templatePath,
                                            GenerationOptions options, Path outputDir,
                                            Consumer<Certificate> onCertificateComplete,
                                            BooleanSupplier cancelledSupplier) {
        List<Certificate> results = new ArrayList<>();

        for (Recipient recipient : recipients) {
            if (cancelledSupplier != null && cancelledSupplier.getAsBoolean()) {
                LOGGER.info("Batch generation cancelled after {} of {} recipient(s)", results.size(), recipients.size());
                break;
            }
            Certificate certificate = generate(recipient, templateContent, templatePath, options, outputDir);
            results.add(certificate);
            if (onCertificateComplete != null) {
                onCertificateComplete.accept(certificate);
            }
        }

        return results;
    }

    /**
     * Renders a certificate for preview purposes only: placeholder
     * replacement and overlay injection are applied and the result is
     * rasterized to an in-memory image, but nothing is written to disk.
     *
     * @param recipient       the recipient to preview
     * @param templateContent the raw SVG template markup
     * @param options         format and overlay configuration (format is ignored for preview; always rasterized)
     * @return the rendered preview image
     * @throws IOException if rendering fails
     */
    public BufferedImage renderPreview(Recipient recipient, String templateContent, GenerationOptions options) throws IOException {
        Map<String, String> placeholders = buildPlaceholderMap(recipient);
        String replaced = SVGUtil.replacePlaceholders(templateContent, placeholders);
        String withOverlays = injectOverlays(replaced, options, recipient);
        return rasterize(withOverlays);
    }

    private BufferedImage rasterize(String svg) throws IOException {
        double[] dims = SVGUtil.extractDimensions(svg);
        return SVGUtil.rasterize(svg, (float) dims[0], (float) dims[1]);
    }

    private Map<String, String> buildPlaceholderMap(Recipient recipient) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("NAME", recipient.getName());
        map.put("COLLEGE", recipient.getCollege());
        map.put("RANK", recipient.getRank());
        map.put("DEPARTMENT", recipient.getDepartment());
        map.put("EVENT", recipient.getEvent());
        map.put("CERTIFICATE_TYPE", recipient.getCertificateType());
        map.put("DATE", recipient.getDate());
        map.put("ID", recipient.getUniqueId());
        map.put("EMAIL", recipient.getEmail());
        return map;
    }

    // ===================== overlay injection =====================

    private String injectOverlays(String svg, GenerationOptions options, Recipient recipient) throws IOException {
        double[] dims = SVGUtil.extractDimensions(svg);
        double width = dims[0];
        double height = dims[1];

        StringBuilder overlay = new StringBuilder();

        if (options.isIncludeWatermark() && !options.getWatermarkText().isBlank()) {
            overlay.append(buildWatermarkFragment(options.getWatermarkText(), width, height, options.getWatermarkOpacity()));
        }

        if (options.isIncludeSignature() && !options.getSignatureImagePath().isBlank()) {
            overlay.append(buildSignatureFragment(options, height));
        }

        if (options.isIncludeQrCode()) {
            String content = qrCodeService.buildVerificationContent(recipient, options.getVerificationUrlBase());
            overlay.append(buildQrFragment(content, options.getQrSizePx(), width, height));
        }

        if (overlay.isEmpty()) {
            return svg;
        }

        int insertAt = svg.toLowerCase(Locale.ROOT).lastIndexOf("</svg>");
        if (insertAt < 0) {
            return svg + overlay;
        }
        return svg.substring(0, insertAt) + overlay + svg.substring(insertAt);
    }

    private String buildQrFragment(String content, int sizePx, double svgWidth, double svgHeight) throws IOException {
        BufferedImage qrImage = qrCodeService.generateQrImage(content, sizePx);
        String base64 = Base64.getEncoder().encodeToString(ImageUtil.encodeToPngBytes(qrImage));

        double margin = 20;
        double x = svgWidth - sizePx - margin;
        double y = svgHeight - sizePx - margin;

        return String.format(Locale.ROOT,
                "<image x=\"%.2f\" y=\"%.2f\" width=\"%d\" height=\"%d\" href=\"data:image/png;base64,%s\" preserveAspectRatio=\"xMidYMid meet\" />",
                x, y, sizePx, sizePx, base64);
    }

    private String buildSignatureFragment(GenerationOptions options, double svgHeight) throws IOException {
        BufferedImage signature = ImageUtil.loadImage(Path.of(options.getSignatureImagePath()));
        BufferedImage resized = ImageUtil.resizeToFit(signature, options.getSignatureWidthPx(), options.getSignatureWidthPx());
        if (options.getSignatureOpacity() < 1.0) {
            resized = ImageUtil.adjustOpacity(resized, options.getSignatureOpacity());
        }
        String base64 = Base64.getEncoder().encodeToString(ImageUtil.encodeToPngBytes(resized));

        double margin = 40;
        double x = margin;
        double y = svgHeight - resized.getHeight() - margin;

        return String.format(Locale.ROOT,
                "<image x=\"%.2f\" y=\"%.2f\" width=\"%d\" height=\"%d\" href=\"data:image/png;base64,%s\" preserveAspectRatio=\"xMidYMid meet\" />",
                x, y, resized.getWidth(), resized.getHeight(), base64);
    }

    private String buildWatermarkFragment(String text, double svgWidth, double svgHeight, double opacity) {
        double cx = svgWidth / 2.0;
        double cy = svgHeight / 2.0;
        double fontSize = svgWidth * 0.08;

        return String.format(Locale.ROOT,
                "<text x=\"%.2f\" y=\"%.2f\" font-size=\"%.2f\" fill=\"#888888\" fill-opacity=\"%.2f\" "
                        + "text-anchor=\"middle\" font-family=\"Arial, sans-serif\" font-weight=\"bold\" "
                        + "transform=\"rotate(-30 %.2f %.2f)\">%s</text>",
                cx, cy, fontSize, opacity, cx, cy, SVGUtil.escapeXml(text));
    }
}
