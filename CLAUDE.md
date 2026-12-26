# CLAUDE.md

Scrapes NCAA women's gymnastics athlete rosters from college athletics sites into CSV files. Java 21, Spring Boot, jsoup, Selenium (headless Chrome), picocli. Runs as a REST service or as a CLI (`bin/cli.sh`).

A season is named by its spring year everywhere: `2027` is the 2026-27 season.

## Build and test

- `mvn package` builds `target/gym-roster-parser.jar` and runs the tests. Tests make no network calls.
- `gym-common` (the `College`, `AcademicYear` and `StaffRole` enums) comes from GitHub Packages. `College` records each program's first and last seasons where known (`hasTeamIn(season)`); `--all` skips colleges with no team that season, and the data tests reject files outside a college's seasons. Maven authenticates with the token in `~/.m2/settings.xml` (server id `github`). Never ask for the token, print it, or read that file aloud. If the dependency fails to resolve, tell the user; see `docs/development-setup.md`.
- CLI: `bin/cli.sh list | scrape | compare | staff` (needs the jar). Options are in `docs/usage-cli.md`. A full `--all` scrape is slow (Selenium sites take several seconds each).
- Logs from every run go to `logs/application.log` (appended, git-ignored). The CLI prints only progress and reports; look in the log for each row a scraper parsed and for stack traces.

## Architecture (`src/main/java/com/gym/parser`)

- `scraper/AbstractScraper`: template method. `parseAthletes()` calls `getPageDocument()`, then `selectAthleteTableRowsFromPage()`, then `parseAthleteRow()` for each row. Subclasses supply `getCollege()`, `buildRosterUrl()`, `getLogger()` and the two selection and parsing methods.
  - Static pages use the default jsoup `getPageDocument()`.
  - Sites that render the roster only after the "table view" button is clicked override `getPageDocument()` to return `getPageDocumentWithButtonClick()` (Selenium; default button id `_viewType_table`). Override `selectOptionOnPage(WebDriver)` if a dropdown must be set first.
- `scraper/ScraperRegistry`: the only map from `College` to scraper constructor. The CLI, the REST controller and `ScraperRegistryTest` all use it.
- `util/`: `NameParser` (handles "Last, First" and "First Last"), `LocationParser` (town, state, country from a hometown string), `EventParser` (event specialties such as AA), `StaffTitleParser` (staff title to `StaffRole`; leaves unclear titles unmapped). Use them instead of parsing by hand in scrapers.
- Staff drafts: `AbstractScraper.parseStaff()` reads every table with Name and Title columns on the page `getPageDocument()` returns, falling back to `buildCoachesUrl()` (Sidearm `.../coaches/<season>` by default). `staff/StaffDrafter` turns the listings into draft rows and review notes; `exporter/CsvStaffRoster` reads staff files and prints rows in their format.
- `exporter/CsvRosterExporter` writes CSV (header enum `Headers`; `athleteRosterPath()` defines file naming; refuses to overwrite unless asked). `exporter/CsvRosterReader` reads files back.
- `compare/RosterComparer`: diffs rows on file against a fresh scrape (changed fields, site-only, file-only athletes).
- `cli/`: picocli commands (`GymRosterCommand` root; `ListCommand`, `ScrapeCommand`, `CompareCommand`; shared options in `AbstractRosterCommand`). `CliRunner` runs them only under the Spring `cli` profile (`application-cli.yml`: no web server, no console logging). `bin/cli.sh` sets that profile. Without it the app starts the REST service (`controller/RosterController`).

## Adding a college

1. The college must exist in the `College` enum in `gym-common`. If it does not, it needs a gym-common release first; ask the user. The same goes for a program that starts or closes: its first or last season is set on `College`.
2. Copy the closest existing scraper (one on the same site platform: most sites are Sidearm, with URLs like `.../sports/womens-gymnastics/roster/<year>`). Name it `<College>Scraper`.
3. Register it in `ScraperRegistry` and run `mvn package`; `ScraperRegistryTest` checks every registered scraper.
4. Try it: `bin/cli.sh scrape -c <college> -y <year>` prints CSV to stdout without writing files.

## Fixing a scraper when a site changes

- Check `logs/application.log` for the failure: a connection error, "expected identifying DOM tableRowElements were not found" (the table selector no longer matches), an index out of bounds (the column order changed), or a missing button id (Selenium).
- Fetch the live page to see the new layout before changing code.
- Column positions are chosen by year. The default indices describe the newest layout, and older layouts are `if (this.year <= N)` or `== N` branches. When a site changes for a new season, make the new layout the default and move the old indices into a branch for the earlier years. `buildRosterUrl()` uses the same pattern when URL formats change (e.g. `2026-27` vs `2027`, `/roster/season/2027?view=table`).
- Caveat: a site redesign usually re-renders every past season in the new layout too (seen in the 2026-27 redesigns), so a year branch may describe a page that no longer exists. Where the HTML itself tells the layouts apart, branch on that instead (e.g. `ArkansasScraper` checks for a `th` name cell; `ArizonaScraper` checks for a comma in the name). A scraper that fails loudly is better than one that silently returns wrong data.
- Shared helpers in `AbstractScraper` for the 2026-27 layouts: `selectSidearmRosterRows(document, captionText)` (Sidearm tables with or without a caption) and `selectRosterPlayersRows(document)` (the `div.roster-players__group` layout, where the name is a `th`; select cells with `"th, td"`).
- Don't add code comments about specific seasons or colleges (e.g. "since the 2026-27 redesign..."). Sites change too often for them to stay true.
- A scrape that "succeeds" can still be wrong: check the output for `-` names or columns that are empty but were filled the year before. Then re-scrape an earlier year with `compare -c <college> -y <earlier year>` to see what old seasons now produce.

## data/ conventions

- Layout: `data/<college>/<year>-<college>-athlete-roster.csv` (college = lowercase `College` enum name) and `data/<college>/<college>-staff-roster.csv`.
- Staff CSVs are written by hand; no code writes them. `bin/cli.sh staff` only prints drafts for the user to review and copy. Don't regenerate or reformat them. Their format, roles and inclusion rules are in `docs/data-staff-roster.md`.
- Athlete CSVs started as scrapes but contain the user's manual corrections, which cannot be told apart from scraped values. Never overwrite or rewrite an existing athlete CSV without asking (don't use `scrape --overwrite` on existing years). To check an existing year against the site, use `compare` (read-only) or `compare --save-scraped <dir outside data/>`.
- Files use `\n` line endings. Athlete files have the header `COLLEGE_CODE_NAME,YEAR,FIRST_NAME,LAST_NAME,ACADEMIC_YEAR,HOME_TOWN,HOME_STATE,HOME_COUNTRY,CLUB,EVENT`.
