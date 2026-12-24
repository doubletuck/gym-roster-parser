package com.gym.parser.exporter;

import com.gym.parser.exporter.CsvRosterExporter.Headers;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Reads an athlete roster CSV written by {@link CsvRosterExporter}
 * (or edited by hand in the same format).
 */
public class CsvRosterReader {

    private static final CSVFormat READ_FORMAT = CSVFormat.RFC4180.builder()
            .setHeader()
            .setSkipHeaderRecord(true)
            .setIgnoreEmptyLines(true)
            .get();

    /**
     * @return One map per data row, keyed by column. Missing values are empty strings.
     * @throws IOException if the file cannot be read or lacks one of the {@link Headers} columns.
     */
    public static List<Map<Headers, String>> read(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
             CSVParser parser = CSVParser.builder().setReader(reader).setFormat(READ_FORMAT).get()) {

            for (Headers header : Headers.values()) {
                if (!parser.getHeaderMap().containsKey(header.name())) {
                    throw new IOException(String.format("The file '%s' has no %s column.", file, header.name()));
                }
            }

            List<Map<Headers, String>> rows = new ArrayList<>();
            for (CSVRecord record : parser) {
                Map<Headers, String> row = new EnumMap<>(Headers.class);
                for (Headers header : Headers.values()) {
                    row.put(header, record.isSet(header.name()) ? record.get(header.name()) : "");
                }
                rows.add(row);
            }
            return rows;
        }
    }
}
