package com.gym.parser.util;

import com.doubletuck.gym.common.model.AcademicYear;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses an athlete's class from roster text. Adds to
 * {@link AcademicYear#find(String)} the ordinal labels some sites use
 * from the 2026-27 season, which count years in the program: "1st" or
 * "1st Year" is a freshman, "2nd" a sophomore, and so on. Those labels
 * do not say whether an athlete redshirted.
 */
public final class AcademicYearParser {

    private static final Pattern ORDINAL = Pattern.compile("^([1-6])(?:st|nd|rd|th)(?:\\s+(?:yr\\.?|year))?\\.?$",
            Pattern.CASE_INSENSITIVE);

    private static final AcademicYear[] BY_YEAR_IN_PROGRAM = {
            AcademicYear.FR, AcademicYear.SO, AcademicYear.JR,
            AcademicYear.SR, AcademicYear.FIFTH_YR, AcademicYear.SIXTH_YR
    };

    private AcademicYearParser() {
    }

    public static AcademicYear parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Matcher matcher = ORDINAL.matcher(text.trim());
        if (matcher.matches()) {
            return BY_YEAR_IN_PROGRAM[Integer.parseInt(matcher.group(1)) - 1];
        }
        return AcademicYear.find(text.trim());
    }
}
