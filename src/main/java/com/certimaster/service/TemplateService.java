package com.certimaster.service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

import org.slf4j.Logger;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import com.certimaster.util.LoggerUtil;
import com.certimaster.util.SVGUtil;

/**
 * Manages the currently loaded SVG certificate template: loading it from
 * disk, validating it, exposing its raw markup and detected placeholder
 * tokens, and swapping it out for a replacement template.
 */
public class TemplateService {

    private static final Logger LOGGER = LoggerUtil.getLogger(TemplateService.class);

    private final StringProperty templatePath = new SimpleStringProperty(this, "templatePath", "");
    private final StringProperty templateContent = new SimpleStringProperty(this, "templateContent", "");

    /**
     * Loads and validates an SVG template file, replacing any
     * previously loaded template.
     *
     * @param svgFile the SVG file to load
     * @return the raw SVG markup that was loaded
     * @throws IOException              if the file cannot be read
     * @throws IllegalArgumentException if the file is not valid SVG
     */
    public String loadTemplate(Path svgFile) throws IOException {
        String content = SVGUtil.loadSvg(svgFile);
        if (!SVGUtil.isValidSvg(content)) {
            throw new IllegalArgumentException("The selected file is not a valid SVG document: " + svgFile.getFileName());
        }
        templatePath.set(svgFile.toAbsolutePath().toString());
        templateContent.set(content);
        LOGGER.info("Loaded SVG template: {}", svgFile);
        return content;
    }

    /**
     * Returns {@code true} if a valid template is currently loaded.
     *
     * @return {@code true} if a template has been loaded
     */
    public boolean hasTemplate() {
        return !templateContent.get().isBlank();
    }

    /**
     * Returns the set of {@code {{PLACEHOLDER}}} token names detected in
     * the currently loaded template.
     *
     * @return the detected placeholder names; empty if no template loaded
     */
    public Set<String> detectPlaceholders() {
        return SVGUtil.extractPlaceholders(templateContent.get());
    }

    public String getTemplatePath() {
        return templatePath.get();
    }

    public StringProperty templatePathProperty() {
        return templatePath;
    }

    public String getTemplateContent() {
        return templateContent.get();
    }

    public StringProperty templateContentProperty() {
        return templateContent;
    }
}
