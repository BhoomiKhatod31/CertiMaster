package com.certimaster.model;

/**
 * Application color theme options.
 */
public enum Theme {

    LIGHT("Light", "/css/light-theme.css"),
    DARK("Dark", "/css/dark-theme.css"),
    SYSTEM("System Default", "/css/light-theme.css");

    private final String displayName;
    private final String stylesheetPath;

    Theme(String displayName, String stylesheetPath) {
        this.displayName = displayName;
        this.stylesheetPath = stylesheetPath;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns the classpath location of this theme's stylesheet.
     * For {@link #SYSTEM}, callers should resolve the actual OS
     * appearance via {@code ThemeUtil} and substitute LIGHT or DARK;
     * this path is a safe fallback.
     */
    public String getStylesheetPath() {
        return stylesheetPath;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
