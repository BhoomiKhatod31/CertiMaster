package com.certimaster.controller;

import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URL;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleObjectProperty;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import com.certimaster.App;
import com.certimaster.model.Certificate;
import com.certimaster.model.CertificateFormat;
import com.certimaster.model.CertificateStatus;
import com.certimaster.model.GenerationOptions;
import com.certimaster.model.History;
import com.certimaster.model.Recipient;
import com.certimaster.model.Settings;
import com.certimaster.model.Statistics;
import com.certimaster.model.Theme;
import com.certimaster.service.CSVService;
import com.certimaster.service.CertificateService;
import com.certimaster.service.HistoryService;
import com.certimaster.service.PDFService;
import com.certimaster.service.QRCodeService;
import com.certimaster.service.SettingsService;
import com.certimaster.service.TemplateService;
import com.certimaster.service.ValidationResult;
import com.certimaster.service.ValidationService;
import com.certimaster.util.ImageUtil;
import com.certimaster.util.LoggerUtil;
import com.certimaster.util.ThemeUtil;

/**
 * Controller for the single consolidated dashboard screen. Wires together
 * every service to provide the full core workflow: upload an SVG template,
 * import a CSV of recipients, search/select them, configure QR code /
 * signature / watermark overlays, preview a certificate live, and generate
 * one, several, or all certificates in the background with progress and
 * cancellation support.
 */
public class DashboardController implements Initializable {

    private static final Logger LOGGER = LoggerUtil.getLogger(DashboardController.class);

    // ===================== FXML controls =====================

    @FXML private BorderPane rootPane;
    @FXML private TextField searchField;
    @FXML private Label templateStatusLabel;
    @FXML private Label csvStatusLabel;
    @FXML private Label statusLabel;

    @FXML private TableView<Recipient> recipientTable;
    @FXML private TableColumn<Recipient, String> colName;
    @FXML private TableColumn<Recipient, String> colCollege;
    @FXML private TableColumn<Recipient, String> colRank;
    @FXML private TableColumn<Recipient, String> colDepartment;
    @FXML private TableColumn<Recipient, String> colEvent;
    @FXML private TableColumn<Recipient, String> colCertType;
    @FXML private TableColumn<Recipient, String> colDate;
    @FXML private TableColumn<Recipient, String> colId;
    @FXML private TableColumn<Recipient, String> colEmail;

    @FXML private Button prevButton;
    @FXML private Button nextButton;
    @FXML private Button zoomInButton;
    @FXML private Button zoomOutButton;
    @FXML private Button fitButton;
    @FXML private ScrollPane previewScrollPane;
    @FXML private ImageView previewImageView;

    @FXML private ComboBox<CertificateFormat> formatComboBox;
    @FXML private TextField outputFolderField;

    @FXML private CheckBox qrCheckBox;
    @FXML private TextField qrUrlField;
    @FXML private Spinner<Integer> qrSizeSpinner;

    @FXML private CheckBox signatureCheckBox;
    @FXML private TextField signaturePathField;
    @FXML private Slider signatureOpacitySlider;

    @FXML private CheckBox watermarkCheckBox;
    @FXML private TextField watermarkTextField;
    @FXML private Slider watermarkOpacitySlider;

    @FXML private Button generateSelectedButton;
    @FXML private Button generateAllButton;
    @FXML private Button cancelButton;
    @FXML private ProgressBar progressBar;
    @FXML private Label progressLabel;

    // ===================== Services =====================

    private final CSVService csvService = new CSVService();
    private final TemplateService templateService = new TemplateService();
    private final QRCodeService qrCodeService = new QRCodeService();
    private final PDFService pdfService = new PDFService();
    private final CertificateService certificateService = new CertificateService(qrCodeService, pdfService);
    private final ValidationService validationService = new ValidationService();
    private final SettingsService settingsService = new SettingsService();
    private final HistoryService historyService = new HistoryService();

    // ===================== State =====================

    private final ExecutorService previewExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "certimaster-preview-render");
        t.setDaemon(true);
        return t;
    });

    private final List<Certificate> lastRunResults = new CopyOnWriteArrayList<>();
    private final SimpleObjectProperty<Image> currentPreviewImage = new SimpleObjectProperty<>();
    private double zoomLevel = 1.0;
    private double previewNaturalWidth = 800;
    private double previewNaturalHeight = 600;
    private Task<Void> generationTask;
    private Settings settings;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        settings = settingsService.loadSettings();

        setupTableColumns();
        setupFormatComboBox();
        setupSpinnersAndSliders();
        setupBindings();
        setupDragAndDrop();
        setupSelectionListener();

        outputFolderField.setText(settings.getDefaultOutputFolder());
        qrUrlField.setText("https://verify.certimaster.example/cert");

        LOGGER.info("DashboardController initialized.");
        setStatus("Ready. Upload an SVG template and import a CSV file to begin.");
    }

    // ===================== Setup =====================

    private void setupTableColumns() {
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCollege.setCellValueFactory(new PropertyValueFactory<>("college"));
        colRank.setCellValueFactory(new PropertyValueFactory<>("rank"));
        colDepartment.setCellValueFactory(new PropertyValueFactory<>("department"));
        colEvent.setCellValueFactory(new PropertyValueFactory<>("event"));
        colCertType.setCellValueFactory(new PropertyValueFactory<>("certificateType"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colId.setCellValueFactory(new PropertyValueFactory<>("uniqueId"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));

        recipientTable.setItems(csvService.getFilteredRecipients());
        recipientTable.getSelectionModel().setSelectionMode(javafx.scene.control.SelectionMode.MULTIPLE);
    }

    private void setupFormatComboBox() {
        formatComboBox.getItems().setAll(CertificateFormat.values());
        formatComboBox.getSelectionModel().select(CertificateFormat.PNG);
    }

    private void setupSpinnersAndSliders() {
        qrSizeSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(40, 400, 120, 10));
    }

    private void setupBindings() {
        var readyBinding = Bindings.createBooleanBinding(
                () -> templateService.hasTemplate() && csvService.hasRecipients(),
                templateService.templateContentProperty(), csvService.getRecipients());

        generateAllButton.disableProperty().bind(readyBinding.not());

        var hasSelectionBinding = Bindings.isEmpty(recipientTable.getSelectionModel().getSelectedItems());
        generateSelectedButton.disableProperty().bind(readyBinding.not().or(hasSelectionBinding));

        currentPreviewImage.addListener((obs, oldImg, newImg) -> {
            previewImageView.setImage(newImg);
            if (newImg != null) {
                previewNaturalWidth = newImg.getWidth();
                previewNaturalHeight = newImg.getHeight();
                applyZoom();
            }
        });
    }

    private void setupDragAndDrop() {
        rootPane.setOnDragOver(this::onDragOver);
        rootPane.setOnDragDropped(this::onDragDropped);
    }

    private void setupSelectionListener() {
        recipientTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> updatePreview(newSel));
    }

    // ===================== Drag and drop =====================

    private void onDragOver(DragEvent event) {
        if (event.getDragboard().hasFiles()) {
            event.acceptTransferModes(TransferMode.COPY);
        }
        event.consume();
    }

    private void onDragDropped(DragEvent event) {
        Dragboard db = event.getDragboard();
        boolean handled = false;
        if (db.hasFiles()) {
            for (File file : db.getFiles()) {
                String extension = com.certimaster.util.FileUtil.getExtension(file.getName());
                if ("svg".equals(extension)) {
                    loadTemplateFile(file.toPath());
                    handled = true;
                } else if ("csv".equals(extension)) {
                    loadCsvFile(file.toPath());
                    handled = true;
                }
            }
        }
        event.setDropCompleted(handled);
        event.consume();
    }

    // ===================== Upload / Import =====================

    @FXML
    private void onUploadTemplate(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Upload SVG Certificate Template");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SVG Files", "*.svg"));
        File file = chooser.showOpenDialog(getStage());
        if (file != null) {
            loadTemplateFile(file.toPath());
        }
    }

    @FXML
    private void onImportCsv(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import Recipient CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = chooser.showOpenDialog(getStage());
        if (file != null) {
            loadCsvFile(file.toPath());
        }
    }

    private void loadTemplateFile(Path svgFile) {
        try {
            String content = templateService.loadTemplate(svgFile);
            ValidationResult result = validationService.validateSvgTemplate(content);
            settings.addRecentTemplate(svgFile.toAbsolutePath().toString());

            templateStatusLabel.setText("Template: " + svgFile.getFileName());
            setStatus("Loaded template " + svgFile.getFileName());

            if (!result.getWarnings().isEmpty()) {
                showAlert(AlertType.WARNING, "Template Warning",
                        "The template loaded successfully, but:", String.join("\n", result.getWarnings()));
            }

            Recipient selected = recipientTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                updatePreview(selected);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load SVG template {}: {}", svgFile, e.getMessage(), e);
            showAlert(AlertType.ERROR, "Template Upload Failed", "Could not load the SVG template.", e.getMessage());
        }
    }

    private void loadCsvFile(Path csvFile) {
        try {
            ValidationResult headerResult = validationService.validateCsvHeaders(csvFile);
            if (!headerResult.isValid()) {
                showAlert(AlertType.ERROR, "CSV Import Failed", "The CSV file is missing required columns:",
                        String.join("\n", headerResult.getErrors()));
                return;
            }

            List<Recipient> loaded = csvService.loadCsv(csvFile);
            ValidationResult dataResult = validationService.validateRecipients(loaded);
            settings.addRecentCsvFile(csvFile.toAbsolutePath().toString());

            csvStatusLabel.setText("CSV: " + csvFile.getFileName() + " (" + loaded.size() + " recipients)");
            setStatus("Imported " + loaded.size() + " recipient(s) from " + csvFile.getFileName());

            if (!dataResult.isValid() || !dataResult.getWarnings().isEmpty()) {
                StringBuilder message = new StringBuilder();
                if (!dataResult.getErrors().isEmpty()) {
                    message.append("Errors:\n").append(String.join("\n", dataResult.getErrors())).append("\n\n");
                }
                if (!dataResult.getWarnings().isEmpty()) {
                    message.append("Warnings:\n").append(String.join("\n", dataResult.getWarnings()));
                }
                showAlert(dataResult.isValid() ? AlertType.WARNING : AlertType.ERROR,
                        "CSV Validation Results", "Please review the imported data:", message.toString());
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load CSV {}: {}", csvFile, e.getMessage(), e);
            showAlert(AlertType.ERROR, "CSV Import Failed", "Could not read the CSV file.", e.getMessage());
        }
    }

    // ===================== Search =====================

    @FXML
    private void onSearchKeyReleased(KeyEvent event) {
        csvService.search(searchField.getText());
    }

    // ===================== Preview =====================

    private void updatePreview(Recipient recipient) {
        if (recipient == null || !templateService.hasTemplate()) {
            currentPreviewImage.set(null);
            return;
        }
        GenerationOptions options = buildOptionsFromUI();
        String templateContent = templateService.getTemplateContent();

        previewExecutor.submit(() -> {
            try {
                BufferedImage rendered = certificateService.renderPreview(recipient, templateContent, options);
                Image fxImage = ImageUtil.toFxImage(rendered);
                Platform.runLater(() -> currentPreviewImage.set(fxImage));
            } catch (Exception e) {
                LOGGER.error("Preview rendering failed for {}: {}", recipient.getUniqueId(), e.getMessage(), e);
                Platform.runLater(() -> setStatus("Preview failed: " + e.getMessage()));
            }
        });
    }

    @FXML
    private void onPreviousRecipient(ActionEvent event) {
        navigatePreview(-1);
    }

    @FXML
    private void onNextRecipient(ActionEvent event) {
        navigatePreview(1);
    }

    private void navigatePreview(int delta) {
        var items = csvService.getFilteredRecipients();
        if (items.isEmpty()) {
            return;
        }
        int currentIndex = recipientTable.getSelectionModel().getSelectedIndex();
        int newIndex = Math.max(0, Math.min(items.size() - 1, currentIndex + delta));
        recipientTable.getSelectionModel().clearAndSelect(newIndex);
        recipientTable.scrollTo(newIndex);
    }

    @FXML
    private void onZoomIn(ActionEvent event) {
        zoomLevel = Math.min(4.0, zoomLevel * 1.25);
        applyZoom();
    }

    @FXML
    private void onZoomOut(ActionEvent event) {
        zoomLevel = Math.max(0.1, zoomLevel / 1.25);
        applyZoom();
    }

    @FXML
    private void onFitScreen(ActionEvent event) {
        double viewportWidth = previewScrollPane.getViewportBounds().getWidth();
        if (viewportWidth > 0 && previewNaturalWidth > 0) {
            zoomLevel = Math.max(0.05, (viewportWidth - 20) / previewNaturalWidth);
        } else {
            zoomLevel = 1.0;
        }
        applyZoom();
    }

    private void applyZoom() {
        previewImageView.setFitWidth(previewNaturalWidth * zoomLevel);
        previewImageView.setFitHeight(previewNaturalHeight * zoomLevel);
    }

    // ===================== Signature browse / output folder =====================

    @FXML
    private void onBrowseSignature(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Signature Image");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg"));
        File file = chooser.showOpenDialog(getStage());
        if (file != null) {
            signaturePathField.setText(file.getAbsolutePath());
            signatureCheckBox.setSelected(true);
        }
    }

    @FXML
    private void onBrowseOutputFolder(ActionEvent event) {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Select Output Folder");
        File dir = chooser.showDialog(getStage());
        if (dir != null) {
            outputFolderField.setText(dir.getAbsolutePath());
        }
    }

    // ===================== Generation =====================

    private GenerationOptions buildOptionsFromUI() {
        GenerationOptions options = new GenerationOptions();
        options.setFormat(formatComboBox.getSelectionModel().getSelectedItem());

        options.setIncludeQrCode(qrCheckBox.isSelected());
        options.setVerificationUrlBase(qrUrlField.getText());
        options.setQrSizePx(qrSizeSpinner.getValue());

        options.setIncludeSignature(signatureCheckBox.isSelected() && !signaturePathField.getText().isBlank());
        options.setSignatureImagePath(signaturePathField.getText());
        options.setSignatureOpacity(signatureOpacitySlider.getValue());

        options.setIncludeWatermark(watermarkCheckBox.isSelected() && !watermarkTextField.getText().isBlank());
        options.setWatermarkText(watermarkTextField.getText());
        options.setWatermarkOpacity(watermarkOpacitySlider.getValue());

        return options;
    }

    @FXML
    private void onGenerateSelected(ActionEvent event) {
        List<Recipient> targets = new ArrayList<>(recipientTable.getSelectionModel().getSelectedItems());
        startGeneration(targets);
    }

    @FXML
    private void onGenerateAll(ActionEvent event) {
        List<Recipient> targets = new ArrayList<>(csvService.getRecipients());
        startGeneration(targets);
    }

    private void startGeneration(List<Recipient> targets) {
        if (targets.isEmpty()) {
            showAlert(AlertType.WARNING, "Nothing to Generate", "No recipients selected.", null);
            return;
        }
        if (!templateService.hasTemplate()) {
            showAlert(AlertType.WARNING, "No Template", "Please upload an SVG template first.", null);
            return;
        }

        Path outputDir = Path.of(outputFolderField.getText().isBlank()
                ? settings.getDefaultOutputFolder() : outputFolderField.getText());
        GenerationOptions options = buildOptionsFromUI();
        String templateContent = templateService.getTemplateContent();
        String templatePath = templateService.getTemplatePath();

        lastRunResults.clear();
        setGenerationControlsDisabled(true);
        long startTime = System.currentTimeMillis();

        generationTask = new Task<>() {
            @Override
            protected Void call() {
                int total = targets.size();
                for (int i = 0; i < total; i++) {
                    if (isCancelled()) {
                        break;
                    }
                    Recipient recipient = targets.get(i);
                    Certificate certificate = certificateService.generate(recipient, templateContent, templatePath, options, outputDir);
                    lastRunResults.add(certificate);

                    int done = i + 1;
                    updateProgress(done, total);
                    updateMessage("Generating " + done + " / " + total + ": " + recipient.getName());
                }
                return null;
            }
        };

        progressBar.progressProperty().bind(generationTask.progressProperty());
        progressLabel.textProperty().bind(generationTask.messageProperty());

        generationTask.setOnSucceeded(e -> finalizeGeneration(targets.size(), startTime, templatePath, outputDir, false));
        generationTask.setOnCancelled(e -> finalizeGeneration(targets.size(), startTime, templatePath, outputDir, true));
        generationTask.setOnFailed(e -> {
            LOGGER.error("Generation task failed", generationTask.getException());
            finalizeGeneration(targets.size(), startTime, templatePath, outputDir, false);
        });

        Thread thread = new Thread(generationTask, "certimaster-generation");
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    private void onCancelGeneration(ActionEvent event) {
        if (generationTask != null) {
            generationTask.cancel();
        }
    }

    private void finalizeGeneration(int totalRequested, long startTime, String templatePath, Path outputDir, boolean wasCancelled) {
        progressBar.progressProperty().unbind();
        progressLabel.textProperty().unbind();
        setGenerationControlsDisabled(false);

        long durationMillis = System.currentTimeMillis() - startTime;
        long successCount = lastRunResults.stream().filter(c -> c.getStatus() == CertificateStatus.SUCCESS).count();
        long failureCount = lastRunResults.stream().filter(c -> c.getStatus() == CertificateStatus.FAILURE).count();

        History historyEntry = new History(templatePath, csvService.getCsvPath(), lastRunResults.size(),
                (int) successCount, (int) failureCount, durationMillis, "");
        historyService.addEntry(historyEntry);

        recipientTable.refresh();

        String summary = String.format("Generation %s: %d succeeded, %d failed, out of %d requested (%.1fs).",
                wasCancelled ? "cancelled" : "complete", successCount, failureCount, totalRequested, durationMillis / 1000.0);
        setStatus(summary);
        progressBar.setProgress(wasCancelled ? progressBar.getProgress() : 1.0);
        progressLabel.setText(summary);

        List<String> failures = lastRunResults.stream()
                .filter(c -> c.getStatus() == CertificateStatus.FAILURE)
                .map(c -> (c.getRecipient() != null ? c.getRecipient().getName() : "unknown") + ": " + c.getErrorMessage())
                .toList();

        if (!failures.isEmpty()) {
            showAlert(AlertType.WARNING, "Some Certificates Failed", summary, String.join("\n", failures));
        } else if (!wasCancelled) {
            showAlert(AlertType.INFORMATION, "Generation Complete", summary, "Files saved to: " + outputDir.toAbsolutePath());
        }
    }

    private void setGenerationControlsDisabled(boolean generating) {
        cancelButton.setDisable(!generating);
        generateAllButton.setDisable(generating || !(templateService.hasTemplate() && csvService.hasRecipients()));
        generateSelectedButton.setDisable(generating
                || !(templateService.hasTemplate() && csvService.hasRecipients())
                || recipientTable.getSelectionModel().getSelectedItems().isEmpty());
    }

    // ===================== Statistics / History =====================

    @FXML
    private void onExportStatistics(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Statistics CSV");
        chooser.setInitialFileName("certimaster_statistics.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = chooser.showSaveDialog(getStage());
        if (file == null) {
            return;
        }
        try {
            historyService.exportStatisticsCsv(file.toPath());
            setStatus("Statistics exported to " + file.getName());
            showAlert(AlertType.INFORMATION, "Export Complete", "Statistics exported successfully.", file.getAbsolutePath());
        } catch (Exception e) {
            LOGGER.error("Failed to export statistics: {}", e.getMessage(), e);
            showAlert(AlertType.ERROR, "Export Failed", "Could not export statistics.", e.getMessage());
        }
    }

    @FXML
    private void onViewHistory(ActionEvent event) {
        Statistics stats = historyService.computeStatistics();
        StringBuilder sb = new StringBuilder();
        sb.append("Total generation runs: ").append(historyService.getEntries().size()).append("\n");
        sb.append("Total certificates generated: ").append(stats.getTotalGenerated()).append("\n");
        sb.append("Total success: ").append(stats.getTotalSuccess()).append("\n");
        sb.append("Total failure: ").append(stats.getTotalFailure()).append("\n");
        sb.append("Average generation time: ").append(String.format("%.0f ms", stats.getAverageGenerationTimeMillis())).append("\n\n");
        sb.append("Recent runs:\n");
        for (History entry : historyService.getEntries()) {
            sb.append(String.format("[%s] %d total, %d ok, %d failed (%d ms)%n",
                    entry.getTimestamp(), entry.getTotalCount(), entry.getSuccessCount(),
                    entry.getFailureCount(), entry.getDurationMillis()));
        }

        TextArea textArea = new TextArea(sb.toString());
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setPrefSize(500, 350);

        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle("Generation History & Statistics");
        alert.setHeaderText("Session history (in-memory)");
        alert.getDialogPane().setContent(textArea);
        alert.initOwner(getStage());
        alert.showAndWait();
    }

    // ===================== Settings dialog =====================

    @FXML
    private void onOpenSettings(ActionEvent event) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Settings");
        dialog.initOwner(getStage());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<Theme> themeBox = new ComboBox<>();
        themeBox.getItems().setAll(Theme.values());
        themeBox.getSelectionModel().select(settings.getTheme());

        TextField folderField = new TextField(settings.getDefaultOutputFolder());
        TextField fontField = new TextField(settings.getDefaultFont());
        CheckBox autoSaveBox = new CheckBox("Enable auto-save of settings");
        autoSaveBox.setSelected(settings.isAutoSaveEnabled());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Theme:"), themeBox);
        grid.addRow(1, new Label("Default Output Folder:"), folderField);
        grid.addRow(2, new Label("Default Font:"), fontField);
        grid.addRow(3, autoSaveBox);

        VBox container = new VBox(10, grid);
        container.setPadding(new javafx.geometry.Insets(10));
        dialog.getDialogPane().setContent(container);

        dialog.showAndWait().ifPresent(button -> {
            if (button == ButtonType.OK) {
                settings.setTheme(themeBox.getSelectionModel().getSelectedItem());
                settings.setDefaultOutputFolder(folderField.getText());
                settings.setDefaultFont(fontField.getText());
                settings.setAutoSaveEnabled(autoSaveBox.isSelected());
                settingsService.saveSettings(settings);

                outputFolderField.setText(settings.getDefaultOutputFolder());
                ThemeUtil.applyTheme(rootPane.getScene(), settings.getTheme());
                setStatus("Settings saved.");
            }
        });
    }

    @FXML
    private void onToggleTheme(ActionEvent event) {
        Theme next = settings.getTheme() == Theme.DARK ? Theme.LIGHT : Theme.DARK;
        settings.setTheme(next);
        settingsService.saveSettings(settings);
        ThemeUtil.applyTheme(rootPane.getScene(), next);
        setStatus("Theme switched to " + next.getDisplayName());
    }

    // ===================== Misc =====================

    @FXML
    private void onAbout(ActionEvent event) {
        showAlert(AlertType.INFORMATION, "About CertiMaster",
                "CertiMaster - Certificate Generator, v1.0.0",
                "A desktop application for automated, personalized certificate generation.\n"
                        + "Built with JavaFX, Apache Batik, ZXing, and Apache PDFBox.");
    }

    @FXML
    private void onExit(ActionEvent event) {
        if (settings.isAutoSaveEnabled()) {
            settingsService.saveSettings(settings);
        }
        previewExecutor.shutdownNow();
        Platform.exit();
        System.exit(0);
    }

    private void setStatus(String message) {
        if (message == null) {
            return;
        }
        statusLabel.setText(message);
        LOGGER.debug("Status: {}", message);
    }

    private void showAlert(AlertType type, String title, String header, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        if (content != null) {
            alert.setContentText(content);
        }
        alert.initOwner(getStage());
        alert.getDialogPane().setPrefWidth(480);
        alert.showAndWait();
    }

    private Stage getStage() {
        Stage stage = App.getPrimaryStage();
        return stage != null ? stage : (Stage) rootPane.getScene().getWindow();
    }
}
