package com.gym.parser.cli;

import com.doubletuck.gym.common.model.College;
import com.gym.parser.model.Athlete;
import com.gym.parser.scraper.ScraperRegistry;
import picocli.CommandLine;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;

/**
 * Options and helpers shared by commands that scrape a season for one or
 * more colleges. Reports go to standard output; progress goes to standard
 * error, so output can be redirected to a file.
 */
abstract class AbstractRosterCommand implements Callable<Integer> {

    @Spec
    CommandSpec spec;

    @Option(names = {"-y", "--year"}, required = true, paramLabel = "YEAR",
            description = "The season, by its spring year: 2027 is the 2026-27 season.")
    int year;

    @ArgGroup(exclusive = true, multiplicity = "1")
    CollegeSelection selection;

    static class CollegeSelection {
        @Option(names = {"-c", "--college"}, required = true, split = ",", paramLabel = "COLLEGE",
                description = "A college, e.g. florida. Repeat the option or separate names with commas. "
                        + "Run 'list' for the names.")
        List<College> colleges;

        @Option(names = "--all", required = true,
                description = "Every supported college that had a team in the season.")
        boolean all;
    }

    /**
     * Returns the colleges to process: those named with {@code -c}, or with
     * {@code --all} every supported college that had a team in the season.
     *
     * @throws CommandLine.ParameterException if a named college has no
     *         scraper or had no team in the season.
     */
    List<College> selectedColleges() {
        if (selection.all) {
            return ScraperRegistry.supportedColleges().stream()
                    .filter(college -> college.hasTeamIn(year))
                    .toList();
        }
        Set<College> colleges = new LinkedHashSet<>(selection.colleges);
        List<String> unsupported = colleges.stream()
                .filter(college -> !ScraperRegistry.isSupported(college))
                .map(College::name)
                .toList();
        if (!unsupported.isEmpty()) {
            throw new CommandLine.ParameterException(spec.commandLine(),
                    "No scraper exists for: " + String.join(", ", unsupported) + ". Run 'list' to see the supported colleges.");
        }
        List<String> noTeam = colleges.stream()
                .filter(college -> !college.hasTeamIn(year))
                .map(college -> college.name() + " (" + Seasons.describe(college) + ")")
                .toList();
        if (!noTeam.isEmpty()) {
            throw new CommandLine.ParameterException(spec.commandLine(),
                    "No team in " + year + " for: " + String.join(", ", noTeam) + ".");
        }
        return new ArrayList<>(colleges);
    }

    /**
     * Returns the supported colleges that {@code --all} leaves out because
     * they had no team in the season. Empty when colleges are named.
     */
    List<College> collegesWithoutTeam() {
        if (!selection.all) {
            return List.of();
        }
        return ScraperRegistry.supportedColleges().stream()
                .filter(college -> !college.hasTeamIn(year))
                .toList();
    }

    /**
     * Reports on standard error each college that {@code --all} leaves out.
     */
    void reportCollegesWithoutTeam() {
        for (College college : collegesWithoutTeam()) {
            err().printf("%s %d: skipped, no team that season (%s)%n", college, year, Seasons.describe(college));
        }
        err().flush();
    }

    /**
     * Describes the colleges {@code --all} left out, for a run's summary.
     *
     * @return e.g. "Skipped 2 with no team in 2027: FISK, IOWASTATE", or
     *         null if none were left out.
     */
    String skippedSummary() {
        List<College> skipped = collegesWithoutTeam();
        if (skipped.isEmpty()) {
            return null;
        }
        return String.format("Skipped %d with no team in %d: %s", skipped.size(), year,
                String.join(", ", skipped.stream().map(College::name).toList()));
    }

    /**
     * Scrapes one college, reporting progress on standard error.
     *
     * @throws RuntimeException if the scrape fails, or finds no athletes,
     *                          which almost always means the site changed.
     */
    List<Athlete> scrape(College college, int index, int total) {
        String prefix = String.format("[%d/%d] %s %d", index, total, college, year);
        err().printf("%s: scraping...%n", prefix);
        err().flush();
        long start = System.currentTimeMillis();
        List<Athlete> athletes = ScraperRegistry.create(college, year).parseAthletes();
        double seconds = (System.currentTimeMillis() - start) / 1000.0;
        if (athletes.isEmpty()) {
            throw new IllegalStateException("No athletes were found. The roster page has probably changed.");
        }
        err().printf("%s: %d athletes (%.1fs)%n", prefix, athletes.size(), seconds);
        err().flush();
        return athletes;
    }

    static String describe(Throwable e) {
        String message = e.getMessage();
        return message == null || message.isBlank() ? e.getClass().getSimpleName() : message;
    }

    PrintWriter out() {
        return spec.commandLine().getOut();
    }

    PrintWriter err() {
        return spec.commandLine().getErr();
    }
}
