package com.gym.parser.cli;

import com.doubletuck.gym.common.model.College;
import com.gym.parser.exporter.CsvStaffRoster;
import com.gym.parser.model.StaffListing;
import com.gym.parser.model.StaffMember;
import com.gym.parser.scraper.ScraperRegistry;
import com.gym.parser.staff.StaffDrafter;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Command(name = "staff",
        description = {
                "Draft coaching staff rows from the roster pages, for review.",
                "Prints the drafts as one CSV in the staff roster format on standard output, and on standard error "
                        + "what to check: titles it could not map to a role, support staff it left out, and changes "
                        + "from the latest season in the staff file. It never writes files: staff files are kept by hand.",
                "Use it for the current season. Sites often show their current staff on past seasons' pages."
        },
        exitCodeListHeading = "%nExit codes:%n",
        exitCodeList = {"0:Every college was read.", "1:At least one college failed or had no staff table.",
                "2:Invalid arguments."})
class StaffCommand extends AbstractRosterCommand {

    @Option(names = "--data-dir", paramLabel = "DIR", defaultValue = "${sys:gym.data-dir:-data}",
            description = "Where the staff files are read from, to split names as they are already recorded "
                    + "and to compare with earlier seasons. Default: ${DEFAULT-VALUE}.")
    Path dataDir;

    @Override
    public Integer call() throws IOException {
        List<College> colleges = selectedColleges();
        List<String> failures = new ArrayList<>();
        List<StaffMember> drafted = new ArrayList<>();
        reportCollegesWithoutTeam();

        for (int i = 0; i < colleges.size(); i++) {
            College college = colleges.get(i);
            String prefix = String.format("[%d/%d] %s %d", i + 1, colleges.size(), college, year);
            err().printf("%s: reading staff...%n", prefix);
            err().flush();
            try {
                long start = System.currentTimeMillis();
                List<StaffListing> listings = ScraperRegistry.create(college, year).parseStaff();
                double seconds = (System.currentTimeMillis() - start) / 1000.0;
                if (listings.isEmpty()) {
                    throw new IllegalStateException("No staff table was found on the roster page or the coaches page.");
                }
                List<StaffMember> onFile = CsvStaffRoster.read(CsvStaffRoster.staffRosterPath(dataDir, college));
                StaffDrafter.Draft draft = StaffDrafter.draft(college, year, listings, onFile);
                drafted.addAll(draft.rows());
                report(prefix, draft, seconds);
            } catch (RuntimeException | IOException e) {
                failures.add(String.format("%s: %s", college, describe(e)));
                err().printf("%s: FAILED: %s%n", prefix, describe(e));
            }
        }

        if (!drafted.isEmpty()) {
            CsvStaffRoster.write(drafted, out());
        }

        if (colleges.size() > 1 || !failures.isEmpty()) {
            err().printf("%nRead %d of %d colleges; drafted %d rows.%n",
                    colleges.size() - failures.size(), colleges.size(), drafted.size());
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

    private void report(String prefix, StaffDrafter.Draft draft, double seconds) {
        err().printf("%s: %d coaches, %d titles not recognized, %d support staff left out (%.1fs)%n",
                prefix, draft.rows().size(), draft.unrecognized().size(), draft.support().size(), seconds);
        for (StaffListing listing : draft.unrecognized()) {
            err().printf("    NOT RECOGNIZED, left out: %s, \"%s\"%n", listing.name(), listing.title());
        }
        for (String note : draft.notes()) {
            err().printf("    check: %s%n", note);
        }
        for (StaffListing listing : draft.support()) {
            err().printf("    support, left out: %s, \"%s\"%n", listing.name(), listing.title());
        }
        err().flush();
    }
}
