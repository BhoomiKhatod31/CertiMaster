package com.certimaster.service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import com.certimaster.model.History;
import com.certimaster.model.Statistics;
import com.certimaster.util.CSVUtil;
import com.certimaster.util.LoggerUtil;

/**
 * Tracks the history of certificate generation runs for the current
 * application session and derives aggregated {@link Statistics} across
 * them. History is held in memory for this build; persisting it across
 * application restarts is a natural follow-up enhancement.
 */
public class HistoryService {

    private static final Logger LOGGER = LoggerUtil.getLogger(HistoryService.class);

    private final ObservableList<History> entries = FXCollections.observableArrayList();

    /**
     * Records a completed generation run.
     *
     * @param entry the history entry to record
     */
    public void addEntry(History entry) {
        if (entry == null) {
            return;
        }
        entries.add(0, entry);
        LOGGER.info("Recorded generation history entry: {}", entry);
    }

    /**
     * Returns the live, observable list of all recorded history entries,
     * most recent first.
     *
     * @return the observable history list
     */
    public ObservableList<History> getEntries() {
        return entries;
    }

    /**
     * Computes aggregated {@link Statistics} across all recorded history
     * entries in this session.
     *
     * @return the aggregated statistics
     */
    public Statistics computeStatistics() {
        Statistics statistics = new Statistics();
        long totalDuration = 0;

        for (History entry : entries) {
            statistics.setTotalSuccess(statistics.getTotalSuccess() + entry.getSuccessCount());
            statistics.setTotalFailure(statistics.getTotalFailure() + entry.getFailureCount());
            totalDuration += entry.getDurationMillis();
            if (statistics.getLastGenerationDate() == null
                    || (entry.getTimestamp() != null && entry.getTimestamp().isAfter(statistics.getLastGenerationDate()))) {
                statistics.setLastGenerationDate(entry.getTimestamp());
            }
        }

        statistics.recomputeTotalGenerated();
        if (!entries.isEmpty()) {
            statistics.setAverageGenerationTimeMillis((double) totalDuration / entries.size());
        }
        return statistics;
    }

    /**
     * Exports aggregated statistics to a CSV file of label/value pairs.
     *
     * @param outputFile the destination CSV file
     * @throws IOException if the export fails
     */
    public void exportStatisticsCsv(Path outputFile) throws IOException {
        Statistics statistics = computeStatistics();

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] {"Total Generation Runs", String.valueOf(entries.size())});
        rows.add(new String[] {"Total Certificates Generated", String.valueOf(statistics.getTotalGenerated())});
        rows.add(new String[] {"Total Success", String.valueOf(statistics.getTotalSuccess())});
        rows.add(new String[] {"Total Failure", String.valueOf(statistics.getTotalFailure())});
        rows.add(new String[] {"Average Generation Time (ms)", String.format("%.2f", statistics.getAverageGenerationTimeMillis())});
        rows.add(new String[] {"Last Generation Date", String.valueOf(statistics.getLastGenerationDate())});

        CSVUtil.writeKeyValueCsv(outputFile, rows);
        LOGGER.info("Exported statistics CSV to {}", outputFile);
    }

    /**
     * Clears all recorded history entries from the current session.
     */
    public void clear() {
        entries.clear();
    }
}
