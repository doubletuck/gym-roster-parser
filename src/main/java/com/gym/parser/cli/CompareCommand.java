package com.gym.parser.cli;

import com.doubletuck.gym.common.model.College;
import com.gym.parser.compare.RosterComparer;
import com.gym.parser.compare.RosterComparer.ChangedAthlete;
import com.gym.parser.compare.RosterComparer.FieldChange;
import com.gym.parser.exporter.CsvRosterExporter;
import com.gym.parser.exporter.CsvRosterExporter.Headers;
import com.gym.parser.exporter.CsvRosterReader;
import com.gym.parser.model.Athlete;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Command(name = "compare",
        description = {
                "Scrape athlete rosters and report how they differ from the roster files on record.",
                "Never changes the data directory. Values are shown as: on file -> on site."
        },
        exitCodeListHeading = "%nExit codes:%n",
        exitCodeList = {
                "0:Every roster matches its site.",
                "1:Differences were found.",
                "2:At least one college could not be compared, or the arguments were invalid."
        })
class CompareCommand extends AbstractRosterCommand {

    @Option(names = "--data-dir", paramLabel = "DIR", defaultValue = "${sys:gym.data-dir:-data}",
            description = "The directory holding the roster files on record. Default: ${DEFAULT-VALUE}.")
    Path dataDir;

    @Option(names = "--save-scraped", paramLabel = "DIR",
            description = "Also write each fresh scrape under this directory, in the same layout as the data "
                    + "directory, for review. Files there are replaced. Must not be the data directory.")
    Path saveDir;

    @Override
    public Integer call() {
        if (saveDir != null && saveDir.toAbsolutePath().normalize().equals(dataDir.toAbsolutePath().normalize())) {
            throw new CommandLine.ParameterException(spec.commandLine(),
                    "--save-scraped must not be the data directory: compare never changes the roster files on record.");
        }

        List<College> colleges = selectedColleges();
        List<College> identical = new ArrayList<>();
        List<College> different = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        PrintWriter out = out();

        out.printf("Comparing %d %s for %d with %s (values shown as: on file -> on site)%n",
                colleges.size(), colleges.size() == 1 ? "college" : "colleges", year, dataDir);
        reportCollegesWithoutTeam();

        for (int i = 0; i < colleges.size(); i++) {
            College college = colleges.get(i);
            Path file = CsvRosterExporter.athleteRosterPath(dataDir, college, year);
            try {
                List<Athlete> athletes = scrape(college, i + 1, colleges.size());
                if (saveDir != null) {
                    CsvRosterExporter.writeToFile(athletes, CsvRosterExporter.athleteRosterPath(saveDir, college, year).toFile(), true);
                }
                List<Map<Headers, String>> siteRows = athletes.stream().map(CsvRosterExporter::toRow).toList();

                if (!Files.exists(file)) {
                    out.printf("%n== %s %d: no roster on file at %s; %d athletes on site%n", college, year, file, siteRows.size());
                    different.add(college);
                    continue;
                }

                RosterComparer.Result result = RosterComparer.compare(CsvRosterReader.read(file), siteRows);
                printResult(out, college, result);
                (result.hasDifferences() ? different : identical).add(college);
            } catch (RuntimeException | IOException e) {
                failures.add(String.format("%s: %s", college, describe(e)));
                err().printf("[%d/%d] %s %d: FAILED: %s%n", i + 1, colleges.size(), college, year, describe(e));
                err().flush();
                out.printf("%n== %s %d: FAILED: %s%n", college, year, describe(e));
            }
            out.flush();
        }

        out.printf("%nSummary for %d: %d identical, %d with differences, %d failed.%n",
                year, identical.size(), different.size(), failures.size());
        String skipped = skippedSummary();
        if (skipped != null) {
            out.printf("  %s.%n", skipped);
        }
        if (!different.isEmpty()) {
            out.printf("  Differences: %s%n", different.stream().map(College::name).collect(Collectors.joining(", ")));
        }
        for (String failure : failures) {
            out.printf("  FAILED %s%n", failure);
        }
        if (!failures.isEmpty()) {
            out.println("  Details are in logs/application.log.");
        }
        if (saveDir != null) {
            out.printf("  Fresh scrapes saved under %s%n", saveDir);
        }
        out.flush();

        if (!failures.isEmpty()) return 2;
        return different.isEmpty() ? 0 : 1;
    }

    private void printResult(PrintWriter out, College college, RosterComparer.Result result) {
        if (!result.hasDifferences()) {
            out.printf("%n== %s %d: no differences (%d athletes)%n", college, year, result.fileCount());
            return;
        }
        out.printf("%n== %s %d: %d changed, %d only on site, %d only on file (%d on file, %d on site)%n",
                college, year, result.changed().size(), result.added().size(), result.removed().size(),
                result.fileCount(), result.siteCount());
        for (ChangedAthlete athlete : result.changed()) {
            out.printf("   ~ %s %s%n", athlete.firstName(), athlete.lastName());
            for (FieldChange change : athlete.changes()) {
                out.printf("       %-13s %s -> %s%n", change.field(), shown(change.fileValue()), shown(change.siteValue()));
            }
        }
        for (Map<Headers, String> row : result.added()) {
            out.printf("   + %s  (only on site)%n", summarize(row));
        }
        for (Map<Headers, String> row : result.removed()) {
            out.printf("   - %s  (only on file)%n", summarize(row));
        }
    }

    private static String shown(String value) {
        return value.isEmpty() ? "(blank)" : value;
    }

    private static String summarize(Map<Headers, String> row) {
        String hometown = Stream.of(row.get(Headers.HOME_TOWN), row.get(Headers.HOME_STATE), row.get(Headers.HOME_COUNTRY))
                .filter(value -> !value.isEmpty())
                .collect(Collectors.joining(", "));
        String details = Stream.of(row.get(Headers.ACADEMIC_YEAR), hometown, row.get(Headers.CLUB), row.get(Headers.EVENT))
                .filter(value -> !value.isEmpty())
                .collect(Collectors.joining(" | "));
        String name = row.get(Headers.FIRST_NAME) + " " + row.get(Headers.LAST_NAME);
        return details.isEmpty() ? name.trim() : name.trim() + ": " + details;
    }
}
