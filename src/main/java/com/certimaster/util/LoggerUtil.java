package com.certimaster.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Centralized logging helper.
 * <p>
 * Provides a single access point for obtaining SLF4J {@link Logger}
 * instances (so call sites read consistently as
 * {@code LoggerUtil.getLogger(MyClass.class)}), plus a lightweight,
 * append-only "generation log" writer used by the Export Logs feature to
 * record certificate generation runs (date, errors, success/failure
 * counts) independently of the technical debug log configured in
 * {@code logback.xml}.
 * </p>
 */
public final class LoggerUtil {

    private static final DateTimeFormatter LOG_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private LoggerUtil() {
        // Static utility class - not instantiable.
    }

    /**
     * Returns an SLF4J logger bound to the given class.
     *
     * @param clazz the class the logger belongs to
     * @return a logger instance for {@code clazz}
     */
    public static Logger getLogger(Class<?> clazz) {
        return LoggerFactory.getLogger(clazz);
    }

    /**
     * Appends a single timestamped line to the given generation log file,
     * creating the file and its parent directories if necessary.
     * <p>
     * Used by {@code ExportService}/{@code CertificateService} to build a
     * human-readable audit trail of each bulk generation run (distinct
     * from the developer-facing rolling debug log).
     * </p>
     *
     * @param logFile the log file to append to
     * @param message the message to record
     */
    public static synchronized void appendGenerationLog(Path logFile, String message) {
        if (logFile == null || message == null) {
            return;
        }
        String line = "[" + LocalDateTime.now().format(LOG_TIMESTAMP) + "] " + message + System.lineSeparator();
        try {
            if (logFile.getParent() != null) {
                Files.createDirectories(logFile.getParent());
            }
            Files.writeString(logFile, line, java.nio.charset.StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            getLogger(LoggerUtil.class).error("Failed to write generation log entry to {}: {}",
                    logFile, e.getMessage(), e);
        }
    }

    /**
     * Formats a throwable's class name and message into a single-line
     * string suitable for inclusion in a generation log entry.
     *
     * @param throwable the exception to format
     * @return a concise, single-line description of the throwable
     */
    public static String formatError(Throwable throwable) {
        if (throwable == null) {
            return "Unknown error";
        }
        String message = throwable.getMessage();
        return throwable.getClass().getSimpleName() + (message != null ? ": " + message : "");
    }
}
