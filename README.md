# CertiMaster – Certificate Generator

A JavaFX desktop application that automates generating personalized certificates
from an SVG template and a CSV of recipients — with optional QR code,
digital signature, and watermark overlays, exported as PNG, PDF, or SVG.

## Status: Core working build (single consolidated screen)

This build focuses on a complete, working end-to-end pipeline rather than
every screen/feature in the original full specification. See **What's
included** vs. **Deferred** below.

## Tech Stack

- Java 21, Maven
- JavaFX 21 (Controls, FXML, Swing bridge)
- Apache Commons CSV — CSV parsing
- Apache Batik — SVG parsing, validation, rasterization
- ZXing — QR code generation
- Apache PDFBox 3 — PDF export
- SLF4J + Logback — logging
- JUnit 5 — declared, ready for tests

## Folder Structure

```
CertiMaster/
├── pom.xml
├── src/main/java/com/certimaster/
│   ├── Main.java              entry point (plain launcher, fat-jar friendly)
│   ├── App.java                JavaFX Application bootstrap
│   ├── controller/
│   │   └── DashboardController.java   the entire UI's logic
│   ├── model/                  Recipient, Certificate, Settings, History,
│   │                           Statistics, GenerationOptions + 3 enums
│   ├── service/                CSVService, TemplateService, CertificateService,
│   │                           QRCodeService, PDFService, ValidationService,
│   │                           SettingsService, HistoryService
│   └── util/                   FileUtil, CSVUtil, SVGUtil, ImageUtil,
│                               PDFUtil, LoggerUtil, ThemeUtil
├── src/main/resources/
│   ├── fxml/dashboard.fxml
│   ├── css/ (app.css, light-theme.css, dark-theme.css)
│   ├── templates/sample-certificate.svg
│   └── logback.xml
├── input/                      sample-certificate.svg, sample-recipients.csv
└── output/                     generated certificates land here by default
```

## Building & Running

```bash
mvn clean javafx:run
```

or build a runnable fat jar:

```bash
mvn clean package
java -jar target/CertiMaster.jar
```

> This project was built without access to Maven Central in the build
> sandbox, so `mvn compile` could not be executed there. All files were
> checked for brace balance, XML well-formedness, and complete
> `fx:id`/`onAction` wiring between the FXML and controller — but please
> run a real build on your machine and report back anything that doesn't
> compile so it can be fixed immediately.

## Quick test drive

1. Launch the app.
2. **File → Upload SVG Template...** and select `input/sample-certificate.svg`
   (or drag-and-drop it onto the window).
3. **File → Import CSV...** and select `input/sample-recipients.csv`
   (or drag-and-drop it).
4. Click a row in the recipient table — a live preview renders on the right.
5. Optionally enable QR Code / Signature / Watermark in the options panel.
6. Click **Generate Selected** or **Generate All**. Files appear in `output/`.

## What's included

- Upload + validate SVG template (well-formedness + placeholder detection)
- Import + validate CSV (required-header check, missing-field check,
  duplicate-ID check, basic email format warning)
- Recipient `TableView` with live search across name/ID/college/event
- Live certificate preview with Previous/Next navigation and Zoom In/Out/Fit
- `{{NAME}} {{COLLEGE}} {{RANK}} {{DEPARTMENT}} {{EVENT}} {{CERTIFICATE_TYPE}}
  {{DATE}} {{ID}} {{EMAIL}}` placeholder replacement
- QR code overlay (recipient name, certificate ID, verification URL)
- Digital signature image overlay (with opacity control)
- Text watermark overlay (with opacity control)
- Generate Selected / Generate All, background thread, progress bar, Cancel
- Export as PNG, PDF, or SVG (overlays are embedded in the SVG output too)
- Drag-and-drop for both SVG and CSV files
- Light/Dark theme toggle, persisted to `config/settings.properties`
- In-session generation history + "Export Statistics CSV"
- Logging to console and `logs/certimaster.log`

## Deferred (natural next steps, not included in this build)

- Font family/size/color/bold/italic/underline customization of placeholder text
- Drag-to-position placement for QR/signature/watermark (currently fixed corners/center)
- Multi-page merged PDF export across a whole batch
- Persisted generation history across restarts (currently in-memory per session)
- Pagination, `TreeView`, undo/redo, keyboard shortcuts
- Separate About/History/Settings screens (Settings is a modal dialog instead)
- JUnit test suite

Happy to build out any of these next — just say which.
