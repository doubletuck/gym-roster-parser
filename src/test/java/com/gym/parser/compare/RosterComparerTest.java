package com.gym.parser.compare;

import com.gym.parser.exporter.CsvRosterExporter.Headers;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RosterComparerTest {

    private static Map<Headers, String> row(String first, String last, String academicYear, String town) {
        Map<Headers, String> row = new EnumMap<>(Headers.class);
        for (Headers header : Headers.values()) row.put(header, "");
        row.put(Headers.COLLEGE_CODE_NAME, "FLORIDA");
        row.put(Headers.YEAR, "2026");
        row.put(Headers.FIRST_NAME, first);
        row.put(Headers.LAST_NAME, last);
        row.put(Headers.ACADEMIC_YEAR, academicYear);
        row.put(Headers.HOME_TOWN, town);
        return row;
    }

    @Test
    public void identicalRostersHaveNoDifferences() {
        List<Map<Headers, String>> roster = List.of(row("Kayla", "DiCello", "JR", "Boyds"));
        RosterComparer.Result result = RosterComparer.compare(roster, roster);
        assertFalse(result.hasDifferences());
        assertEquals(1, result.fileCount());
        assertEquals(1, result.siteCount());
    }

    @Test
    public void changedFieldsAreReportedWithFileAndSiteValues() {
        RosterComparer.Result result = RosterComparer.compare(
                List.of(row("Kayla", "DiCello", "REDSHIRT_SO", "Boyds")),
                List.of(row("Kayla", "DiCello", "JR", "Boyds")));

        assertEquals(1, result.changed().size());
        RosterComparer.ChangedAthlete athlete = result.changed().get(0);
        assertEquals("Kayla", athlete.firstName());
        assertEquals(List.of(new RosterComparer.FieldChange(Headers.ACADEMIC_YEAR, "REDSHIRT_SO", "JR")), athlete.changes());
        assertTrue(result.added().isEmpty());
        assertTrue(result.removed().isEmpty());
    }

    @Test
    public void athletesOnlyOnOneSideAreAddedOrRemoved() {
        RosterComparer.Result result = RosterComparer.compare(
                List.of(row("Lily", "Bruce", "SO", "Houston"), row("Gone", "Gymnast", "SR", "Ocala")),
                List.of(row("Lily", "Bruce", "SO", "Houston"), row("New", "Freshman", "FR", "Tampa")));

        assertTrue(result.changed().isEmpty());
        assertEquals("New", result.added().get(0).get(Headers.FIRST_NAME));
        assertEquals("Gone", result.removed().get(0).get(Headers.FIRST_NAME));
    }

    @Test
    public void namesMatchIgnoringCaseAndSpacingButCaseChangesAreReported() {
        RosterComparer.Result result = RosterComparer.compare(
                List.of(row("Mary Kate", "Mckenzie", "SO", "Houston")),
                List.of(row("Mary  Kate", "McKenzie", "SO", "Houston")));

        assertTrue(result.added().isEmpty(), "Same athlete, not a new one");
        assertTrue(result.removed().isEmpty());
        assertEquals(1, result.changed().size());
        List<Headers> fields = result.changed().get(0).changes().stream().map(RosterComparer.FieldChange::field).toList();
        assertEquals(List.of(Headers.FIRST_NAME, Headers.LAST_NAME), fields);
    }

    @Test
    public void duplicateNamesAreNotDropped() {
        RosterComparer.Result result = RosterComparer.compare(
                List.of(row("Ann", "Lee", "FR", "Reno")),
                List.of(row("Ann", "Lee", "FR", "Reno"), row("Ann", "Lee", "FR", "Reno")));

        assertEquals(1, result.added().size());
    }
}
