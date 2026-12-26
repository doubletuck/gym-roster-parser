package com.gym.parser.cli;

import com.doubletuck.gym.common.model.College;
import com.gym.parser.scraper.ScraperRegistry;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Spec;

import java.util.concurrent.Callable;

@Command(name = "list", description = {
        "List the colleges that have a scraper.",
        "Each line is the college's name, followed by its first or last season where known."
})
class ListCommand implements Callable<Integer> {

    @Spec
    CommandSpec spec;

    @Override
    public Integer call() {
        for (College college : ScraperRegistry.supportedColleges()) {
            String seasons = Seasons.describe(college);
            spec.commandLine().getOut().println(seasons.isEmpty()
                    ? college.name()
                    : String.format("%-20s %s", college.name(), seasons));
        }
        return 0;
    }
}
