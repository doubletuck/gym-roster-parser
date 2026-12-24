# Using the command line interface (CLI)

The command line interface (CLI) used to process roster parsing.

## Setup
Before using the CLI, make sure the gym-roster-parser jar is built.

```shell
mvn package
```

## Script
The CLI script is the [`bin/cli.sh`](../bin/cli.sh) file. The script has multiple commands and options (described in the sections below) to faciliate the roster parser processing.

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
Lists all the college names.
```shell
bin/cli.sh list
```

## Scrape command
The `scrape` command scrapes a college roster for a given year. Parsed and printed files are named `<year>-<college>-athlete-roster.csv`.


Arguments:
* `-y` : The season to scrape. The year of the gymnastics season is referenced by the spring year. For example, `-y 2027` refers to the 2026-27 season. 
* `-c` : The college to scrape. Colleges are referred to by their enum name, and the `list` command will provide a listing of them.
* `-o` : The output directory. By default, the file is stored into the `data/<college>` directory.


#### Example: Scrapes and prints the roster for Florida's 2027 season.
```shell
bin/cli.sh scrape -c florida -y 2027
```

#### Example: Scrapes and prints all college rosters for the 2027. The output is stored in the `data` directory.
```shell
bin/cli.sh scrape --all -y 2027 -o data 
```
With `-o`, files that already exist are skipped unless `--overwrite` is given, so the corrections made by hand to existing files are not lost by accident.


## Compare command
```shell
bin/cli.sh compare --all -y 2026 --save-scraped /tmp/scraped > compare-2026.txt
```
Scrapes each college and reports how the site differs from the file in `data/`: changed values (shown as `on file -> on site`), athletes only on the site, and athletes only on file. A college whose scrape fails or finds no athletes is reported as failed; that usually means its roster page changed and its scraper needs updating. `compare` never changes `data/`. With `--save-scraped`, the fresh scrapes are written to another directory in the same layout, for review.

Progress is printed to standard error and the report to standard output, so the report can be redirected to a file.

Exit codes: `0` no differences, `1` differences found, `2` a college failed or the arguments were invalid.
