package com.certimaster.util;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.slf4j.Logger;

import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;

/**
 * Image manipulation helpers used for signature and watermark overlays,
 * thumbnail generation for the recipient preview, and conversion between
 * AWT {@link BufferedImage} and JavaFX {@link Image} representations.
 */
public final class ImageUtil {

    private static final Logger LOGGER = LoggerUtil.getLogger(ImageUtil.class);

    private ImageUtil() {
        // Static utility class - not instantiable.
    }

    /**
     * Loads an image file (PNG, JPG, etc.) from disk.
     *
     * @param file the image file to load
     * @return the loaded image
     * @throws IOException if the file cannot be read or decoded
     */
    public static BufferedImage loadImage(Path file) throws IOException {
        BufferedImage image = ImageIO.read(file.toFile());
        if (image == null) {
            throw new IOException("Unsupported or corrupt image file: " + file);
        }
        return image;
    }

    /**
     * Saves a {@link BufferedImage} as a PNG file, creating parent
     * directories as needed.
     *
     * @param image the image to save
     * @param file  the destination file
     * @throws IOException if the write fails
     */
    public static void saveAsPng(BufferedImage image, Path file) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        if (!ImageIO.write(image, "png", file.toFile())) {
            throw new IOException("No PNG writer available for image");
        }
    }

    /**
     * Resizes an image to the given target dimensions using bicubic
     * interpolation, preserving the ARGB color model (transparency-safe).
     *
     * @param source       the source image
     * @param targetWidth  the desired width in pixels
     * @param targetHeight the desired height in pixels
     * @return a new, resized image
     */
    public static BufferedImage resize(BufferedImage source, int targetWidth, int targetHeight) {
        if (targetWidth <= 0 || targetHeight <= 0) {
            throw new IllegalArgumentException("Target dimensions must be positive");
        }
        BufferedImage resized = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = resized.createGraphics();
        try {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2d.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        } finally {
            g2d.dispose();
        }
        return resized;
    }

    /**
     * Resizes an image proportionally so that it fits within the given
     * bounding box, preserving aspect ratio.
     *
     * @param source    the source image
     * @param maxWidth  the maximum allowed width
     * @param maxHeight the maximum allowed height
     * @return a new, proportionally-resized image
     */
    public static BufferedImage resizeToFit(BufferedImage source, int maxWidth, int maxHeight) {
        double scale = Math.min((double) maxWidth / source.getWidth(), (double) maxHeight / source.getHeight());
        int newWidth = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int newHeight = Math.max(1, (int) Math.round(source.getHeight() * scale));
        return resize(source, newWidth, newHeight);
    }

    /**
     * Returns a copy of the given image with its overall opacity scaled by
     * the given factor (0.0 = fully transparent, 1.0 = unchanged).
     * Commonly used for signature and watermark opacity control.
     *
     * @param source  the source image
     * @param opacity the opacity multiplier, clamped to [0.0, 1.0]
     * @return a new image with adjusted opacity
     */
    public static BufferedImage adjustOpacity(BufferedImage source, double opacity) {
        double clamped = Math.max(0.0, Math.min(1.0, opacity));
        BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = result.createGraphics();
        try {
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) clamped));
            g2d.drawImage(source, 0, 0, null);
        } finally {
            g2d.dispose();
        }
        return result;
    }

    /**
     * Draws an overlay image (e.g. a signature, watermark, or QR code) on
     * top of a base image at the given position, both dimensions expressed
     * in pixels of the base image's coordinate space.
     *
     * @param base    the base image to draw onto (not mutated; a copy is returned)
     * @param overlay the overlay image to composite
     * @param x       the x-coordinate (top-left) at which to place the overlay
     * @param y       the y-coordinate (top-left) at which to place the overlay
     * @return a new image with the overlay composited onto the base
     */
    public static BufferedImage overlay(BufferedImage base, BufferedImage overlay, int x, int y) {
        BufferedImage result = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = result.createGraphics();
        try {
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.drawImage(base, 0, 0, null);
            g2d.drawImage(overlay, x, y, null);
        } finally {
            g2d.dispose();
        }
        return result;
    }

    /**
     * Crops a rectangular region out of the given image.
     *
     * @param source the source image
     * @param x      the left edge of the crop region
     * @param y      the top edge of the crop region
     * @param width  the width of the crop region
     * @param height the height of the crop region
     * @return a new image containing only the cropped region
     */
    public static BufferedImage crop(BufferedImage source, int x, int y, int width, int height) {
        int clampedX = Math.max(0, Math.min(x, source.getWidth() - 1));
        int clampedY = Math.max(0, Math.min(y, source.getHeight() - 1));
        int clampedWidth = Math.max(1, Math.min(width, source.getWidth() - clampedX));
        int clampedHeight = Math.max(1, Math.min(height, source.getHeight() - clampedY));
        return source.getSubimage(clampedX, clampedY, clampedWidth, clampedHeight);
    }

    /**
     * Converts an AWT {@link BufferedImage} to a JavaFX {@link Image} for
     * display in the UI (e.g. certificate preview panes).
     *
     * @param image the AWT image to convert
     * @return the equivalent JavaFX image
     */
    public static Image toFxImage(BufferedImage image) {
        return SwingFXUtils.toFXImage(image, null);
    }

    /**
     * Converts a JavaFX {@link Image} to an AWT {@link BufferedImage},
     * for example prior to compositing with watermarks or exporting via PDFBox.
     *
     * @param image the JavaFX image to convert
     * @return the equivalent AWT image
     */
    public static BufferedImage fromFxImage(Image image) {
        return SwingFXUtils.fromFXImage(image, null);
    }

    /**
     * Encodes a {@link WritableImage} snapshot as PNG bytes, useful when
     * capturing a live preview node for export.
     *
     * @param image the JavaFX image to encode
     * @return PNG-encoded bytes
     * @throws IOException if encoding fails
     */
    public static byte[] toPngBytes(WritableImage image) throws IOException {
        BufferedImage buffered = fromFxImage(image);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (!ImageIO.write(buffered, "png", out)) {
            throw new IOException("No PNG writer available for image");
        }
        return out.toByteArray();
    }

    /**
     * Encodes a {@link BufferedImage} directly to PNG bytes (no JavaFX
     * conversion). Used when embedding overlays (QR codes, signatures) as
     * base64 data URIs inside generated SVG markup.
     *
     * @param image the image to encode
     * @return PNG-encoded bytes
     * @throws IOException if encoding fails
     */
    public static byte[] encodeToPngBytes(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", out)) {
            throw new IOException("No PNG writer available for image");
        }
        return out.toByteArray();
    }

    /**
     * Decodes PNG/JPEG bytes into a {@link BufferedImage}.
     *
     * @param bytes the encoded image bytes
     * @return the decoded image
     * @throws IOException if decoding fails
     */
    public static BufferedImage fromBytes(byte[] bytes) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        if (image == null) {
            throw new IOException("Unable to decode image bytes");
        }
        return image;
    }
}
