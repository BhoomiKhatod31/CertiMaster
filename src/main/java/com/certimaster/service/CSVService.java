package com.certimaster.service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

import com.certimaster.model.Recipient;
import com.certimaster.util.CSVUtil;
import com.certimaster.util.LoggerUtil;

/**
 * Loads recipient data from a CSV file and exposes it as an observable,
 * filterable list for binding directly to the dashboard's
 * {@code TableView}.
 */
public class CSVService {

    private static final Logger LOGGER = LoggerUtil.getLogger(CSVService.class);

    private final StringProperty csvPath = new SimpleStringProperty(this, "csvPath", "");
    private final ObservableList<Recipient> recipients = FXCollections.observableArrayList();
    private final FilteredList<Recipient> filteredRecipients = new FilteredList<>(recipients, r -> true);

    /**
     * Loads recipients from the given CSV file, replacing any previously
     * loaded data.
     *
     * @param csvFile the CSV file to load
     * @return the parsed recipients
     * @throws IOException if the file cannot be read or parsed
     */
    public List<Recipient> loadCsv(Path csvFile) throws IOException {
        List<Recipient> loaded = CSVUtil.parseRecipients(csvFile);
        recipients.setAll(loaded);
        csvPath.set(csvFile.toAbsolutePath().toString());
        LOGGER.info("Loaded {} recipient(s) from {}", loaded.size(), csvFile);
        return loaded;
    }

    /**
     * Returns the live, observable list of all loaded recipients
     * (unfiltered).
     *
     * @return the observable recipient list
     */
    public ObservableList<Recipient> getRecipients() {
        return recipients;
    }

    /**
     * Returns a filtered view of the recipients that updates automatically
     * as the underlying list changes. Suitable for direct
     * {@code TableView} binding.
     *
     * @return the filtered, observable recipient list
     */
    public FilteredList<Recipient> getFilteredRecipients() {
        return filteredRecipients;
    }

    /**
     * Applies a case-insensitive search query across name, unique ID,
     * college, and event fields. Pass {@code null} or a blank string to
     * clear the filter.
     *
     * @param query the search text
     */
    public void search(String query) {
        if (query == null || query.isBlank()) {
            filteredRecipients.setPredicate(r -> true);
            return;
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        filteredRecipients.setPredicate(r ->
                contains(r.getName(), needle) || contains(r.getUniqueId(), needle)
                        || contains(r.getCollege(), needle) || contains(r.getEvent(), needle)
                        || contains(r.getDepartment(), needle));
    }

    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    /**
     * Returns {@code true} if at least one recipient has been loaded.
     *
     * @return {@code true} if recipients are loaded
     */
    public boolean hasRecipients() {
        return !recipients.isEmpty();
    }

    public String getCsvPath() {
        return csvPath.get();
    }

    public StringProperty csvPathProperty() {
        return csvPath;
    }
}
