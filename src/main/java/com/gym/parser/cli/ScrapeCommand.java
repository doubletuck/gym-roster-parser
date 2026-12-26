package com.gym.parser.cli;

import com.doubletuck.gym.common.model.College;
import com.gym.parser.exporter.CsvRosterExporter;
import com.gym.parser.model.Athlete;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Command(name = "scrape",
        description = {
                "Scrape athlete rosters.",
                "Without --output-dir, prints the rosters as one CSV on standard output.",
                "With it, writes one file per college as <dir>/<college>/<year>-<college>-athlete-roster.csv."
        },
        exitCodeListHeading = "%nExit codes:%n",
        exitCodeList = {"0:Every college was scraped.", "1:At least one college failed.", "2:Invalid arguments."})
class ScrapeCommand extends AbstractRosterCommand {

    @Option(names = {"-o", "--output-dir"}, paramLabel = "DIR",
            description = "Write one CSV per college under this directory, e.g. data.")
    Path outputDir;

    @Option(names = "--overwrite",
            description = "Replace roster files that already exist. Without it, existing files are skipped.")
    boolean overwrite;

    @Override
    public Integer call() throws IOException {
        List<College> colleges = selectedColleges();
        List<String> failures = new ArrayList<>();
        List<Athlete> toStandardOutput = new ArrayList<>();
        reportCollegesWithoutTeam();

        for (int i = 0; i < colleges.size(); i++) {
            College college = colleges.get(i);
            Path file = outputDir == null ? null : CsvRosterExporter.athleteRosterPath(outputDir, college, year);
            if (file != null && Files.exists(file) && !overwrite) {
                failures.add(String.format("%s: %s already exists (use --overwrite to replace it)", college, file));
                err().printf("[%d/%d] %s %d: skipped, %s already exists%n", i + 1, colleges.size(), college, year, file);
                continue;
            }
            try {
                List<Athlete> athletes = scrape(college, i + 1, colleges.size());
                if (file == null) {
                    toStandardOutput.addAll(athletes);
                } else {
                    CsvRosterExporter.writeToFile(athletes, file.toFile(), overwrite);
                    err().printf("    wrote %s%n", file);
                }
            } catch (RuntimeException | IOException e) {
                failures.add(String.format("%s: %s", college, describe(e)));
                err().printf("[%d/%d] %s %d: FAILED: %s%n", i + 1, colleges.size(), college, year, describe(e));
            }
        }

        if (outputDir == null && !toStandardOutput.isEmpty()) {
            CsvRosterExporter.write(toStandardOutput, out());
        }

        if (colleges.size() > 1 || !failures.isEmpty()) {
            err().printf("%nScraped %d of %d colleges.%n", colleges.size() - failures.size(), colleges.size());
            for (String failure : failures) {
                err().printf("  FAILED %s%n", failure);
            }
        }
        String skipped = skippedSummary();
        if (skipped != null) {
            err().printf("%s.%n", skipped);
        }
        err().flush();
        return failures.isEmpty() ? 0 : 1;
    }
}
