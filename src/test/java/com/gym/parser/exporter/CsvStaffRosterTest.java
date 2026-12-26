package com.gym.parser.exporter;

import com.doubletuck.gym.common.model.College;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reads the staff files in data/ (read-only) to check that the reader
 * understands them and that drafts print in the same format.
 */
public class CsvStaffRosterTest {

    private static final Path DATA = Path.of("data");

    @Test
    public void everyStaffFileReadsAndPrintsBackUnchanged() throws IOException {
        List<Path> files = new ArrayList<>();
        try (Stream<Path> folders = Files.list(DATA)) {
            folders.filter(Files::isDirectory).forEach(folder ->
                    files.add(folder.resolve(folder.getFileName() + "-staff-roster.csv")));
        }
        files.removeIf(file -> !Files.exists(file));
        assertFalse(files.isEmpty());
        for (Path file : files) {
            StringBuilder printed = new StringBuilder();
            CsvStaffRoster.write(CsvStaffRoster.read(file), printed);
            assertEquals(Files.readString(file, StandardCharsets.UTF_8), printed.toString(), file.toString());
        }
    }

    @Test
    public void staffRosterPathFollowsTheDataLayout() {
        assertEquals(Path.of("data", "florida", "florida-staff-roster.csv"),
                CsvStaffRoster.staffRosterPath(DATA, College.FLORIDA));
    }

    @Test
    public void missingFileReadsAsNoRows() throws IOException {
        assertTrue(CsvStaffRoster.read(Path.of("data", "no-such-college", "no-such-college-staff-roster.csv")).isEmpty());
    }
}
