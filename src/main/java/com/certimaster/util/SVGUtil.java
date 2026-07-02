package com.certimaster.util;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.batik.transcoder.TranscoderException;
import org.apache.batik.transcoder.TranscoderInput;
import org.apache.batik.transcoder.TranscoderOutput;
import org.apache.batik.transcoder.image.PNGTranscoder;
import org.slf4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Helper methods for working with SVG certificate templates: loading and
 * saving SVG source, validating well-formedness, replacing
 * {@code {{PLACEHOLDER}}} tokens with recipient data, reading intrinsic
 * dimensions, and rasterizing SVG content to a {@link BufferedImage} via
 * Apache Batik.
 */
public final class SVGUtil {

    private static final Logger LOGGER = LoggerUtil.getLogger(SVGUtil.class);

    /** Matches placeholder tokens of the form {@code {{TOKEN_NAME}}}. */
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{\\s*([A-Za-z0-9_]+)\\s*\\}\\}");

    private SVGUtil() {
        // Static utility class - not instantiable.
    }

    /**
     * Loads the raw text content of an SVG file.
     *
     * @param svgFile the SVG file to load
     * @return the SVG markup as a string
     * @throws IOException if the file cannot be read
     */
    public static String loadSvg(Path svgFile) throws IOException {
        return Files.readString(svgFile, StandardCharsets.UTF_8);
    }

    /**
     * Writes SVG markup to a file, creating parent directories as needed.
     *
     * @param svgFile the destination file
     * @param content the SVG markup to write
     * @throws IOException if the write fails
     */
    public static void saveSvg(Path svgFile, String content) throws IOException {
        if (svgFile.getParent() != null) {
            Files.createDirectories(svgFile.getParent());
        }
        Files.writeString(svgFile, content, StandardCharsets.UTF_8);
    }

    /**
     * Validates that the given content is well-formed XML with an
     * {@code <svg>} root element (namespace-agnostic check on the local
     * element name, so both namespaced and non-namespaced SVG documents
     * are accepted).
     *
     * @param svgContent the SVG markup to validate
     * @return {@code true} if the content is well-formed SVG
     */
    public static boolean isValidSvg(String svgContent) {
        if (svgContent == null || svgContent.isBlank()) {
            return false;
        }
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setNamespaceAware(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(new ByteArrayInputStream(svgContent.getBytes(StandardCharsets.UTF_8)));
            Element root = document.getDocumentElement();
            return root != null && "svg".equalsIgnoreCase(root.getLocalName());
        } catch (Exception e) {
            LOGGER.warn("SVG validation failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Extracts every {@code {{PLACEHOLDER}}} token name present in the
     * given SVG content (without the surrounding braces).
     *
     * @param svgContent the SVG markup to scan
     * @return the set of placeholder token names found, in first-seen order
     */
    public static java.util.Set<String> extractPlaceholders(String svgContent) {
        java.util.Set<String> found = new java.util.LinkedHashSet<>();
        if (svgContent == null) {
            return found;
        }
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(svgContent);
        while (matcher.find()) {
            found.add(matcher.group(1));
        }
        return found;
    }

    /**
     * Replaces every {@code {{PLACEHOLDER}}} token in the SVG content with
     * the corresponding value from the given map (keys compared
     * case-insensitively). Placeholders with no matching key are left
     * untouched in the output.
     *
     * @param svgContent the SVG markup containing placeholders
     * @param values     a map of placeholder name (without braces) to replacement text
     * @return the SVG markup with all matched placeholders substituted
     */
    public static String replacePlaceholders(String svgContent, Map<String, String> values) {
        if (svgContent == null) {
            return "";
        }
        if (values == null || values.isEmpty()) {
            return svgContent;
        }

        Map<String, String> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            normalized.put(entry.getKey().toUpperCase(), entry.getValue() == null ? "" : entry.getValue());
        }

        Matcher matcher = PLACEHOLDER_PATTERN.matcher(svgContent);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String token = matcher.group(1).toUpperCase();
            String replacement = normalized.getOrDefault(token, matcher.group(0));
            matcher.appendReplacement(result, Matcher.quoteReplacement(escapeXml(replacement)));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /**
     * Escapes XML special characters ({@code & < > " '}) in a string so it
     * can be safely inserted into SVG/XML text content or attributes.
     *
     * @param text the raw text to escape
     * @return the XML-escaped text
     */
    public static String escapeXml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    /**
     * Rasterizes SVG markup to a PNG-encoded {@link BufferedImage} using
     * Apache Batik, at the requested pixel dimensions.
     *
     * @param svgContent the SVG markup to render
     * @param width      the desired output width in pixels
     * @param height     the desired output height in pixels
     * @return the rasterized image
     * @throws IOException if rendering fails
     */
    public static BufferedImage rasterize(String svgContent, float width, float height) throws IOException {
        try {
            PNGTranscoder transcoder = new PNGTranscoder();
            transcoder.addTranscodingHint(PNGTranscoder.KEY_WIDTH, width);
            transcoder.addTranscodingHint(PNGTranscoder.KEY_HEIGHT, height);

            TranscoderInput input = new TranscoderInput(
                    new ByteArrayInputStream(svgContent.getBytes(StandardCharsets.UTF_8)));
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            TranscoderOutput output = new TranscoderOutput(outputStream);

            transcoder.transcode(input, output);
            outputStream.flush();

            return ImageIO.read(new ByteArrayInputStream(outputStream.toByteArray()));
        } catch (TranscoderException e) {
            LOGGER.error("Failed to rasterize SVG: {}", e.getMessage(), e);
            throw new IOException("Failed to rasterize SVG content", e);
        }
    }

    /**
     * Attempts to read the {@code width}/{@code height} (or, failing that,
     * the {@code viewBox}) attributes from the root {@code <svg>} element.
     *
     * @param svgContent the SVG markup to inspect
     * @return a two-element array {@code [width, height]} in pixels, or {@code [800, 600]} if undetermined
     */
    public static double[] extractDimensions(String svgContent) {
        double[] fallback = {800.0, 600.0};
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setNamespaceAware(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(new ByteArrayInputStream(svgContent.getBytes(StandardCharsets.UTF_8)));
            Element root = document.getDocumentElement();

            String widthAttr = root.getAttribute("width").replaceAll("[^0-9.]", "");
            String heightAttr = root.getAttribute("height").replaceAll("[^0-9.]", "");

            if (!widthAttr.isBlank() && !heightAttr.isBlank()) {
                return new double[] {Double.parseDouble(widthAttr), Double.parseDouble(heightAttr)};
            }

            String viewBox = root.getAttribute("viewBox");
            if (!viewBox.isBlank()) {
                String[] parts = viewBox.trim().split("\\s+");
                if (parts.length == 4) {
                    return new double[] {Double.parseDouble(parts[2]), Double.parseDouble(parts[3])};
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Could not determine SVG dimensions, using fallback: {}", e.getMessage());
        }
        return fallback;
    }
}
