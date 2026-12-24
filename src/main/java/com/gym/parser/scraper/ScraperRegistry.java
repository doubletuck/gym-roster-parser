package com.gym.parser.scraper;

import com.doubletuck.gym.common.model.College;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * The single place that maps a {@link College} to the scraper for its
 * athlete roster. To support a new college, add its scraper here.
 */
public final class ScraperRegistry {

    private static final Map<College, Function<Integer, AbstractScraper>> SCRAPERS = new EnumMap<>(College.class);

    static {
        SCRAPERS.put(College.AIRFORCE, AirForceScraper::new);
        SCRAPERS.put(College.ALABAMA, AlabamaScraper::new);
        SCRAPERS.put(College.ALASKA, AlaskaScraper::new);
        SCRAPERS.put(College.ARIZONA, ArizonaScraper::new);
        SCRAPERS.put(College.ARIZONASTATE, ArizonaStateScraper::new);
        SCRAPERS.put(College.ARKANSAS, ArkansasScraper::new);
        SCRAPERS.put(College.AUBURN, AuburnScraper::new);
        SCRAPERS.put(College.BALLSTATE, BallStateScraper::new);
        SCRAPERS.put(College.BOISESTATE, BoiseStateScraper::new);
        SCRAPERS.put(College.BOWLINGGREENSTATE, BowlingGreenStateScraper::new);
        SCRAPERS.put(College.BRIDGEPORT, BridgeportScraper::new);
        SCRAPERS.put(College.BRIGHAMYOUNG, BrighamYoungScraper::new);
        SCRAPERS.put(College.BROWN, BrownScraper::new);
        SCRAPERS.put(College.CENTRALMICHIGAN, CentralMichiganScraper::new);
        SCRAPERS.put(College.CLEMSON, ClemsonScraper::new);
        SCRAPERS.put(College.CORNELL, CornellScraper::new);
        SCRAPERS.put(College.DENVER, DenverScraper::new);
        SCRAPERS.put(College.EASTERNMICHIGAN, EasternMichiganScraper::new);
        SCRAPERS.put(College.FISK, FiskScraper::new);
        SCRAPERS.put(College.FLORIDA, FloridaScraper::new);
        SCRAPERS.put(College.GEORGEWASHINGTON, GeorgeWashingtonScraper::new);
        SCRAPERS.put(College.GEORGIA, GeorgiaScraper::new);
        SCRAPERS.put(College.ILLINOIS, IllinoisScraper::new);
        SCRAPERS.put(College.ILLINOISSTATE, IllinoisStateScraper::new);
        SCRAPERS.put(College.IOWA, IowaScraper::new);
        SCRAPERS.put(College.IOWASTATE, IowaStateScraper::new);
        SCRAPERS.put(College.KENTSTATE, KentStateScraper::new);
        SCRAPERS.put(College.KENTUCKY, KentuckyScraper::new);
        SCRAPERS.put(College.LIU, LiuScraper::new);
        SCRAPERS.put(College.LSU, LsuScraper::new);
        SCRAPERS.put(College.MICHIGAN, MichiganScraper::new);
        SCRAPERS.put(College.MICHIGANSTATE, MichiganStateScraper::new);
        SCRAPERS.put(College.MINNESOTA, MinnesotaScraper::new);
        SCRAPERS.put(College.MISSOURI, MissouriScraper::new);
        SCRAPERS.put(College.NEBRASKA, NebraskaScraper::new);
        SCRAPERS.put(College.NEWHAMPSHIRE, NewHampshireScraper::new);
        SCRAPERS.put(College.NCSTATE, NcStateScraper::new);
        SCRAPERS.put(College.NORTHERNILLINOIS, NorthernIllinoisScraper::new);
        SCRAPERS.put(College.OHIOSTATE, OhioStateScraper::new);
        SCRAPERS.put(College.OKLAHOMA, OklahomaScraper::new);
        SCRAPERS.put(College.OREGONSTATE, OregonStateScraper::new);
        SCRAPERS.put(College.PENNSTATE, PennStateScraper::new);
        SCRAPERS.put(College.PITTSBURGH, PittsburghScraper::new);
        SCRAPERS.put(College.RUTGERS, RutgersScraper::new);
        SCRAPERS.put(College.SACRAMENTOSTATE, SacramentoStateScraper::new);
        SCRAPERS.put(College.SANJOSESTATE, SanJoseStateScraper::new);
        SCRAPERS.put(College.SOUTHERNCONN, SouthernConnScraper::new);
        SCRAPERS.put(College.SOUTHEASTMISSOURI, SoutheastMissouriScraper::new);
        SCRAPERS.put(College.SOUTHERNUTAH, SouthernUtahScraper::new);
        SCRAPERS.put(College.STANFORD, StanfordScraper::new);
        SCRAPERS.put(College.TEXASWOMANS, TexasWomansScraper::new);
        SCRAPERS.put(College.TEMPLE, TempleScraper::new);
        SCRAPERS.put(College.TOWSON, TowsonScraper::new);
        SCRAPERS.put(College.UCBERKELEY, UcBerkeleyScraper::new);
        SCRAPERS.put(College.UCDAVIS, UcDavisScraper::new);
        SCRAPERS.put(College.UCLA, UcLosAngelesScraper::new);
        SCRAPERS.put(College.UMDCOLLEGEPARK, UmdCollegeParkScraper::new);
        SCRAPERS.put(College.UNCCHAPELHILL, UncChapelHillScraper::new);
        SCRAPERS.put(College.UPENN, UpennScraper::new);
        SCRAPERS.put(College.UTAH, UtahScraper::new);
        SCRAPERS.put(College.UTAHSTATE, UtahStateScraper::new);
        SCRAPERS.put(College.WASHINGTON, WashingtonScraper::new);
        SCRAPERS.put(College.WESTCHESTER, WestChesterScraper::new);
        SCRAPERS.put(College.WESTERNMICHIGAN, WesternMichiganScraper::new);
        SCRAPERS.put(College.WESTVIRGINIA, WestVirginiaScraper::new);
        SCRAPERS.put(College.WILLIAMMARY, WilliamMaryScraper::new);
        SCRAPERS.put(College.YALE, YaleScraper::new);
    }

    private ScraperRegistry() {
    }

    /**
     * @return The colleges that have a scraper, in {@link College} enum order.
     */
    public static Set<College> supportedColleges() {
        return Collections.unmodifiableSet(SCRAPERS.keySet());
    }

    public static boolean isSupported(College college) {
        return college != null && SCRAPERS.containsKey(college);
    }

    /**
     * Creates the scraper for a college's athlete roster in the given season.
     *
     * @param college The college to scrape.
     * @param year    The season, named by its spring year (2027 = the 2026-27 season).
     * @throws IllegalArgumentException if the college has no scraper.
     */
    public static AbstractScraper create(College college, int year) {
        if (!isSupported(college)) {
            throw new IllegalArgumentException(String.format("The given college '%s' is not supported.", college));
        }
        return SCRAPERS.get(college).apply(year);
    }
}
