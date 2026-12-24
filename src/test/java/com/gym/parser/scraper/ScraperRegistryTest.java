package com.gym.parser.scraper;

import com.doubletuck.gym.common.model.College;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ScraperRegistryTest {

    @Test
    public void everyRegisteredScraperIsForItsCollege() {
        // Catches a copy-pasted scraper registered under, or returning, the wrong college.
        for (College college : ScraperRegistry.supportedColleges()) {
            AbstractScraper scraper = ScraperRegistry.create(college, 2026);
            assertEquals(college, scraper.getCollege(), "Scraper registered for " + college);
            assertTrue(scraper.getRosterUrl().startsWith("http"), "Roster URL for " + college);
        }
    }

    @Test
    public void unsupportedCollegeIsRejected() {
        College unsupported = Arrays.stream(College.values())
                .filter(college -> !ScraperRegistry.isSupported(college))
                .findFirst()
                .orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> ScraperRegistry.create(unsupported, 2026));
        assertThrows(IllegalArgumentException.class, () -> ScraperRegistry.create(null, 2026));
        assertFalse(ScraperRegistry.isSupported(null));
    }
}
