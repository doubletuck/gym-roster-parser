package com.gym.parser.scraper;

import com.doubletuck.gym.common.model.AcademicYear;
import com.doubletuck.gym.common.model.College;
import com.gym.parser.model.Athlete;
import com.gym.parser.util.LocationParser;
import com.gym.parser.util.NameParser;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ArkansasScraper extends AbstractScraper {

    private final static Logger logger = LoggerFactory.getLogger(ArkansasScraper.class);

    public ArkansasScraper(Integer year) {
        super(year);
    }

    public College getCollege() {
        return College.ARKANSAS;
    }

    String buildRosterUrl() {
        return String.format("%s%d-%02d",
                "https://arkansasrazorbacks.com/sport/w-gym/roster/?season=",
                this.year-1,
                this.year%100);
    }

    Logger getLogger() {
        return logger;
    }

    Elements selectAthleteTableRowsFromPage(Document document) {
        Element element = document.getElementById("roster");
        if (element == null) {
            return selectRosterPlayersRows(document);
        }
        return element.select("tbody tr");
    }

    Athlete parseAthleteRow(Element tableRowElement) {
        Athlete athlete = null;

        int nameIndex = 1;
        int academicYearIndex = 2;
        int locationIndex = 3;
        int clubIndex = 4;
        if (tableRowElement.selectFirst("th") == null) {
            nameIndex = 0;
            academicYearIndex = 1;
            locationIndex = 2;
            clubIndex = 3;
        }

        Elements cells = tableRowElement.select("th, td");
        if (cells.size() > 1) {
            athlete = new Athlete();
            athlete.setCollege(getCollege());
            athlete.setYear(this.year);

            String[] names = NameParser.parse(cells.get(nameIndex).text());
            athlete.setFirstName(names[0]);
            athlete.setLastName(names[1]);

            athlete.setAcademicYear(AcademicYear.find(cells.get(academicYearIndex).text()));

            LocationParser locationParser = new LocationParser(cells.get(locationIndex).text());
            locationParser.parse();
            athlete.setHomeTown(locationParser.getTown());
            athlete.setHomeState(locationParser.getState());
            athlete.setHomeCountry(locationParser.getCountry());

            athlete.setClub(cells.get(clubIndex).text());
        }
        return athlete;
    }
}
