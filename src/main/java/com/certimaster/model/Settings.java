package com.certimaster.model;

import java.util.Objects;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * Represents persisted application settings: theme, default output folder,
 * default font preferences, recently used files, auto-save behavior, and
 * remembered window geometry.
 * <p>
 * A single {@code Settings} instance is loaded at startup and saved by
 * {@code SettingsService}. JavaFX properties allow the Settings screen to
 * bind directly to these values for live two-way editing.
 * </p>
 */
public class Settings {

    /** Maximum number of recent templates/CSV files retained. */
    public static final int MAX_RECENT_ENTRIES = 10;

    private final StringProperty defaultOutputFolder =
            new SimpleStringProperty(this, "defaultOutputFolder", "output");
    private final ObjectProperty<Theme> theme = new SimpleObjectProperty<>(this, "theme", Theme.LIGHT);
    private final StringProperty defaultFont = new SimpleStringProperty(this, "defaultFont", "Arial");
    private final DoubleProperty defaultFontSize = new SimpleDoubleProperty(this, "defaultFontSize", 24.0);
    private final ObservableList<String> recentTemplates = FXCollections.observableArrayList();
    private final ObservableList<String> recentCsvFiles = FXCollections.observableArrayList();
    private final BooleanProperty autoSaveEnabled = new SimpleBooleanProperty(this, "autoSaveEnabled", true);
    private final DoubleProperty windowWidth = new SimpleDoubleProperty(this, "windowWidth", 1280.0);
    private final DoubleProperty windowHeight = new SimpleDoubleProperty(this, "windowHeight", 800.0);
    private final BooleanProperty windowMaximized = new SimpleBooleanProperty(this, "windowMaximized", false);

    public Settings() {
        // Defaults applied via field initializers above.
    }

    // ===================== defaultOutputFolder =====================
    public String getDefaultOutputFolder() {
        return defaultOutputFolder.get();
    }

    public void setDefaultOutputFolder(String value) {
        defaultOutputFolder.set(value == null ? "output" : value);
    }

    public StringProperty defaultOutputFolderProperty() {
        return defaultOutputFolder;
    }

    // ===================== theme =====================
    public Theme getTheme() {
        return theme.get();
    }

    public void setTheme(Theme value) {
        theme.set(value == null ? Theme.LIGHT : value);
    }

    public ObjectProperty<Theme> themeProperty() {
        return theme;
    }

    // ===================== defaultFont =====================
    public String getDefaultFont() {
        return defaultFont.get();
    }

    public void setDefaultFont(String value) {
        defaultFont.set(value == null ? "Arial" : value);
    }

    public StringProperty defaultFontProperty() {
        return defaultFont;
    }

    // ===================== defaultFontSize =====================
    public double getDefaultFontSize() {
        return defaultFontSize.get();
    }

    public void setDefaultFontSize(double value) {
        defaultFontSize.set(value <= 0 ? 24.0 : value);
    }

    public DoubleProperty defaultFontSizeProperty() {
        return defaultFontSize;
    }

    // ===================== recentTemplates =====================
    public ObservableList<String> getRecentTemplates() {
        return recentTemplates;
    }

    /**
     * Adds a template path to the front of the recent-templates list,
     * removing any existing occurrence and trimming the list to
     * {@link #MAX_RECENT_ENTRIES}.
     *
     * @param path the template file path to record
     */
    public void addRecentTemplate(String path) {
        addRecent(recentTemplates, path);
    }

    // ===================== recentCsvFiles =====================
    public ObservableList<String> getRecentCsvFiles() {
        return recentCsvFiles;
    }

    /**
     * Adds a CSV path to the front of the recent-CSV list, removing any
     * existing occurrence and trimming the list to {@link #MAX_RECENT_ENTRIES}.
     *
     * @param path the CSV file path to record
     */
    public void addRecentCsvFile(String path) {
        addRecent(recentCsvFiles, path);
    }

    private void addRecent(ObservableList<String> list, String path) {
        if (path == null || path.isBlank()) {
            return;
        }
        list.remove(path);
        list.add(0, path);
        while (list.size() > MAX_RECENT_ENTRIES) {
            list.remove(list.size() - 1);
        }
    }

    // ===================== autoSaveEnabled =====================
    public boolean isAutoSaveEnabled() {
        return autoSaveEnabled.get();
    }

    public void setAutoSaveEnabled(boolean value) {
        autoSaveEnabled.set(value);
    }

    public BooleanProperty autoSaveEnabledProperty() {
        return autoSaveEnabled;
    }

    // ===================== windowWidth =====================
    public double getWindowWidth() {
        return windowWidth.get();
    }

    public void setWindowWidth(double value) {
        windowWidth.set(value <= 0 ? 1280.0 : value);
    }

    public DoubleProperty windowWidthProperty() {
        return windowWidth;
    }

    // ===================== windowHeight =====================
    public double getWindowHeight() {
        return windowHeight.get();
    }

    public void setWindowHeight(double value) {
        windowHeight.set(value <= 0 ? 800.0 : value);
    }

    public DoubleProperty windowHeightProperty() {
        return windowHeight;
    }

    // ===================== windowMaximized =====================
    public boolean isWindowMaximized() {
        return windowMaximized.get();
    }

    public void setWindowMaximized(boolean value) {
        windowMaximized.set(value);
    }

    public BooleanProperty windowMaximizedProperty() {
        return windowMaximized;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Settings other)) {
            return false;
        }
        return Objects.equals(getDefaultOutputFolder(), other.getDefaultOutputFolder())
                && getTheme() == other.getTheme()
                && Objects.equals(getDefaultFont(), other.getDefaultFont())
                && Double.compare(getDefaultFontSize(), other.getDefaultFontSize()) == 0
                && Objects.equals(new java.util.ArrayList<>(recentTemplates), new java.util.ArrayList<>(other.recentTemplates))
                && Objects.equals(new java.util.ArrayList<>(recentCsvFiles), new java.util.ArrayList<>(other.recentCsvFiles))
                && isAutoSaveEnabled() == other.isAutoSaveEnabled()
                && Double.compare(getWindowWidth(), other.getWindowWidth()) == 0
                && Double.compare(getWindowHeight(), other.getWindowHeight()) == 0
                && isWindowMaximized() == other.isWindowMaximized();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getDefaultOutputFolder(), getTheme(), getDefaultFont(), getDefaultFontSize(),
                new java.util.ArrayList<>(recentTemplates), new java.util.ArrayList<>(recentCsvFiles),
                isAutoSaveEnabled(), getWindowWidth(), getWindowHeight(), isWindowMaximized());
    }

    @Override
    public String toString() {
        return "Settings{" +
                "defaultOutputFolder='" + getDefaultOutputFolder() + '\'' +
                ", theme=" + getTheme() +
                ", defaultFont='" + getDefaultFont() + '\'' +
                ", defaultFontSize=" + getDefaultFontSize() +
                ", recentTemplates=" + recentTemplates +
                ", recentCsvFiles=" + recentCsvFiles +
                ", autoSaveEnabled=" + isAutoSaveEnabled() +
                ", windowWidth=" + getWindowWidth() +
                ", windowHeight=" + getWindowHeight() +
                ", windowMaximized=" + isWindowMaximized() +
                '}';
    }
}
