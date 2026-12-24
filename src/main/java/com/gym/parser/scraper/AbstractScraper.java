package com.gym.parser.scraper;

import com.doubletuck.gym.common.model.College;
import com.gym.parser.model.Athlete;
import io.github.bonigarcia.wdm.WebDriverManager;
import lombok.Getter;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Getter
public abstract class AbstractScraper {

    final Integer year;
    final String rosterUrl;

    protected AbstractScraper(Integer year) {
        this.year = year;
        this.rosterUrl = buildRosterUrl();
    }

    public List<Athlete> parseAthletes() {
        ArrayList<Athlete> athleteList = new ArrayList<>();

        getLogger().info("{} - Commence scraping for the athlete roster for season {} using the web page url {}.", getCollege(), getYear(), getRosterUrl());

        Document document = getPageDocument();

        Elements tableRowElements = selectAthleteTableRowsFromPage(document);
        if (tableRowElements == null) {
            getLogger().error("{} - The expected identifying DOM tableRowElements were not found when parsing for the athlete roster on the web page.", getCollege());
            throw new RuntimeException("The web page could not be parsed as expected.");
        }

        for (Element row : tableRowElements) {
            getLogger().info("{} - Start parsing row: {}", getCollege(), row.text());
            Athlete athlete = parseAthleteRow(row);
            if (athlete != null) {
                athleteList.add(athlete);
                getLogger().info("{} - Added athlete to list: {}", getCollege(), athlete);
            }
        }

        getLogger().info("{} - Finished scraping the athlete roster for season {}. Found {} athletes.", getCollege(), getYear(), athleteList.size());
        return athleteList;
    }

    Document getPageDocument() {
        Connection connection = Jsoup.connect(getRosterUrl());
        Document document;
        try {
            document = connection.get();
        } catch (IOException e) {
            getLogger().error("{} - Could not connect to web page url {}.", getCollege(), getRosterUrl());
            getLogger().error("{} - ", getCollege(), e);
            throw new RuntimeException(e);
        }
        return document;
    }

    /**
     * Override this in the scraper class if there is a selection element
     * where an option needs to be selected prior to clicking a button
     * that shows the grid view. This is used in conjunction with the
     * #getPageDocumentWithButtonClick method.
     *
     * @param driver The WebDriver instance that is used to connect to
     *               the roster web page. It is instantiated in the
     *               #getPageDocumentWithButtonClick method.
     */
    void selectOptionOnPage(WebDriver driver) {
    }

    Document getPageDocumentWithButtonClick() {
        return getPageDocumentWithButtonClick("_viewType_table");
    }

    Document getPageDocumentWithButtonClick(String buttonId) {
        getLogger().info("{} - Using selenium chrome driver to access roster data because a button needs to be clicked to dynamically display the roster in a table format.", getCollege());
        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless");
        WebDriver driver = new ChromeDriver(options);
        String pageSource;

        try {
            driver.get(buildRosterUrl());
            getLogger().info("{} - Pause 2000ms to make sure web page is fully loaded.", getCollege());
            Thread.sleep(2000);

            selectOptionOnPage(driver);

            getLogger().info("{} - Clicking button id = `{}` to view table of athletes on the roster.", getCollege(), buttonId);
            WebElement tableViewButton = driver.findElement(By.id(buttonId));
            try {
                tableViewButton.click();
            } catch (ElementClickInterceptedException e) {
                getLogger().warn("{} - An error occurred when clicking on button = `{}`. Switching to button click via JavascriptExecutor. Error = {}", getCollege(), buttonId, e.getMessage());
                JavascriptExecutor executor = (JavascriptExecutor) driver;
                executor.executeScript("arguments[0].click();", tableViewButton);
            }
            getLogger().info("{} - Pause 1000ms to make sure dynamic roster table loads prior to parsing it.", getCollege());
            Thread.sleep(1000);

            pageSource = driver.getPageSource();
            if (pageSource == null) {
                getLogger().error("{} - No page source was found when connecting to web page url {}.", getCollege(), getRosterUrl());
                return null;
            }
        } catch (Exception e) {
            getLogger().error("{} - An error occurred when connecting to web page url {}. Check that the url is correct.", getCollege(), getRosterUrl());
            getLogger().error("{} - ", getCollege(), e);
            throw new RuntimeException(e);
        } finally {
            driver.quit();
        }

        return Jsoup.parse(pageSource);
    }

    /**
     * Finds the athlete roster table on a Sidearm roster page and returns
     * its body rows. Older pages give the table a caption such as
     * "2025 Gymnastics Roster"; the layout introduced for the 2026-27
     * season has no caption, so the table is then found by its column
     * headers: one naming the athlete and one giving the class year.
     * Staff tables (Name, Title) do not match.
     *
     * @param document    The roster web page.
     * @param captionText Lowercase text the roster caption contains, such
     *                    as "gymnastics roster".
     * @return The table body rows, or null if no roster table is found.
     */
    static Elements selectSidearmRosterRows(Document document, String captionText) {
        Elements tables = document.select("table");
        for (Element table : tables) {
            Element caption = table.selectFirst("caption");
            if (caption != null && caption.text().toLowerCase().contains(captionText)) {
                return table.select("tbody tr");
            }
        }
        for (Element table : tables) {
            List<String> headers = table.select("thead th").eachText().stream()
                    .map(String::toLowerCase)
                    .toList();
            boolean hasName = headers.stream().anyMatch(h -> h.contains("name"));
            boolean hasClass = headers.stream().anyMatch(h -> h.contains("year") || h.equals("yr.")
                    || h.equals("class") || h.equals("cl."));
            if (hasName && hasClass) {
                return table.select("tbody tr");
            }
        }
        return null;
    }

    /**
     * Returns the athlete rows on the roster pages. The athletes are the
     * first table inside a {@code div.roster-players__group}. In each row
     * the athlete's name is a {@code th} cell, so select cells with 
     * {@code "th, td"}. Most of these pages need {@code ?view=table} in the
     *  URL to render a table.
     *
     * @return The table body rows, or null if the table is not found.
     */
    static Elements selectRosterPlayersRows(Document document) {
        Element table = document.selectFirst("div.roster-players__group table");
        return table == null ? null : table.select("tbody tr");
    }

    public abstract College getCollege();
    abstract String buildRosterUrl();
    abstract Logger getLogger();

    /**
     * Given a Document that is returned from connecting the roster URL
     * and contains the web corresponding web page, return the table
     * Elements (i.e., "<td>") that will contain the athletes.
     *
     * @param   document The web page containing the team roster where
     *          the athletes are listed.
     * @return  The elements that contain the list of athletes that can
     *          be parsed into individual Athlete objects. Return null
     *          if the expected HTML elements containing the athletes is
     *          not found.
     * @see     #parseAthleteRow(Element)
     */
    abstract Elements selectAthleteTableRowsFromPage(Document document);

    /**
     * Give the Elements selected from #selectAthleteTableRowsFromPage
     *
     * @param   tableRowElement An html element that contains the
     *          information about a single element, typically a table
     *          row.
     * @return  An instance of Athlete containing the information
     *          parsed from the tableRowElement.
     */
    abstract Athlete parseAthleteRow(Element tableRowElement);
}
