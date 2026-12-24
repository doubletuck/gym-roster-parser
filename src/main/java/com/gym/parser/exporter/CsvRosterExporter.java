package com.gym.parser.exporter;

import com.doubletuck.gym.common.model.College;
import com.gym.parser.model.Athlete;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class CsvRosterExporter {

    private final static Logger logger = LoggerFactory.getLogger(CsvRosterExporter.class);

    public enum Headers {
        COLLEGE_CODE_NAME,
        YEAR,
        FIRST_NAME, LAST_NAME,
        ACADEMIC_YEAR,
        HOME_TOWN, HOME_STATE, HOME_COUNTRY,
        CLUB, EVENT;
    }

    static final CSVFormat CSV_FORMAT = CSVFormat.RFC4180.builder()
            .setHeader(Headers.class)
            .setRecordSeparator("\n")
            .get();

    /**
     * The path of an athlete roster file within a data directory, following
     * the repository convention {@code <dataDir>/<college>/<year>-<college>-athlete-roster.csv}.
     */
    public static Path athleteRosterPath(Path dataDir, College college, int year) {
        String name = college.name().toLowerCase(Locale.ROOT);
        return dataDir.resolve(name).resolve(String.format("%d-%s-athlete-roster.csv", year, name));
    }

    public static void writeToFile(Collection<Athlete> athletes, File file, boolean overwriteExistingFile) throws IOException {
        if (file == null) {
            throw new IllegalArgumentException("A file path and name must be provided to export the roster.");
        }

        if (!overwriteExistingFile && file.exists()) {
            throw new IOException(String.format("The file '%s' already exists. Terminating the export to avoid overwriting the existing file.", file.getAbsolutePath()));
        }

        File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException(String.format("Could not create the directory '%s'.", parent.getAbsolutePath()));
        }

        try (Writer fileWriter = new FileWriter(file)) {
            write(athletes, fileWriter);
            logger.info("Roster export to '{}' completed.", file.getAbsolutePath());
        } catch (IOException e) {
            logger.error("An error occurred while writing the college roster athletes to file '{}'.", file.getAbsolutePath(), e);
            throw e;
        }
    }

    /**
     * Writes the header and one row per athlete. The output is flushed but
     * not closed, so it is safe to pass standard output.
     */
    public static void write(Collection<Athlete> athletes, Appendable out) throws IOException {
        CSVPrinter csvPrinter = new CSVPrinter(out, CSV_FORMAT);
        for (Athlete athlete : athletes) {
            csvPrinter.printRecord(toRecord(athlete));
            logger.debug("Writing the following row: {}", athlete);
        }
        csvPrinter.flush();
    }

    /**
     * The values written for an athlete, in {@link Headers} order. Values may be null.
     */
    static List<Object> toRecord(Athlete athlete) {
        return Arrays.asList(
                athlete.getCollege().name(),
                athlete.getYear(),
                athlete.getFirstName(),
                athlete.getLastName(),
                athlete.getAcademicYear() == null ? null : athlete.getAcademicYear().name(),
                athlete.getHomeTown(),
                athlete.getHomeState(),
                athlete.getHomeCountry(),
                athlete.getClub(),
                athlete.getEvent()
        );
    }

    /**
     * An athlete as the text that would appear in each CSV column, with
     * missing values as empty strings: the same shape that
     * {@link CsvRosterReader} returns for a row read from a file.
     */
    public static Map<Headers, String> toRow(Athlete athlete) {
        List<Object> values = toRecord(athlete);
        Map<Headers, String> row = new EnumMap<>(Headers.class);
        for (Headers header : Headers.values()) {
            row.put(header, Objects.toString(values.get(header.ordinal()), ""));
        }
        return row;
    }
}
