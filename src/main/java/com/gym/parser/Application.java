package com.gym.parser;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Runs as a REST service by default. With the {@code cli} profile (see
 * bin/cli.sh) it runs one command line command and exits with its exit code.
 */
@SpringBootApplication
public class Application {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(Application.class, args);
        if (context.getEnvironment().matchesProfiles("cli")) {
            System.exit(SpringApplication.exit(context));
        }
    }
}
