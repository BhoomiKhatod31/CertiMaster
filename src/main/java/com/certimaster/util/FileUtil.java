package com.certimaster.util;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.slf4j.Logger;

/**
 * General-purpose filesystem helper methods shared across services:
 * directory creation, file copying, extension handling, unique filename
 * generation, and directory listing/filtering.
 * <p>
 * This class is stateless and thread-safe; all methods are static.
 * </p>
 */
public final class FileUtil {

    private static final Logger LOGGER = LoggerUtil.getLogger(FileUtil.class);
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private FileUtil() {
        // Static utility class - not instantiable.
    }

    /**
     * Ensures the given directory exists, creating it (and any missing
     * parent directories) if necessary.
     *
     * @param directory the directory path to ensure exists
     * @throws IOException if the directory cannot be created
     */
    public static void ensureDirectoryExists(Path directory) throws IOException {
        if (directory == null) {
            throw new IllegalArgumentException("Directory path must not be null");
        }
        if (Files.notExists(directory)) {
            Files.createDirectories(directory);
            LOGGER.info("Created directory: {}", directory.toAbsolutePath());
        }
    }

    /**
     * Copies a source file to a destination path, overwriting any existing
     * file and creating parent directories as needed.
     *
     * @param source      the file to copy
     * @param destination the target location
     * @throws IOException if the copy fails
     */
    public static void copyFile(Path source, Path destination) throws IOException {
        if (source == null || destination == null) {
            throw new IllegalArgumentException("Source and destination must not be null");
        }
        if (destination.getParent() != null) {
            ensureDirectoryExists(destination.getParent());
        }
        Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
        LOGGER.debug("Copied {} -> {}", source, destination);
    }

    /**
     * Deletes a file if it exists. Silently returns {@code false} if the
     * file did not exist; does not throw for a missing file.
     *
     * @param file the file to delete
     * @return {@code true} if a file was deleted, {@code false} if it did not exist
     * @throws IOException if deletion fails for a reason other than "file missing"
     */
    public static boolean deleteIfExists(Path file) throws IOException {
        if (file == null) {
            return false;
        }
        boolean deleted = Files.deleteIfExists(file);
        if (deleted) {
            LOGGER.debug("Deleted file: {}", file);
        }
        return deleted;
    }

    /**
     * Returns the file extension (without the leading dot), lower-cased,
     * or an empty string if the file has no extension.
     *
     * @param fileName the file name or path string
     * @return the lower-cased extension, or "" if none
     */
    public static String getExtension(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dotIndex + 1).toLowerCase();
    }

    /**
     * Returns the file name without its extension.
     *
     * @param fileName the file name or path string
     * @return the base name without extension
     */
    public static String getBaseName(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dotIndex = fileName.lastIndexOf('.');
        return dotIndex < 0 ? fileName : fileName.substring(0, dotIndex);
    }

    /**
     * Generates a unique, filesystem-safe file name using a sanitized base
     * name, a timestamp, and the given extension. Used to avoid collisions
     * when bulk-generating certificates for many recipients.
     *
     * @param baseName  a human-readable base (e.g. recipient name or unique ID)
     * @param extension the desired extension (without the leading dot)
     * @return a unique file name, e.g. {@code "john_doe_20260701_143210.png"}
     */
    public static String generateUniqueFileName(String baseName, String extension) {
        String safeBase = sanitizeFileName(baseName);
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        String safeExtension = extension == null ? "" : extension.replaceFirst("^\\.", "");
        return safeBase + "_" + timestamp + "." + safeExtension;
    }

    /**
     * Replaces characters that are unsafe for file names (on Windows,
     * macOS, or Linux) with underscores, and trims the result.
     *
     * @param name the raw name to sanitize
     * @return a filesystem-safe version of the name
     */
    public static String sanitizeFileName(String name) {
        if (name == null || name.isBlank()) {
            return "certificate";
        }
        String sanitized = name.trim()
                .replaceAll("[\\\\/:*?\"<>|]", "_")
                .replaceAll("\\s+", "_");
        return sanitized.isBlank() ? "certificate" : sanitized;
    }

    /**
     * Lists all regular files in a directory whose extension matches one
     * of the given extensions (case-insensitive, without leading dots).
     * Non-recursive.
     *
     * @param directory  the directory to scan
     * @param extensions extensions to include, e.g. {@code "csv"}, {@code "svg"}
     * @return a list of matching file paths; empty if the directory does not exist
     */
    public static List<Path> listFilesByExtension(Path directory, String... extensions) {
        if (directory == null || Files.notExists(directory) || !Files.isDirectory(directory)) {
            return List.of();
        }
        List<String> wanted = List.of(extensions).stream().map(String::toLowerCase).collect(Collectors.toList());
        try (Stream<Path> stream = Files.list(directory)) {
            return stream.filter(Files::isRegularFile)
                    .filter(p -> wanted.contains(getExtension(p.getFileName().toString())))
                    .collect(Collectors.toList());
        } catch (IOException e) {
            LOGGER.error("Failed to list files in directory {}: {}", directory, e.getMessage(), e);
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Returns {@code true} if the given path exists and is readable.
     *
     * @param path the path to check
     * @return {@code true} if the file exists and is readable
     */
    public static boolean isReadable(Path path) {
        return path != null && Files.isReadable(path);
    }

    /**
     * Reads the entire content of a text file as a UTF-8 string.
     *
     * @param file the file to read
     * @return the file's content
     * @throws IOException if the file cannot be read
     */
    public static String readTextFile(Path file) throws IOException {
        return Files.readString(file, java.nio.charset.StandardCharsets.UTF_8);
    }

    /**
     * Writes the given text content to a file as UTF-8, creating parent
     * directories as needed and overwriting any existing content.
     *
     * @param file    the target file
     * @param content the text content to write
     * @throws IOException if the write fails
     */
    public static void writeTextFile(Path file, String content) throws IOException {
        if (file.getParent() != null) {
            ensureDirectoryExists(file.getParent());
        }
        Files.writeString(file, content, java.nio.charset.StandardCharsets.UTF_8);
    }

    /**
     * Returns the size of a file in bytes, or -1 if it does not exist.
     *
     * @param file the file to inspect
     * @return the size in bytes, or -1 if not found
     */
    public static long sizeOf(Path file) {
        try {
            return Files.size(file);
        } catch (IOException e) {
            return -1L;
        }
    }
}
