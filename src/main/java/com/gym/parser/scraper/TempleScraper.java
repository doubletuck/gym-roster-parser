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

public class TempleScraper extends AbstractScraper {

    private final static Logger logger = LoggerFactory.getLogger(TempleScraper.class);

    public TempleScraper(Integer year) {
        super(year);
    }

    public College getCollege() {
        return College.TEMPLE;
    }

    String buildRosterUrl() {
        // The site names the 2025-26 season 2025-26, and earlier and later seasons by the spring year.
        return (this.year == 2026) ?
                String.format("%s/%d-%02d",
                    "https://owlsports.com/sports/womens-gymnastics/roster",
                    this.year-1,
                    this.year%100) :
                String.format("%s/%d",
                    "https://owlsports.com/sports/womens-gymnastics/roster",
                    this.year);
    }

    Logger getLogger() {
        return logger;
    }

    Document getPageDocument() {
        return getPageDocumentWithButtonClick();
    }

    Elements selectAthleteTableRowsFromPage(Document document) {
        Elements tables = document.select("table");
        if (tables.isEmpty()) {
            return null;
        }

        return tables.get(0).select("tbody tr");
    }

    Athlete parseAthleteRow(Element tableRowElement) {
        Athlete athlete = null;

        int nameIndex = 0;
        int academicYearIndex = 1;
        int hometownIndex = 3;
        int clubIndex = 4;
        int eventIndex = -1;

        if (this.year <= 2022 && this.year > 2016) {
            eventIndex = 2;
            hometownIndex = 4;
            clubIndex = 6;
        } else if (this.year <= 2016 && this.year > 2008) {
            eventIndex = 2;
            hometownIndex = 4;
            clubIndex = -1;
        } else if (this.year <= 2008) {
            nameIndex = 1;
            academicYearIndex = 2;
            eventIndex = 3;
            hometownIndex = 4;
            clubIndex = -1;
        }

        Elements cells = tableRowElement.select("th, td");
        if (cells.size() > 1) {
            athlete = new Athlete();
            athlete.setCollege(getCollege());
            athlete.setYear(this.year);

            String[] names = NameParser.parse(cells.get(nameIndex).text());
            athlete.setFirstName(names[0]);
            athlete.setLastName(names[1]);

            if (eventIndex !=-1) {
                athlete.setEvent(EventParser.parse(cells.get(eventIndex).text()));
            }
            athlete.setAcademicYear(AcademicYear.find(cells.get(academicYearIndex).text()));
            if (clubIndex !=-1) {
                athlete.setClub(cells.get(clubIndex).text());
            }

            String[] hometownCells = cells.get(hometownIndex).text().split("/");
            LocationParser locationParser = new LocationParser(hometownCells.length > 0 ? hometownCells[0] : null);
            locationParser.parse();
            athlete.setHomeTown(locationParser.getTown());
            athlete.setHomeState(locationParser.getState());
            athlete.setHomeCountry(locationParser.getCountry());
        }
        return athlete;
    }
}
