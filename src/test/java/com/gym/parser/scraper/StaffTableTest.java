package com.gym.parser.scraper;

import com.gym.parser.model.StaffListing;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Staff table selection on small pages written in the shape of the live
 * layouts.
 */
public class StaffTableTest {

    private static List<StaffListing> listings(String html) {
        return AbstractScraper.selectStaffListings(Jsoup.parse(html));
    }

    @Test
    public void sidearmTablesWithAGroupHeadingRowAndAnImageColumn() {
        String html = """
                <table><thead>
                  <tr><th colspan="5" scope="colgroup">Coaching Staff</th></tr>
                  <tr><th>Image</th><th><span>Name</span></th><th>Title</th><th>Email</th><th>Phone Number</th></tr>
                </thead><tbody>
                  <tr><td><a href="/c/1"><img alt="x"></a></td><td><a href="/c/1"><span>Jenny Rowland</span></a><span></span></td>
                      <td>Head Coach</td><td>a@b.c</td><td></td></tr>
                  <tr><td></td><td>Owen Field</td><td> Associate Head Coach / General Manager </td><td></td><td></td></tr>
                </tbody></table>
                <table><thead>
                  <tr><th colspan="5">Support Staff</th></tr>
                  <tr><th>Image</th><th>Name</th><th>Title</th><th>Email</th><th>Phone Number</th></tr>
                </thead><tbody>
                  <tr><td></td><td>Lee Turner</td><td>Director of Gymnastics Operations</td><td></td><td></td></tr>
                </tbody></table>
                """;
        assertEquals(List.of(
                new StaffListing("Jenny Rowland", "Head Coach"),
                new StaffListing("Owen Field", "Associate Head Coach / General Manager"),
                new StaffListing("Lee Turner", "Director of Gymnastics Operations")), listings(html));
    }

    @Test
    public void rosterPlayersTablesWithTheNameInAThCell() {
        String html = """
                <div class="roster-players__group"><table>
                  <thead><tr><th>#</th><th>Name</th><th>Position</th><th>Class</th><th>Hometown</th></tr></thead>
                  <tbody><tr><td>-</td><th>Kailin Chio</th><td>All-Around</td><td>Junior</td><td>Henderson, Nev.</td></tr></tbody>
                </table></div>
                <div class="roster-staff-members-table"><table>
                  <thead><tr><th>Name</th><th>Title</th></tr></thead>
                  <tbody><tr><th>Jay Clark</th><td>Head Coach</td></tr></tbody>
                </table></div>
                """;
        assertEquals(List.of(new StaffListing("Jay Clark", "Head Coach")), listings(html));
    }

    @Test
    public void positionColumnIsTheTitleOnlyInATableWithoutAthleteColumns() {
        String html = """
                <table><thead><tr><th>Name</th><th>Position</th><th>Height</th><th>Class</th></tr></thead>
                  <tbody><tr><td>An Athlete</td><td>All-Around</td><td>5-2</td><td>Junior</td></tr></tbody></table>
                <table><thead><tr><th>Name</th><th>Position</th><th>Social</th></tr></thead>
                  <tbody><tr><td>Tim Garrison</td><td>Head Coach</td><td></td></tr></tbody></table>
                """;
        assertEquals(List.of(new StaffListing("Tim Garrison", "Head Coach")), listings(html));
    }

    @Test
    public void tableWithoutAHeadSectionUsesItsFirstHeaderRow() {
        String html = """
                <table>
                  <tr><th>Name</th><th>Title</th></tr>
                  <tr><td>Andrew Leis</td><td>Head Coach</td></tr>
                </table>
                """;
        assertEquals(List.of(new StaffListing("Andrew Leis", "Head Coach")), listings(html));
    }

    @Test
    public void pageWithoutAStaffTableHasNoListings() {
        String html = """
                <table><thead><tr><th>Name</th><th>Yr.</th><th>Hometown / High School</th></tr></thead>
                  <tbody><tr><td>An Athlete</td><td>Jr.</td><td>Ann Arbor</td></tr></tbody></table>
                """;
        assertTrue(listings(html).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "https://yalebulldogs.com/sports/womens-gymnastics/roster/2027?view=2, https://yalebulldogs.com/sports/womens-gymnastics/coaches/2027",
            "https://utahstateaggies.com/sports/womens-gymnastics/roster/2026-27, https://utahstateaggies.com/sports/womens-gymnastics/coaches/2026-27",
            "https://mgoblue.com/sports/womens-gymnastics/roster, https://mgoblue.com/sports/womens-gymnastics/coaches",
    })
    public void sidearmCoachesUrlFollowsTheRosterUrl(String rosterUrl, String coachesUrl) {
        assertEquals(coachesUrl, AbstractScraper.sidearmCoachesUrl(rosterUrl));
    }

    @ParameterizedTest
    @CsvSource({
            "https://lsusports.net/sports/gm/roster/season/2027/?view=table",
            "https://arkansasrazorbacks.com/sport/w-gym/roster/?season=2026-27",
    })
    public void otherRosterUrlsHaveNoCoachesUrl(String rosterUrl) {
        assertNull(AbstractScraper.sidearmCoachesUrl(rosterUrl));
    }
}
