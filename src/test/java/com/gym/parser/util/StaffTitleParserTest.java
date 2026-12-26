package com.gym.parser.util;

import com.doubletuck.gym.common.model.StaffRole;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class StaffTitleParserTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "Head Coach | HEAD_COACH",
            "Co-Head Coach | HEAD_COACH",
            "Head Women's Gymnastics Coach | HEAD_COACH",
            "Head Coach, Women's Gymnastics | HEAD_COACH",
            "Joy S. Burns Head Women's Gymnastics Coach | HEAD_COACH",
            "The R.C. Rothman UCLA Head Gymnastics Coach | HEAD_COACH",
            "Acting Head Coach | ACTING_HEAD_COACH",
            "Interim Head Coach | ACTING_HEAD_COACH",
            "Interim Gymnastics Head Coach | ACTING_HEAD_COACH",
            "Associate Head Coach | ASSOC_HEAD_COACH",
            "Associate Head Women’s Gymnastics Coach | ASSOC_HEAD_COACH",
            "Associate Head Coach / General Manager | ASSOC_HEAD_COACH",
            "Associate Head Coach/Recruiting Coordinator | ASSOC_HEAD_COACH",
            "Assistant Head Coach | ASST_HEAD_COACH",
            "Fontaine and Langenfeld Women’s Gymnastics First Assistant Coach | FIRST_ASST_COACH",
            "Assistant Coach | ASST_COACH",
            "Assistant Gymnastics Coach | ASST_COACH",
            "Women's Gymnastics Assistant Coach | ASST_COACH",
            "Assistant Coach, Performance Enhancement | ASST_COACH",
            "Assistant Coach/Director of Operations | ASST_COACH",
            "Assistant Coach & Co-Recruiting Coordinator | ASST_COACH",
            "Assistant Coach and Recruiting Coordinator | ASST_COACH",
            "Acting Assistant Coach | ACTING_ASST_COACH",
            "Interim Assistant Coach | INTERIM_ASST_COACH",
            "Graduate Assistant Coach | GRADUATE_ASST_COACH",
            "Graduate Assistant | GRADUATE_ASST_COACH",
            "Grad Assistant | GRADUATE_ASST_COACH",
            "Coaching Assistant | ASST_COACH",
            "Graduate Student Coach | GRADUATE_COACH",
            "Student Assistant Coach | STUDENT_ASST_COACH",
            "Gymnastics Student Coach | STUDENT_COACH",
            "Undergraduate Assistant Coach | UNDERGRAD_ASST_COACH",
            "Volunteer Assistant Coach | VOLUNTEER_ASST_COACH",
            "Volunteer Coach | VOLUNTEER_COACH",
    })
    public void coachingTitlesMapToTheirRole(String title, StaffRole role) {
        assertEquals(new StaffTitleParser.Result(StaffTitleParser.Kind.COACH, role), StaffTitleParser.parse(title));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "Interim Associate Head Coach",
            "Rodgers Family Director of Women’s Gymnastics",
            "Director of Gymnastics",
            "Head Gymnastics Coach Emeritus",
            "Volunteer Assistant",
            "Coach",
            "",
    })
    public void unclearCoachingTitlesAreLeftForReview(String title) {
        assertEquals(new StaffTitleParser.Result(StaffTitleParser.Kind.UNRECOGNIZED, null), StaffTitleParser.parse(title));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "Director of Gymnastics Operations",
            "Director (Gymnastics, Baseball)",
            "Senior Associate Athletics Director (Soccer, Gymnastics)",
            "Athletic Trainer, Gymnastics",
            "Assistant Strength & Conditioning Coach",
            "Strength and Conditioning Coach",
            "Graduate Assistant Strength & Conditioning Coach",
            "Assistant Sports Performance Coach",
            "Assistant Athletic Performance Coach (Football, Women’s Gymnastics, Men’s Golf)",
            "Gymnastics Student Manager",
            "Administrative Assistant",
            "Assistant AD for Financial Aid and Administration-Compliance",
            "Academic Advisor / Assistant Tutor Coordinator",
            "Assistant Communications Director",
            "Chief of Staff",
            "Assistant to the Head Coach",
            "Special Assistant to the Head Coach",
    })
    public void supportTitlesAreLeftOut(String title) {
        assertEquals(new StaffTitleParser.Result(StaffTitleParser.Kind.SUPPORT, null), StaffTitleParser.parse(title));
    }
}
