package com.certimaster.util;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.slf4j.Logger;

/**
 * Wraps Apache PDFBox to export rendered certificate images as single-page
 * PDF documents, and to merge multiple certificate PDFs into one combined
 * document (useful for bulk download / printing).
 */
public final class PDFUtil {

    private static final Logger LOGGER = LoggerUtil.getLogger(PDFUtil.class);

    private PDFUtil() {
        // Static utility class - not instantiable.
    }

    /**
     * Creates a single-page PDF whose page is sized to match the given
     * image and contains that image scaled to fill the page.
     *
     * @param image      the certificate image to embed
     * @param outputFile the destination PDF file
     * @throws IOException if the PDF cannot be written
     */
    public static void imageToPdf(BufferedImage image, Path outputFile) throws IOException {
        if (outputFile.getParent() != null) {
            Files.createDirectories(outputFile.getParent());
        }

        try (PDDocument document = new PDDocument()) {
            PDRectangle pageSize = new PDRectangle(image.getWidth(), image.getHeight());
            PDPage page = new PDPage(pageSize);
            document.addPage(page);

            PDImageXObject pdImage = LosslessFactory.createFromImage(document, image);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                contentStream.drawImage(pdImage, 0, 0, pageSize.getWidth(), pageSize.getHeight());
            }

            document.save(outputFile.toFile());
            LOGGER.info("Wrote PDF certificate to {}", outputFile);
        }
    }

    /**
     * Merges multiple PDF files, in the given order, into a single output
     * PDF. Used to combine an entire batch of generated certificates into
     * one printable document.
     *
     * @param inputPdfs  the PDF files to merge, in the desired output order
     * @param outputFile the destination merged PDF file
     * @throws IOException if any input cannot be read or the merge fails
     */
    public static void mergePdfs(List<Path> inputPdfs, Path outputFile) throws IOException {
        if (inputPdfs == null || inputPdfs.isEmpty()) {
            throw new IllegalArgumentException("At least one input PDF is required to merge");
        }
        if (outputFile.getParent() != null) {
            Files.createDirectories(outputFile.getParent());
        }

        PDFMergerUtility merger = new PDFMergerUtility();
        merger.setDestinationFileName(outputFile.toString());
        for (Path pdf : inputPdfs) {
            merger.addSource(pdf.toFile());
        }
        merger.mergeDocuments(org.apache.pdfbox.io.IOUtils.createMemoryOnlyStreamCache());
        LOGGER.info("Merged {} PDF(s) into {}", inputPdfs.size(), outputFile);
    }

    /**
     * Sets basic document metadata (title, author, subject) on a PDF
     * before saving.
     *
     * @param document the PDF document to annotate
     * @param title    the document title
     * @param author   the document author
     * @param subject  the document subject
     */
    public static void setMetadata(PDDocument document, String title, String author, String subject) {
        var info = document.getDocumentInformation();
        if (title != null) {
            info.setTitle(title);
        }
        if (author != null) {
            info.setAuthor(author);
        }
        if (subject != null) {
            info.setSubject(subject);
        }
    }

    /**
     * Returns the number of pages in a PDF file.
     *
     * @param pdfFile the PDF file to inspect
     * @return the page count
     * @throws IOException if the file cannot be read
     */
    public static int getPageCount(Path pdfFile) throws IOException {
        try (PDDocument document = org.apache.pdfbox.Loader.loadPDF(pdfFile.toFile())) {
            return document.getNumberOfPages();
        }
    }
}
