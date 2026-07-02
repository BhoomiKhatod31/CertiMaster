package com.certimaster;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * Core JavaFX {@link Application} for CertiMaster.
 * <p>
 * Responsible for bootstrapping the primary {@link Stage}, loading the initial
 * dashboard view, wiring the base stylesheet, and ensuring the required
 * runtime directories ({@code input/}, {@code output/}) exist before the UI
 * is shown.
 * </p>
 */
public class App extends Application {

    private static final Logger LOGGER = LoggerFactory.getLogger(App.class);

    /** Default window width, in pixels. */
    public static final double DEFAULT_WIDTH = 1280;

    /** Default window height, in pixels. */
    public static final double DEFAULT_HEIGHT = 800;

    /** Minimum allowed window width, in pixels. */
    public static final double MIN_WIDTH = 960;

    /** Minimum allowed window height, in pixels. */
    public static final double MIN_HEIGHT = 640;

    private static final String DASHBOARD_FXML = "/fxml/dashboard.fxml";
    private static final String APP_ICON = "/icons/app-icon.png";
    private static final String BASE_CSS = "/css/app.css";
    private static final String LIGHT_THEME_CSS = "/css/light-theme.css";

    private static Stage primaryStageRef;

    @Override
    public void init() {
        LOGGER.info("Initializing CertiMaster...");
        ensureRuntimeDirectories();
    }

    @Override
    public void start(Stage primaryStage) throws IOException {
        primaryStageRef = primaryStage;

        FXMLLoader loader = new FXMLLoader(getClass().getResource(DASHBOARD_FXML));
        Scene scene = new Scene(loader.load(), DEFAULT_WIDTH, DEFAULT_HEIGHT);

        applyStylesheets(scene);
        applyPersistedTheme(scene);

        primaryStage.setTitle("CertiMaster - Certificate Generator");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(MIN_WIDTH);
        primaryStage.setMinHeight(MIN_HEIGHT);
        loadApplicationIcon(primaryStage);

        primaryStage.setOnCloseRequest(event -> {
            LOGGER.info("CertiMaster shutting down.");
            exitApplication();
        });

        primaryStage.show();
        LOGGER.info("CertiMaster started successfully.");
    }

    @Override
    public void stop() {
        LOGGER.info("CertiMaster stopped.");
    }

    /**
     * Returns the primary {@link Stage} of the running application.
     * Useful for controllers/services that need to open dialogs, file
     * choosers, or additional windows relative to the main window.
     *
     * @return the primary stage, or {@code null} if the application has not started yet
     */
    public static Stage getPrimaryStage() {
        return primaryStageRef;
    }

    private void applyStylesheets(Scene scene) {
        var base = getClass().getResource(BASE_CSS);
        var theme = getClass().getResource(LIGHT_THEME_CSS);

        if (base != null) {
            scene.getStylesheets().add(base.toExternalForm());
        } else {
            LOGGER.warn("Base stylesheet not found at {}", BASE_CSS);
        }

        if (theme != null) {
            scene.getStylesheets().add(theme.toExternalForm());
        } else {
            LOGGER.warn("Theme stylesheet not found at {}", LIGHT_THEME_CSS);
        }
    }

    private void applyPersistedTheme(Scene scene) {
        try {
            var settingsService = new com.certimaster.service.SettingsService();
            var settings = settingsService.loadSettings();
            com.certimaster.util.ThemeUtil.applyTheme(scene, settings.getTheme());
        } catch (Exception e) {
            LOGGER.warn("Could not apply persisted theme, keeping default light theme: {}", e.getMessage());
        }
    }

    private void loadApplicationIcon(Stage stage) {        var iconUrl = getClass().getResourceAsStream(APP_ICON);
        if (iconUrl != null) {
            stage.getIcons().add(new Image(iconUrl));
        } else {
            LOGGER.debug("Application icon not found at {} (optional).", APP_ICON);
        }
    }

    /**
     * Ensures that the {@code input/} and {@code output/} directories used
     * throughout the application (for uploaded assets and generated
     * certificates, respectively) exist relative to the working directory.
     */
    private void ensureRuntimeDirectories() {
        createDirectoryIfMissing(Path.of("input"));
        createDirectoryIfMissing(Path.of("output"));
    }

    private void createDirectoryIfMissing(Path directory) {
        try {
            if (Files.notExists(directory)) {
                Files.createDirectories(directory);
                LOGGER.info("Created runtime directory: {}", directory.toAbsolutePath());
            }
        } catch (IOException e) {
            LOGGER.error("Failed to create runtime directory {}: {}", directory, e.getMessage(), e);
        }
    }

    private void exitApplication() {
        javafx.application.Platform.exit();
        System.exit(0);
    }

    /**
     * JavaFX-invokable launcher used by {@link Main}.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        launch(args);
    }
}
