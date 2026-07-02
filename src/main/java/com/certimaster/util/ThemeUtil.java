package com.certimaster.util;

import java.util.Locale;

import org.slf4j.Logger;

import javafx.scene.Scene;

import com.certimaster.model.Theme;

/**
 * Applies {@link Theme} stylesheets to a JavaFX {@link Scene} and resolves
 * the effective theme (light or dark) when the user has selected
 * {@link Theme#SYSTEM}, based on a best-effort detection of the host
 * operating system's appearance setting.
 */
public final class ThemeUtil {

    private static final Logger LOGGER = LoggerUtil.getLogger(ThemeUtil.class);

    private static final String BASE_CSS = "/css/app.css";
    private static final String LIGHT_CSS = "/css/light-theme.css";
    private static final String DARK_CSS = "/css/dark-theme.css";

    private ThemeUtil() {
        // Static utility class - not instantiable.
    }

    /**
     * Applies the given theme to a scene, replacing any previously applied
     * theme stylesheet while preserving the base structural stylesheet.
     *
     * @param scene the scene to restyle
     * @param theme the theme to apply
     */
    public static void applyTheme(Scene scene, Theme theme) {
        if (scene == null) {
            return;
        }

        Theme resolved = resolveEffectiveTheme(theme);

        scene.getStylesheets().removeIf(sheet -> sheet.endsWith("light-theme.css") || sheet.endsWith("dark-theme.css"));

        var baseUrl = ThemeUtil.class.getResource(BASE_CSS);
        if (baseUrl != null && scene.getStylesheets().stream().noneMatch(s -> s.endsWith("app.css"))) {
            scene.getStylesheets().add(baseUrl.toExternalForm());
        }

        String themePath = resolved == Theme.DARK ? DARK_CSS : LIGHT_CSS;
        var themeUrl = ThemeUtil.class.getResource(themePath);
        if (themeUrl != null) {
            scene.getStylesheets().add(themeUrl.toExternalForm());
            LOGGER.info("Applied theme: {} (requested: {})", resolved, theme);
        } else {
            LOGGER.warn("Theme stylesheet not found: {}", themePath);
        }
    }

    /**
     * Resolves {@link Theme#SYSTEM} to a concrete {@link Theme#LIGHT} or
     * {@link Theme#DARK} value based on OS appearance detection. Non-system
     * themes are returned unchanged.
     *
     * @param theme the requested theme
     * @return the concrete theme to actually apply
     */
    public static Theme resolveEffectiveTheme(Theme theme) {
        if (theme != Theme.SYSTEM) {
            return theme == null ? Theme.LIGHT : theme;
        }
        return isSystemDarkMode() ? Theme.DARK : Theme.LIGHT;
    }

    /**
     * Best-effort detection of whether the host operating system is
     * currently using a dark appearance.
     * <p>
     * JavaFX has no fully cross-platform public API for this at the
     * targeted Java/JavaFX version, so this uses OS-specific heuristics
     * where possible and defaults to light mode when detection is not
     * available.
     * </p>
     *
     * @return {@code true} if the OS appears to be in dark mode
     */
    public static boolean isSystemDarkMode() {
        try {
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            if (os.contains("win")) {
                return isWindowsDarkMode();
            }
            if (os.contains("mac")) {
                return isMacDarkMode();
            }
            // Linux/other: no reliable cross-desktop-environment API; default to light.
            return false;
        } catch (Exception e) {
            LOGGER.debug("System theme detection failed, defaulting to light: {}", e.getMessage());
            return false;
        }
    }

    private static boolean isWindowsDarkMode() {
        try {
            Process process = new ProcessBuilder("reg", "query",
                    "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                    "/v", "AppsUseLightTheme").start();
            try (var reader = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.contains("AppsUseLightTheme")) {
                        return line.trim().endsWith("0x0");
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.debug("Windows dark mode detection failed: {}", e.getMessage());
        }
        return false;
    }

    private static boolean isMacDarkMode() {
        try {
            Process process = new ProcessBuilder("defaults", "read", "-g", "AppleInterfaceStyle").start();
            process.waitFor();
            try (var reader = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream()))) {
                String result = reader.readLine();
                return result != null && result.trim().equalsIgnoreCase("Dark");
            }
        } catch (Exception e) {
            LOGGER.debug("macOS dark mode detection failed: {}", e.getMessage());
            return false;
        }
    }
}
