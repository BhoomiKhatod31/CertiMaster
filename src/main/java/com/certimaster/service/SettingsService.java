package com.certimaster.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import org.slf4j.Logger;

import com.certimaster.model.Settings;
import com.certimaster.model.Theme;
import com.certimaster.util.LoggerUtil;

/**
 * Loads and persists {@link Settings} to a simple {@code .properties} file
 * on disk ({@code config/settings.properties} relative to the working
 * directory). A plain {@link Properties} file is used deliberately to
 * avoid adding a JSON/XML serialization dependency for a handful of flat
 * key-value preferences.
 */
public class SettingsService {

    private static final Logger LOGGER = LoggerUtil.getLogger(SettingsService.class);
    private static final Path SETTINGS_FILE = Path.of("config", "settings.properties");

    private Settings settings;

    /**
     * Loads settings from disk, or returns defaults (and creates the file)
     * if no settings file exists yet. The loaded instance is cached and
     * returned by subsequent calls to {@link #getSettings()}.
     *
     * @return the loaded (or default) settings
     */
    public Settings loadSettings() {
        settings = new Settings();

        if (!Files.exists(SETTINGS_FILE)) {
            LOGGER.info("No settings file found at {}; using defaults.", SETTINGS_FILE);
            return settings;
        }

        Properties props = new Properties();
        try (var reader = Files.newBufferedReader(SETTINGS_FILE)) {
            props.load(reader);

            settings.setDefaultOutputFolder(props.getProperty("defaultOutputFolder", settings.getDefaultOutputFolder()));
            settings.setTheme(parseTheme(props.getProperty("theme"), settings.getTheme()));
            settings.setDefaultFont(props.getProperty("defaultFont", settings.getDefaultFont()));
            settings.setDefaultFontSize(parseDouble(props.getProperty("defaultFontSize"), settings.getDefaultFontSize()));
            settings.setAutoSaveEnabled(parseBoolean(props.getProperty("autoSaveEnabled"), settings.isAutoSaveEnabled()));
            settings.setWindowWidth(parseDouble(props.getProperty("windowWidth"), settings.getWindowWidth()));
            settings.setWindowHeight(parseDouble(props.getProperty("windowHeight"), settings.getWindowHeight()));
            settings.setWindowMaximized(parseBoolean(props.getProperty("windowMaximized"), settings.isWindowMaximized()));

            for (String recentTemplate : splitList(props.getProperty("recentTemplates", ""))) {
                settings.addRecentTemplate(recentTemplate);
            }
            for (String recentCsv : splitList(props.getProperty("recentCsvFiles", ""))) {
                settings.addRecentCsvFile(recentCsv);
            }

            LOGGER.info("Loaded settings from {}", SETTINGS_FILE);
        } catch (IOException e) {
            LOGGER.error("Failed to load settings from {}, using defaults: {}", SETTINGS_FILE, e.getMessage(), e);
        }

        return settings;
    }

    /**
     * Persists the given settings to disk, creating the {@code config/}
     * directory if necessary.
     *
     * @param toSave the settings to persist
     */
    public void saveSettings(Settings toSave) {
        if (toSave == null) {
            return;
        }
        this.settings = toSave;

        Properties props = new Properties();
        props.setProperty("defaultOutputFolder", toSave.getDefaultOutputFolder());
        props.setProperty("theme", toSave.getTheme().name());
        props.setProperty("defaultFont", toSave.getDefaultFont());
        props.setProperty("defaultFontSize", String.valueOf(toSave.getDefaultFontSize()));
        props.setProperty("autoSaveEnabled", String.valueOf(toSave.isAutoSaveEnabled()));
        props.setProperty("windowWidth", String.valueOf(toSave.getWindowWidth()));
        props.setProperty("windowHeight", String.valueOf(toSave.getWindowHeight()));
        props.setProperty("windowMaximized", String.valueOf(toSave.isWindowMaximized()));
        props.setProperty("recentTemplates", String.join("|", toSave.getRecentTemplates()));
        props.setProperty("recentCsvFiles", String.join("|", toSave.getRecentCsvFiles()));

        try {
            if (SETTINGS_FILE.getParent() != null) {
                Files.createDirectories(SETTINGS_FILE.getParent());
            }
            try (var writer = Files.newBufferedWriter(SETTINGS_FILE)) {
                props.store(writer, "CertiMaster application settings");
            }
            LOGGER.info("Saved settings to {}", SETTINGS_FILE);
        } catch (IOException e) {
            LOGGER.error("Failed to save settings to {}: {}", SETTINGS_FILE, e.getMessage(), e);
        }
    }

    /**
     * Returns the currently loaded settings, loading defaults first if
     * {@link #loadSettings()} has not yet been called.
     *
     * @return the current settings instance
     */
    public Settings getSettings() {
        if (settings == null) {
            return loadSettings();
        }
        return settings;
    }

    private Theme parseTheme(String value, Theme fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Theme.valueOf(value);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private double parseDouble(String value, double fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private boolean parseBoolean(String value, boolean fallback) {
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private String[] splitList(String value) {
        if (value == null || value.isBlank()) {
            return new String[0];
        }
        return value.split("\\|");
    }
}
