package com.gym.parser.cli;

import com.doubletuck.gym.common.model.College;
import com.gym.parser.scraper.ScraperRegistry;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Argument handling only: nothing here scrapes a website.
 */
public class GymRosterCommandTest {

    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();

    private int run(String... args) {
        CommandLine commandLine = GymRosterCommand.commandLine();
        commandLine.setOut(new PrintWriter(out));
        commandLine.setErr(new PrintWriter(err));
        return commandLine.execute(args);
    }

    private static AbstractRosterCommand parse(String... args) {
        CommandLine commandLine = GymRosterCommand.commandLine();
        CommandLine.ParseResult result = commandLine.parseArgs(args);
        return (AbstractRosterCommand) result.subcommand().commandSpec().userObject();
    }

    @Test
    public void listPrintsEverySupportedCollege() {
        assertEquals(0, run("list"));
        assertEquals(ScraperRegistry.supportedColleges().size(), out.toString().strip().lines().count());
        assertTrue(out.toString().contains("FLORIDA"));
    }

    @Test
    public void collegesAreCaseInsensitiveRepeatableAndCommaSeparated() {
        AbstractRosterCommand command = parse("compare", "-c", "florida,LSU", "--college", "Utah", "-c", "lsu", "-y", "2026");
        assertEquals(2026, command.year);
        assertEquals(List.of(College.FLORIDA, College.LSU, College.UTAH), command.selectedColleges());
    }

    @Test
    public void allSelectsEverySupportedCollege() {
        AbstractRosterCommand command = parse("scrape", "--all", "-y", "2027");
        assertEquals(List.copyOf(ScraperRegistry.supportedColleges()), command.selectedColleges());
    }

    @Test
    public void invalidArgumentsExitWithUsageError() {
        assertEquals(2, run("compare", "-c", "flordia", "-y", "2026"));
        assertTrue(err.toString().contains("Unknown college 'flordia'"), err.toString());

        assertEquals(2, run("compare", "-c", "florida", "--all", "-y", "2026"));
        assertEquals(2, run("compare", "-y", "2026"));
        assertEquals(2, run("scrape", "-c", "florida"));
        assertEquals(2, run());
    }

    @Test
    public void collegeWithoutScraperIsRejected() {
        College unsupported = java.util.Arrays.stream(College.values())
                .filter(college -> !ScraperRegistry.isSupported(college))
                .findFirst()
                .orElseThrow();
        assertEquals(2, run("scrape", "-c", unsupported.name(), "-y", "2026"));
        assertTrue(err.toString().contains("No scraper exists for: " + unsupported.name()), err.toString());
    }

    @Test
    public void compareRefusesToSaveScrapesIntoTheDataDirectory() {
        assertEquals(2, run("compare", "-c", "florida", "-y", "2026", "--data-dir", "data", "--save-scraped", "./data"));
        assertTrue(err.toString().contains("must not be the data directory"), err.toString());
    }
}
