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

        @Option(names = "--all", required = true, description = "Every supported college.")
        boolean all;
    }

    List<College> selectedColleges() {
        if (selection.all) {
            return new ArrayList<>(ScraperRegistry.supportedColleges());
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
        return new ArrayList<>(colleges);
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
