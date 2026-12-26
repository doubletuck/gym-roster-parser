# Using the command line interface (CLI)

The command line interface (CLI) used to process roster parsing.

## Setup
Before using the CLI, make sure the gym-roster-parser jar is built.

```shell
mvn package
```

## Script
The CLI script is the [`bin/cli.sh`](../bin/cli.sh) file. The script has multiple commands and options (described in the sections below) to facilitate the roster parser processing.

## Help command
To list all the commands that can be used with the CLI:
```shell
bin/cli.sh --help
```

To list the options for a specific command:
```shell
bin/cli.sh compare --help
```
## List command
List the colleges that have a scraper.

```shell
bin/cli.sh list
```

Each line is a college's name. Where gym-common records when a program started or ended, the line also shows it:

```
CLEMSON              first season 2024
FISK                 seasons 2023-2026
```

## Seasons without a team
gym-common's `College` enum records the first and last seasons of programs that started or closed. `--all` leaves out every college that had no team in the requested season: each one is reported on standard error as skipped, and the run's summary lists them. Skipped colleges are not failures. Naming such a college with `-c` is an invalid argument (exit code `2`), for example `No team in 2027 for: FISK (seasons 2023-2026).`

## Scrape command
Scrape athlete rosters.

The `scrape` command scrapes college rosters for a given year. By default, the rosters are printed as CSV to standard output. With `-o`, one file per college is written to `<dir>/<college>/<year>-<college>-athlete-roster.csv`.

| Option | Required | Description |
|---|---|---|
| `-y`, `--year YEAR` | Required | The season to scrape, referenced by its spring year. For example, `-y 2027` is the 2026-27 season. |
| `-c`, `--college COLLEGE` | Required, unless `--all` is given | The college to scrape, by its enum name in any case (e.g. `florida`). Repeat the option or separate names with commas to scrape several: `-c florida,lsu`. The `list` command shows the names. |
| `--all` | Required, unless `-c` is given | Scrape every supported college that had a team in the season (see [Seasons without a team](#seasons-without-a-team)). |
| `-o`, `--output-dir DIR` | Optional | Write one CSV file per college under `DIR`, e.g. `-o data`. Without it, the rosters are printed to standard output and no file is written. |
| `--overwrite` | Optional | With `-o`, replace roster files that already exist. Without it, existing files are skipped and reported as failed. |
| `-h`, `--help` | Optional | Show the command's options and exit. |

Give exactly one of `-c` or `--all`.

Exit codes: `0` every college was scraped, `1` at least one college failed or was skipped, `2` the arguments were invalid.

#### Example: Scrapes and prints the roster for Florida's 2027 season.
```shell
bin/cli.sh scrape -c florida -y 2027
```

#### Example: Scrapes all college rosters for the 2027 season and writes them to the `data` directory.
```shell
bin/cli.sh scrape --all -y 2027 -o data 
```
With `-o`, files that already exist are skipped unless `--overwrite` is given, so the corrections made by hand to existing files are not lost by accident.


## Compare command
Scrape athlete rosters and report how they differ from the roster files on record.

| Option | Required | Description |
|---|---|---|
| `-y`, `--year YEAR` | Required | The season to compare, referenced by its spring year. For example, `-y 2026` is the 2025-26 season. |
| `-c`, `--college COLLEGE` | Required, unless `--all` is given | The college to compare, by its enum name in any case. Repeat the option or separate names with commas: `-c florida,lsu`. |
| `--all` | Required, unless `-c` is given | Compare every supported college that had a team in the season (see [Seasons without a team](#seasons-without-a-team)). |
| `--data-dir DIR` | Optional | The directory holding the roster files on record. Default: this repository's `data/` directory. |
| `--save-scraped DIR` | Optional | Also write each fresh scrape under `DIR`, in the same layout as the data directory, for review. Files there are replaced. Must not be the data directory. |
| `-h`, `--help` | Optional | Show the command's options and exit. |

Give exactly one of `-c` or `--all`.

#### Example: Compares every college's 2026 roster with `data/`, keeps the fresh scrapes in `/tmp/scraped`, and saves the report to a file.
```shell
bin/cli.sh compare --all -y 2026 --save-scraped /tmp/scraped > compare-2026.txt
```
Scrapes each college and reports how the site differs from the file in `data/`: changed values (shown as `on file -> on site`), athletes only on the site, and athletes only on file. A college whose scrape fails or finds no athletes is reported as failed; that usually means its roster page changed and its scraper needs updating. `compare` never changes `data/`. With `--save-scraped`, the fresh scrapes are written to another directory in the same layout, for review.

Progress is printed to standard error and the report to standard output, so the report can be redirected to a file.

Exit codes: `0` no differences, `1` differences found, `2` a college failed or the arguments were invalid.
