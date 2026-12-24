package com.gym.parser.exporter;

import com.doubletuck.gym.common.model.AcademicYear;
import com.doubletuck.gym.common.model.College;
import com.doubletuck.gym.common.model.Country;
import com.doubletuck.gym.common.model.State;
import com.gym.parser.exporter.CsvRosterExporter.Headers;
import com.gym.parser.model.Athlete;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class CsvRosterRoundTripTest {

    private static Athlete athlete() {
        Athlete athlete = new Athlete();
        athlete.setCollege(College.FLORIDA);
        athlete.setYear(2026);
        athlete.setFirstName("Lily");
        athlete.setLastName("Bruce");
        athlete.setAcademicYear(AcademicYear.find("SO"));
        athlete.setHomeTown("Houston");
        athlete.setHomeState(State.find("TX"));
        athlete.setHomeCountry(Country.USA);
        athlete.setClub("World Champions Centre");
        athlete.setEvent("VT,UB");
        return athlete;
    }

    @Test
    public void pathFollowsTheDataDirectoryConvention() {
        assertEquals(Path.of("data/ucla/2027-ucla-athlete-roster.csv"),
                CsvRosterExporter.athleteRosterPath(Path.of("data"), College.UCLA, 2027));
    }

    @Test
    public void writtenFileReadsBackAsTheSameRows(@TempDir Path dir) throws IOException {
        Athlete athlete = athlete();
        Athlete sparse = new Athlete();
        sparse.setCollege(College.FLORIDA);
        sparse.setYear(2026);
        sparse.setFirstName("Solo");

        Path file = CsvRosterExporter.athleteRosterPath(dir, College.FLORIDA, 2026);
        CsvRosterExporter.writeToFile(List.of(athlete, sparse), file.toFile(), false);

        List<Map<Headers, String>> rows = CsvRosterReader.read(file);
        assertEquals(List.of(CsvRosterExporter.toRow(athlete), CsvRosterExporter.toRow(sparse)), rows);
        assertEquals("VT,UB", rows.get(0).get(Headers.EVENT));
        assertEquals("", rows.get(1).get(Headers.LAST_NAME));
        assertEquals(String.join(",", "COLLEGE_CODE_NAME", "YEAR", "FIRST_NAME", "LAST_NAME", "ACADEMIC_YEAR",
                "HOME_TOWN", "HOME_STATE", "HOME_COUNTRY", "CLUB", "EVENT"), Files.readAllLines(file).get(0));
    }

    @Test
    public void existingFileIsNotOverwrittenUnlessAsked(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("roster.csv");
        Files.writeString(file, "keep me");
        assertThrows(IOException.class, () -> CsvRosterExporter.writeToFile(List.of(athlete()), file.toFile(), false));
        assertEquals("keep me", Files.readString(file));

        CsvRosterExporter.writeToFile(List.of(athlete()), file.toFile(), true);
        assertEquals(2, Files.readAllLines(file).size());
    }
}
