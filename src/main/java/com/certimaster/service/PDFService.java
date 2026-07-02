package com.certimaster.service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.slf4j.Logger;

import com.certimaster.util.LoggerUtil;
import com.certimaster.util.PDFUtil;

/**
 * Service-layer wrapper around {@link PDFUtil} providing PDF export
 * operations for generated certificates: single-certificate export and
 * combining a batch into one printable document.
 */
public class PDFService {

    private static final Logger LOGGER = LoggerUtil.getLogger(PDFService.class);

    /**
     * Exports a rendered certificate image as a single-page PDF.
     *
     * @param certificateImage the rendered certificate image
     * @param outputFile       the destination PDF file
     * @throws IOException if the export fails
     */
    public void exportCertificate(BufferedImage certificateImage, Path outputFile) throws IOException {
        PDFUtil.imageToPdf(certificateImage, outputFile);
        LOGGER.info("Exported certificate PDF to {}", outputFile);
    }

    /**
     * Merges a batch of previously exported certificate PDFs into a single
     * combined PDF, in the given order.
     *
     * @param certificatePdfs the individual PDF files to combine
     * @param outputFile      the destination combined PDF file
     * @throws IOException if the merge fails
     */
    public void mergeBatch(List<Path> certificatePdfs, Path outputFile) throws IOException {
        PDFUtil.mergePdfs(certificatePdfs, outputFile);
        LOGGER.info("Merged {} certificate PDF(s) into {}", certificatePdfs.size(), outputFile);
    }
}
