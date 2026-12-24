package com.gym.parser.util;

import com.doubletuck.gym.common.model.AcademicYear;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class AcademicYearParserTest {

    @Test
    public void ordinalLabelsCountYearsInTheProgram() {
        assertEquals(AcademicYear.FR, AcademicYearParser.parse("1st"));
        assertEquals(AcademicYear.SO, AcademicYearParser.parse("2nd Year"));
        assertEquals(AcademicYear.JR, AcademicYearParser.parse(" 3rd "));
        assertEquals(AcademicYear.SR, AcademicYearParser.parse("4th Yr."));
        assertEquals(AcademicYear.FIFTH_YR, AcademicYearParser.parse("5th"));
        assertEquals(AcademicYear.SIXTH_YR, AcademicYearParser.parse("6th year"));
    }

    @Test
    public void otherLabelsAreFoundAsBefore() {
        assertEquals(AcademicYear.find("So."), AcademicYearParser.parse("So."));
        assertEquals(AcademicYear.find("R-Fr."), AcademicYearParser.parse("R-Fr."));
        assertEquals(AcademicYear.find("Senior"), AcademicYearParser.parse("Senior"));
    }

    @Test
    public void blankIsNull() {
        assertNull(AcademicYearParser.parse(null));
        assertNull(AcademicYearParser.parse(" "));
    }
}
