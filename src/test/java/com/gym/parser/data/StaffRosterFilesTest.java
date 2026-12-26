package com.gym.parser.data;

import com.doubletuck.gym.common.model.College;
import com.doubletuck.gym.common.model.StaffRole;
import com.gym.parser.model.StaffSource;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks every hand-maintained staff roster in {@code data/} against
 * {@code docs/data-staff-roster.md}. Each test lists all the problems it
 * finds in a file, with line numbers, rather than stopping at the first.
 */
public class StaffRosterFilesTest {

    private static final Path DATA_DIR = Path.of("data");
    private static final String STAFF_SUFFIX = "-staff-roster.csv";
    private static final String HEADER = "COLLEGE_CODE_NAME,YEAR,FIRST_NAME,LAST_NAME,ROLE,TITLE,SOURCE";
    private static final int COLUMNS = 7;
    private static final Pattern YEAR = Pattern.compile("\\d{4}");
    private static final Pattern HTML_ENTITY = Pattern.compile("&(#\\d+|#x\\p{XDigit}+|[a-zA-Z]+);");
    private static final CSVFormat LINE_FORMAT = CSVFormat.RFC4180;

    static Stream<Path> staffFiles() throws IOException {
        try (Stream<Path> files = Files.list(DATA_DIR)) {
            return files.filter(Files::isDirectory)
                    .map(dir -> dir.resolve(dir.getFileName() + STAFF_SUFFIX))
                    .filter(Files::isRegularFile)
                    .sorted()
                    .toList()
                    .stream();
        }
    }

    @Test
    public void everyCollegeFolderHasOneCorrectlyNamedStaffFile() throws IOException {
        assertTrue(Files.isDirectory(DATA_DIR), "Run from the project root: " + DATA_DIR.toAbsolutePath());
        Set<String> collegeNames = Arrays.stream(College.values())
                .map(college -> college.name().toLowerCase())
                .collect(Collectors.toSet());
        List<String> problems = new ArrayList<>();
        try (Stream<Path> dirs = Files.list(DATA_DIR)) {
            for (Path dir : dirs.filter(Files::isDirectory).sorted().toList()) {
                String college = dir.getFileName().toString();
                if (!collegeNames.contains(college)) {
                    problems.add(dir + ": folder name is not a lowercase College enum name");
                }
                String expected = college + STAFF_SUFFIX;
                try (Stream<Path> files = Files.list(dir)) {
                    List<String> staffNames = files.map(file -> file.getFileName().toString())
                            .filter(name -> name.contains("staff"))
                            .sorted()
                            .toList();
                    if (!staffNames.equals(List.of(expected))) {
                        problems.add(dir + ": expected only " + expected + " but found " + staffNames);
                    }
                }
            }
        }
        assertEquals(List.of(), problems);
    }

    @ParameterizedTest
    @MethodSource("staffFiles")
    public void fileEncodingFollowsTheFormat(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        List<String> problems = new ArrayList<>();
        try {
            StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes));
        } catch (CharacterCodingException e) {
            problems.add("not valid UTF-8");
        }
        String text = new String(bytes, StandardCharsets.UTF_8);
        if (text.startsWith("\uFEFF")) {
            problems.add("starts with a byte order mark");
        }
        if (text.indexOf('\r') >= 0) {
            problems.add("contains \\r; lines must end with \\n only");
        }
        if (!text.endsWith("\n")) {
            problems.add("last line does not end with \\n");
        }
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length - 1; i++) {
            if (lines[i].isBlank()) {
                problems.add("line " + (i + 1) + ": blank line");
            }
        }
        assertEquals(List.of(), problems, file.toString());
    }

    @ParameterizedTest
    @MethodSource("staffFiles")
    public void rowsFollowTheFormat(Path file) throws IOException {
        String college = file.getParent().getFileName().toString().toUpperCase();
        College collegeEnum = College.find(college);
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<String> problems = new ArrayList<>();
        if (lines.isEmpty() || !lines.get(0).equals(HEADER)) {
            problems.add("line 1: header must be " + HEADER);
        }

        Set<String> peopleBySeason = new HashSet<>();
        Integer previousYear = null;
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            String at = "line " + (i + 1) + ": ";
            if (line.isBlank()) {
                continue; // reported by fileEncodingFollowsTheFormat
            }
            List<String> values = parseLine(line);
            if (values == null) {
                problems.add(at + "not a valid CSV line: " + line);
                continue;
            }
            if (values.size() != COLUMNS) {
                problems.add(at + "has " + values.size() + " values, expected " + COLUMNS + ": " + line);
                continue;
            }
            if (!line.equals(formatLine(values))) {
                problems.add(at + "quote a value only if it contains a comma or a double quote: " + line);
            }
            for (String value : values) {
                if (!value.equals(value.strip())) {
                    problems.add(at + "value has surrounding spaces: '" + value + "'");
                }
            }

            String code = values.get(0);
            String year = values.get(1);
            String firstName = values.get(2);
            String lastName = values.get(3);
            String role = values.get(4);
            String title = values.get(5);
            String source = values.get(6);

            if (!code.equals(college)) {
                problems.add(at + "COLLEGE_CODE_NAME is '" + code + "', expected " + college);
            }
            if (!YEAR.matcher(year).matches()) {
                problems.add(at + "YEAR is not a four-digit year: '" + year + "'");
            } else {
                int season = Integer.parseInt(year);
                if (collegeEnum != null && !collegeEnum.hasTeamIn(season)) {
                    problems.add(at + "season " + season + " is outside the college's seasons ("
                            + seasons(collegeEnum) + ")");
                }
                if (previousYear != null && season > previousYear) {
                    problems.add(at + "season " + season + " comes after " + previousYear + "; seasons go newest first");
                }
                previousYear = season;
            }
            if (firstName.isEmpty()) {
                problems.add(at + "FIRST_NAME is empty");
            }
            if (lastName.isEmpty()) {
                problems.add(at + "LAST_NAME is empty");
            }
            if (!isStaffRole(role)) {
                problems.add(at + "ROLE is not a StaffRole name: '" + role + "'");
            }
            if (HTML_ENTITY.matcher(title).find()) {
                problems.add(at + "TITLE contains an HTML entity; decode it: '" + title + "'");
            }
            if (!source.isEmpty() && Arrays.stream(StaffSource.values()).noneMatch(value -> value.name().equals(source))) {
                problems.add(at + "SOURCE is not empty or a StaffSource name: '" + source + "'");
            }
            if (!peopleBySeason.add(year + "," + firstName + "," + lastName)) {
                problems.add(at + firstName + " " + lastName + " appears more than once in " + year);
            }
        }
        assertEquals(List.of(), problems, file.toString());
    }

    static String seasons(College college) {
        return "first " + (college.getFirstSeason() == null ? "unknown" : college.getFirstSeason())
                + ", last " + (college.getLastSeason() == null ? "unknown" : college.getLastSeason());
    }

    private static boolean isStaffRole(String role) {
        return Arrays.stream(StaffRole.values()).anyMatch(staffRole -> staffRole.name().equals(role));
    }

    /** Parses one line as a single CSV record, or returns null if it is not one. */
    private static List<String> parseLine(String line) {
        try (CSVParser parser = CSVParser.parse(new StringReader(line), LINE_FORMAT)) {
            List<CSVRecord> records = parser.getRecords();
            return records.size() == 1 ? records.get(0).toList() : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** Writes values as the format requires: quoted only when they contain a comma or a double quote. */
    private static String formatLine(List<String> values) {
        return values.stream()
                .map(value -> value.contains(",") || value.contains("\"")
                        ? "\"" + value.replace("\"", "\"\"") + "\""
                        : value)
                .collect(Collectors.joining(","));
    }
}
