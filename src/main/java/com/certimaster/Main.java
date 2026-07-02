package com.certimaster;

/**
 * Application entry point.
 * <p>
 * This class intentionally does <b>not</b> extend {@link javafx.application.Application}.
 * Launching JavaFX indirectly through a plain {@code main} method that calls
 * {@link javafx.application.Application#launch(Class, String...)} allows the produced
 * "fat" / shaded jar to be executed directly with {@code java -jar CertiMaster.jar}
 * without requiring an explicit JavaFX module-path on the command line.
 * </p>
 */
public final class Main {

    private Main() {
        // Utility entry-point class - not instantiable.
    }

    /**
     * Launches the CertiMaster JavaFX application.
     *
     * @param args command line arguments forwarded to the JavaFX application
     */
    public static void main(String[] args) {
        App.main(args);
    }
}
