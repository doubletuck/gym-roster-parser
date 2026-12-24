package com.gym.parser.cli;

import com.doubletuck.gym.common.model.College;
import com.gym.parser.scraper.ScraperRegistry;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Spec;

import java.util.concurrent.Callable;

@Command(name = "list", description = "List the colleges that have a scraper.")
class ListCommand implements Callable<Integer> {

    @Spec
    CommandSpec spec;

    @Override
    public Integer call() {
        for (College college : ScraperRegistry.supportedColleges()) {
            spec.commandLine().getOut().println(college.name());
        }
        return 0;
    }
}
