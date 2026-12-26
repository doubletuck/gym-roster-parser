package com.gym.parser.data;

import com.doubletuck.gym.common.model.College;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the names of the athlete roster files in {@code data/}: each
 * names its folder's college and a season in which that college had a
 * team. The files' contents are not checked here.
 */
public class AthleteRosterFilesTest {

    private static final Path DATA_DIR = Path.of("data");
    private static final Pattern ATHLETE_FILE = Pattern.compile("(\\d{4})-(.+)-athlete-roster\\.csv");

    @Test
    public void athleteFilesAreNamedForTheirCollegeAndASeasonWithATeam() throws IOException {
        assertTrue(Files.isDirectory(DATA_DIR), "Run from the project root: " + DATA_DIR.toAbsolutePath());
        List<String> problems = new ArrayList<>();
        int checked = 0;
        try (Stream<Path> files = Files.walk(DATA_DIR, 2)) {
            for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                String name = file.getFileName().toString();
                if (!name.contains("athlete")) {
                    continue;
                }
                checked++;
                String folder = file.getParent().getFileName().toString();
                Matcher matcher = ATHLETE_FILE.matcher(name);
                if (!matcher.matches() || !matcher.group(2).equals(folder)) {
                    problems.add(file + ": expected <year>-" + folder + "-athlete-roster.csv");
                    continue;
                }
                College college = College.find(folder);
                int season = Integer.parseInt(matcher.group(1));
                if (college != null && !college.hasTeamIn(season)) {
                    problems.add(file + ": season " + season + " is outside the college's seasons ("
                            + StaffRosterFilesTest.seasons(college) + ")");
                }
            }
        }
        assertTrue(checked > 0, "No athlete roster files found under " + DATA_DIR);
        assertEquals(List.of(), problems);
    }
}
