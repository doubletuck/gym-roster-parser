package com.gym.parser.staff;

import com.doubletuck.gym.common.model.StaffRole;
import com.gym.parser.model.StaffListing;
import com.gym.parser.model.StaffMember;
import com.gym.parser.model.StaffSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.doubletuck.gym.common.model.College.LSU;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class StaffDrafterTest {

    private static final List<StaffMember> ON_FILE = List.of(
            new StaffMember(LSU, 2026, "Jay", "Clark", StaffRole.HEAD_COACH, "", null),
            new StaffMember(LSU, 2026, "Courtney", "McCool Griffeth", StaffRole.ASSOC_HEAD_COACH, "", null),
            new StaffMember(LSU, 2026, "Garrett", "Griffeth", StaffRole.ASST_COACH, "", null),
            new StaffMember(LSU, 2026, "Ashleigh", "Clare-Kearney", StaffRole.ASST_COACH, "", null),
            new StaffMember(LSU, 2025, "Ashleigh", "Clare-Kearney", StaffRole.ASST_COACH, "", null));

    @Test
    public void coachesBecomeRowsMostSeniorFirstAndSupportStaffIsLeftOut() {
        StaffDrafter.Draft draft = StaffDrafter.draft(LSU, 2027, List.of(
                new StaffListing("Haleigh Bryant", "Assistant Coach"),
                new StaffListing("Jay Clark", "Head Coach"),
                new StaffListing("Katie Copeland", "Director of Operations"),
                new StaffListing("Bri Jaso", "Special Assistant to the Head Coach")), List.of());

        assertEquals(List.of(
                new StaffMember(LSU, 2027, "Jay", "Clark", StaffRole.HEAD_COACH, "Head Coach", StaffSource.SITE),
                new StaffMember(LSU, 2027, "Haleigh", "Bryant", StaffRole.ASST_COACH, "Assistant Coach", StaffSource.SITE)), draft.rows());
        assertEquals(List.of(
                new StaffListing("Katie Copeland", "Director of Operations"),
                new StaffListing("Bri Jaso", "Special Assistant to the Head Coach")), draft.support());
        assertEquals(List.of(), draft.unrecognized());
    }

    @Test
    public void namesAreSplitAsTheStaffFileRecordsThem() {
        StaffDrafter.Draft draft = StaffDrafter.draft(LSU, 2027, List.of(
                new StaffListing("Courtney  McCool Griffeth", "Associate Head Coach")), ON_FILE);

        StaffMember row = draft.rows().getFirst();
        assertEquals("Courtney", row.firstName());
        assertEquals("McCool Griffeth", row.lastName());
        assertTrue(draft.notes().stream().noneMatch(note -> note.contains("name split")), draft.notes().toString());
    }

    @Test
    public void newLongNamesKeepTheFirstWordAsTheFirstNameAndAreFlagged() {
        StaffDrafter.Draft draft = StaffDrafter.draft(LSU, 2027, List.of(
                new StaffListing("Kaitlin De Guzman", "Assistant Coach")), List.of());

        StaffMember row = draft.rows().getFirst();
        assertEquals("Kaitlin", row.firstName());
        assertEquals("De Guzman", row.lastName());
        assertTrue(draft.notes().contains(
                "Kaitlin De Guzman is new to the staff file; check the name split: first \"Kaitlin\", last \"De Guzman\""),
                draft.notes().toString());
    }

    @Test
    public void quotedNicknamesAndMilitaryRanksAreDroppedAndFlagged() {
        StaffDrafter.Draft draft = StaffDrafter.draft(LSU, 2027, List.of(
                new StaffListing("Dawnita \"Nita\" Teague", "Head Coach"),
                new StaffListing("Lt Col Jessa Liegl", "Assistant Coach"),
                new StaffListing("Capt. Sam Major", "Assistant Coach")), List.of());

        assertEquals(List.of("Dawnita Teague", "Jessa Liegl", "Sam Major"),
                draft.rows().stream().map(row -> row.firstName() + " " + row.lastName()).toList());
        assertTrue(draft.notes().contains(
                "Lt Col Jessa Liegl is new to the staff file; check the name split: first \"Jessa\", last \"Liegl\""),
                draft.notes().toString());
    }

    @Test
    public void aCleanedNameMatchesTheStaffFile() {
        StaffDrafter.Draft draft = StaffDrafter.draft(LSU, 2027, List.of(
                new StaffListing("Maj Jay Clark", "Head Coach")), ON_FILE);

        assertEquals("Clark", draft.rows().getFirst().lastName());
        assertTrue(draft.notes().stream().noneMatch(note -> note.contains("name split")
                || note.contains("not on staff")), draft.notes().toString());
    }

    @Test
    public void someoneListedTwiceKeepsTheMoreSeniorRole() {
        StaffDrafter.Draft draft = StaffDrafter.draft(LSU, 2027, List.of(
                new StaffListing("Jay Clark", "Assistant Coach"),
                new StaffListing("Jay Clark", "Head Coach")), List.of());

        assertEquals(1, draft.rows().size());
        assertEquals(StaffRole.HEAD_COACH, draft.rows().getFirst().role());
        assertTrue(draft.notes().contains("Jay Clark is listed twice; kept HEAD_COACH (\"Head Coach\")"), draft.notes().toString());
    }

    @Test
    public void changesFromTheLatestEarlierSeasonAreNoted() {
        StaffDrafter.Draft draft = StaffDrafter.draft(LSU, 2027, List.of(
                new StaffListing("Jay Clark", "Head Coach"),
                new StaffListing("Courtney McCool Griffeth", "Associate Head Coach"),
                new StaffListing("Garrett Griffeth", "Associate Head Coach / Recruiting Coordinator"),
                new StaffListing("Haleigh Bryant", "Assistant Coach")), ON_FILE);

        assertEquals(List.of(
                "Garrett Griffeth was ASST_COACH in 2026, now ASSOC_HEAD_COACH",
                "Haleigh Bryant was not on staff in 2026",
                "Ashleigh Clare-Kearney (ASST_COACH in 2026) is not listed as a coach"), draft.notes());
    }

    @Test
    public void aSeasonAlreadyOnFileIsNoted() {
        StaffDrafter.Draft draft = StaffDrafter.draft(LSU, 2026, List.of(
                new StaffListing("Jay Clark", "Head Coach")), ON_FILE);

        assertEquals("the staff file already has 4 rows for 2026", draft.notes().getFirst());
    }
}
