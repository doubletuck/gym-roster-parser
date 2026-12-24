package com.gym.parser.compare;

import com.gym.parser.exporter.CsvRosterExporter.Headers;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Compares the athlete roster on file with a fresh scrape of the same college
 * and season. Athletes are matched by first and last name, ignoring case and
 * extra whitespace; every column of matched athletes is then compared.
 */
public final class RosterComparer {

    private RosterComparer() {
    }

    public record FieldChange(Headers field, String fileValue, String siteValue) {
    }

    public record ChangedAthlete(String firstName, String lastName, List<FieldChange> changes) {
    }

    /**
     * @param changed Athletes in both, with at least one differing column. In file order.
     * @param added   Athletes on the site but not in the file. In site order.
     * @param removed Athletes in the file but not on the site. In file order.
     */
    public record Result(int fileCount, int siteCount,
                         List<ChangedAthlete> changed,
                         List<Map<Headers, String>> added,
                         List<Map<Headers, String>> removed) {

        public boolean hasDifferences() {
            return !changed.isEmpty() || !added.isEmpty() || !removed.isEmpty();
        }
    }

    public static Result compare(List<Map<Headers, String>> fileRows, List<Map<Headers, String>> siteRows) {
        Map<String, Map<Headers, String>> fileByKey = indexByName(fileRows);
        Map<String, Map<Headers, String>> siteByKey = indexByName(siteRows);

        List<ChangedAthlete> changed = new ArrayList<>();
        List<Map<Headers, String>> removed = new ArrayList<>();
        for (Map.Entry<String, Map<Headers, String>> entry : fileByKey.entrySet()) {
            Map<Headers, String> fileRow = entry.getValue();
            Map<Headers, String> siteRow = siteByKey.get(entry.getKey());
            if (siteRow == null) {
                removed.add(fileRow);
                continue;
            }
            List<FieldChange> changes = new ArrayList<>();
            for (Headers field : Headers.values()) {
                String fileValue = valueOf(fileRow, field);
                String siteValue = valueOf(siteRow, field);
                if (!fileValue.equals(siteValue)) {
                    changes.add(new FieldChange(field, fileValue, siteValue));
                }
            }
            if (!changes.isEmpty()) {
                changed.add(new ChangedAthlete(valueOf(fileRow, Headers.FIRST_NAME), valueOf(fileRow, Headers.LAST_NAME), changes));
            }
        }

        List<Map<Headers, String>> added = new ArrayList<>();
        for (Map.Entry<String, Map<Headers, String>> entry : siteByKey.entrySet()) {
            if (!fileByKey.containsKey(entry.getKey())) {
                added.add(entry.getValue());
            }
        }

        return new Result(fileRows.size(), siteRows.size(), changed, added, removed);
    }

    /**
     * Keys rows by normalized name. Two rows with the same name (which the
     * data's unique key does not allow, but a scrape might produce) are kept
     * apart by numbering the repeats, so neither is silently dropped.
     */
    private static Map<String, Map<Headers, String>> indexByName(List<Map<Headers, String>> rows) {
        Map<String, Map<Headers, String>> byKey = new LinkedHashMap<>();
        for (Map<Headers, String> row : rows) {
            String baseKey = normalize(valueOf(row, Headers.FIRST_NAME)) + "|" + normalize(valueOf(row, Headers.LAST_NAME));
            String key = baseKey;
            for (int n = 2; byKey.containsKey(key); n++) {
                key = baseKey + "#" + n;
            }
            byKey.put(key, row);
        }
        return byKey;
    }

    private static String normalize(String name) {
        return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private static String valueOf(Map<Headers, String> row, Headers field) {
        return Objects.toString(row.get(field), "");
    }
}
