package com.gym.parser.cli;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Runs the command line interface when the application starts with the
 * {@code cli} profile, as bin/cli.sh does. Without that profile the
 * application runs as the REST service and this class is not loaded.
 */
@Component
@Profile("cli")
public class CliRunner implements CommandLineRunner, ExitCodeGenerator {

    private int exitCode;

    @Override
    public void run(String... args) {
        exitCode = GymRosterCommand.commandLine().execute(args);
    }

    @Override
    public int getExitCode() {
        return exitCode;
    }
}
