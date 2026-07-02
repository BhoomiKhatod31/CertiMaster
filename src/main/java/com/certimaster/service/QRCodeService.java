package com.certimaster.service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

import org.slf4j.Logger;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import com.certimaster.model.Recipient;
import com.certimaster.util.LoggerUtil;

/**
 * Generates QR code images (via ZXing) that encode recipient verification
 * data: recipient name, certificate ID, and a verification URL.
 */
public class QRCodeService {

    private static final Logger LOGGER = LoggerUtil.getLogger(QRCodeService.class);

    /**
     * Builds the verification payload text encoded into a recipient's QR
     * code: name, certificate ID, and a verification URL built from the
     * given base URL and the recipient's unique ID.
     *
     * @param recipient           the recipient the certificate belongs to
     * @param verificationUrlBase the base verification URL (ID is appended)
     * @return the text to encode in the QR code
     */
    public String buildVerificationContent(Recipient recipient, String verificationUrlBase) {
        if (recipient == null) {
            return "";
        }
        String base = verificationUrlBase == null ? "" : verificationUrlBase.replaceAll("/$", "");
        String url = base.isBlank() ? "" : base + "/" + recipient.getUniqueId();
        return "Name: " + recipient.getName() + System.lineSeparator()
                + "Certificate ID: " + recipient.getUniqueId() + System.lineSeparator()
                + "Verify: " + url;
    }

    /**
     * Generates a square QR code image encoding the given text content.
     *
     * @param content the text to encode
     * @param sizePx  the width and height of the generated image, in pixels
     * @return the rendered QR code image
     * @throws IOException if QR generation fails
     */
    public BufferedImage generateQrImage(String content, int sizePx) throws IOException {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("QR content must not be blank");
        }
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 1);

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
            BufferedImage image = MatrixToImageWriter.toBufferedImage(matrix);
            LOGGER.debug("Generated {}x{} QR code", sizePx, sizePx);
            return image;
        } catch (WriterException e) {
            LOGGER.error("Failed to generate QR code: {}", e.getMessage(), e);
            throw new IOException("Failed to generate QR code", e);
        }
    }
}
