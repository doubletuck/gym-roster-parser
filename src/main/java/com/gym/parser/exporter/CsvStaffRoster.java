package com.gym.parser.exporter;

import com.doubletuck.gym.common.model.College;
import com.doubletuck.gym.common.model.StaffRole;
import com.gym.parser.model.StaffMember;
import com.gym.parser.model.StaffSource;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Reads staff roster files and prints staff rows in their format, which is
 * described in {@code docs/data-staff-roster.md}. Staff files are written
 * by hand; nothing here writes to them.
 */
public final class CsvStaffRoster {

    public enum Headers {
        COLLEGE_CODE_NAME,
        YEAR,
        FIRST_NAME, LAST_NAME,
        ROLE,
        TITLE,
        SOURCE
    }

    static final CSVFormat CSV_FORMAT = CSVFormat.RFC4180.builder()
            .setHeader(Headers.class)
            .setRecordSeparator("\n")
            .get();

    private CsvStaffRoster() {
    }

    /**
     * The path of a college's staff roster file within a data directory:
     * {@code <dataDir>/<college>/<college>-staff-roster.csv}.
     */
    public static Path staffRosterPath(Path dataDir, College college) {
        String name = college.name().toLowerCase(Locale.ROOT);
        return dataDir.resolve(name).resolve(name + "-staff-roster.csv");
    }

    /**
     * Reads a staff roster file.
     *
     * @return The rows in file order, or an empty list if the file does not exist.
     * @throws IOException if the file cannot be read, or a row's college,
     *                     year, role or source is not valid.
     */
    public static List<StaffMember> read(Path file) throws IOException {
        List<StaffMember> rows = new ArrayList<>();
        if (!Files.exists(file)) {
            return rows;
        }
        CSVFormat format = CSV_FORMAT.builder().setSkipHeaderRecord(true).get();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            for (CSVRecord record : format.parse(reader)) {
                try {
                    StaffRole role = StaffRole.find(record.get(Headers.ROLE));
                    if (role == null) {
                        throw new IllegalArgumentException("unknown role '" + record.get(Headers.ROLE) + "'");
                    }
                    rows.add(new StaffMember(
                            College.valueOf(record.get(Headers.COLLEGE_CODE_NAME)),
                            Integer.parseInt(record.get(Headers.YEAR)),
                            record.get(Headers.FIRST_NAME),
                            record.get(Headers.LAST_NAME),
                            role,
                            record.get(Headers.TITLE),
                            source(record.get(Headers.SOURCE))));
                } catch (IllegalArgumentException e) {
                    throw new IOException(String.format("%s line %d: %s", file, record.getRecordNumber() + 1, e.getMessage()), e);
                }
            }
        }
        return rows;
    }

    private static StaffSource source(String value) {
        if (value.isEmpty()) {
            return null;
        }
        try {
            return StaffSource.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown source '" + value + "'");
        }
    }

    /**
     * Writes the header and one row per staff member. The output is flushed
     * but not closed, so it is safe to pass standard output.
     */
    public static void write(Collection<StaffMember> rows, Appendable out) throws IOException {
        CSVPrinter printer = new CSVPrinter(out, CSV_FORMAT);
        for (StaffMember row : rows) {
            printer.printRecord(row.college().name(), row.year(), row.firstName(), row.lastName(),
                    row.role().name(), row.title(), row.source() == null ? "" : row.source().name());
        }
        printer.flush();
    }
}
