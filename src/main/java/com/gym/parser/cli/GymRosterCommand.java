package com.gym.parser.cli;

import com.doubletuck.gym.common.model.College;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ScopeType;
import picocli.CommandLine.Spec;

import java.util.Locale;

@Command(name = "cli.sh",
        description = "Scrapes NCAA women's gymnastics athlete rosters from college athletics websites.",
        subcommands = {ListCommand.class, ScrapeCommand.class, CompareCommand.class, StaffCommand.class},
        footerHeading = "%nExamples:%n",
        footer = {
                "  # List the college names",
                "  bin/cli.sh list",
                "  # Print one roster as CSV",
                "  bin/cli.sh scrape -c florida -y 2027",
                "  # Write new roster files into data/ (existing files are skipped)",
                "  bin/cli.sh scrape --all -y 2027 -o data",
                "  # Report how the sites differ from data/, keeping the fresh scrapes for review",
                "  bin/cli.sh compare --all -y 2026 --save-scraped /tmp/scraped",
                "  # Draft this season's coaching staff rows for review (prints only)",
                "  bin/cli.sh staff -c florida -y 2027",
                "",
                "Logs are written to logs/application.log."
        })
public class GymRosterCommand implements Runnable {

    @Spec
    CommandSpec spec;

    @Option(names = {"-h", "--help"}, usageHelp = true, scope = ScopeType.INHERIT,
            description = "Show this help message and exit.")
    boolean help;

    @Override
    public void run() {
        throw new CommandLine.ParameterException(spec.commandLine(), "Missing a command: list, scrape, compare or staff.");
    }

    public static CommandLine commandLine() {
        CommandLine commandLine = new CommandLine(new GymRosterCommand());
        commandLine.registerConverter(College.class, GymRosterCommand::parseCollege);
        return commandLine;
    }

    static College parseCollege(String value) {
        try {
            return College.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new CommandLine.TypeConversionException(
                    String.format("Unknown college '%s'. Run 'list' to see the supported college names.", value));
        }
    }
}
