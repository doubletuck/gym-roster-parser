package com.gym.parser.scraper;

import com.doubletuck.gym.common.model.AcademicYear;
import com.doubletuck.gym.common.model.College;
import com.gym.parser.model.Athlete;
import com.gym.parser.util.EventParser;
import com.gym.parser.util.LocationParser;
import com.gym.parser.util.NameParser;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LsuScraper extends AbstractScraper{

    private final static Logger logger = LoggerFactory.getLogger(LsuScraper.class);

    public LsuScraper(Integer year) {
        super(year);
    }

    public College getCollege() {
        return College.LSU;
    }

    String buildRosterUrl() {
        return String.format("%s%d%s",
                "https://lsusports.net/sports/gm/roster/season/",
                this.year,
                this.year >= 2027 ? "?view=table" : "");
    }

    Logger getLogger() {
        return logger;
    }

    Elements selectAthleteTableRowsFromPage(Document document) {
        Element element = document.getElementById("players-table");
        if (element == null) {
            return selectRosterPlayersRows(document);
        }
        return element.select("tbody tr");
    }

    Athlete parseAthleteRow(Element row) {
        Athlete athlete = null;
        int nameIndex = 1;
        int eventIndex = 2;
        int academicYearIndex = 5;
        int clubIndex = -1;
        int locationIndex = 6;
        String cellSelector = "th, td";
        if (this.year <= 2026) {
            nameIndex = 0;
            eventIndex = 1;
            academicYearIndex = 3;
            clubIndex = 5;
            cellSelector = "td";
        }

        Elements cells = row.select(cellSelector);
        if (cells.size() > 1) {
            athlete = new Athlete();
            athlete.setCollege(College.LSU);
            athlete.setYear(year);

            String[] names = NameParser.parse(cells.get(nameIndex).text());
            athlete.setFirstName(names[0]);
            athlete.setLastName(names[1]);

            athlete.setEvent(EventParser.parse(cells.get(eventIndex).text()));
            athlete.setAcademicYear(AcademicYear.find(cells.get(academicYearIndex).text()));
            if (clubIndex >= 0) {
                athlete.setClub(cells.get(clubIndex).text());
            }

            LocationParser locationParser = new LocationParser(cells.get(locationIndex).text());
            locationParser.parse();
            athlete.setHomeTown(locationParser.getTown());
            athlete.setHomeState(locationParser.getState());
            athlete.setHomeCountry(locationParser.getCountry());
        }
        return athlete;
    }
}
