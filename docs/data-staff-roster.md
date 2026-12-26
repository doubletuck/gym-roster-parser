# Staff roster file format

A staff roster file lists the coaching staff of one college's women's gymnastics team, one row per person per season. Each college has a single staff file that covers every season on record.

The files are maintained by hand. Nothing in the code writes them; any tool that drafts staff rows prints them for review, and reviewed rows are added to the file.

## Location and naming

```
data/<college>/<college>-staff-roster.csv
```

`<college>` is the `College` enum name from gym-common, in lowercase. For example, `data/florida/florida-staff-roster.csv`.

## File encoding

- UTF-8 without a byte order mark. Names keep their accents (`Cécile`).
- Lines end with `\n` (LF), including the last line.
- No blank lines.
- Comma-separated. A value that contains a comma or a double quote is enclosed in double quotes, and a double quote inside it is doubled (`""`), as in [RFC 4180](https://www.rfc-editor.org/rfc/rfc4180). Other values are not quoted.
- The first line is the header:

```
COLLEGE_CODE_NAME,YEAR,FIRST_NAME,LAST_NAME,ROLE,TITLE,SOURCE
```

## Columns

| Column | Required | Description | Values | Example |
|---|---|---|---|---|
| `COLLEGE_CODE_NAME` | Yes | The college. | A `College` enum name from gym-common, in uppercase. The same value on every row of a file, matching the folder name. | `FLORIDA` |
| `YEAR` | Yes | The season, named by its spring year. | A four-digit year. `2027` is the 2026-27 season. | `2027` |
| `FIRST_NAME` | Yes | The person's first name, as the college writes it. | Text. | `Jenny` |
| `LAST_NAME` | Yes | The person's last name, including every part of a compound surname and any suffix. | Text. | `McCool Griffeth`, `Robinson Jr.` |
| `ROLE` | Yes | The person's coaching role that season: the closest match to their title. | A `StaffRole` enum name from gym-common (see [Roles](#roles)). | `ASSOC_HEAD_COACH` |
| `TITLE` | No | The person's title exactly as the college published it for that season. | Text, with only surrounding spaces trimmed and HTML entities decoded (`&amp;` becomes `&`). Empty when the title was not recorded. | `Associate Head Coach / General Manager` |
| `SOURCE` | No | Where the row came from (see [Sources](#sources)). | `SITE`, `UNOFFICIAL` or `ASSUMED`. Empty when the source was not recorded, as on rows written before this column was added. | `SITE` |

`TITLE` is the source and `ROLE` is its interpretation. A title that names other duties as well as a coaching role (`Associate Head Coach / Recruiting Coordinator`) is kept whole in `TITLE`; `ROLE` holds only the coaching role.

## Sources

| `SOURCE` | Meaning | Example |
|---|---|---|
| `SITE` | The team's official roster or coaches page, as `bin/cli.sh staff` drafts it. | The current season's coaches page. |
| `UNOFFICIAL` | A source that is not official but is trusted, such as a fan-run page. | A fan site's staff list. |
| `ASSUMED` | Inferred rather than read from a source for that season. | Last season's staff carried over because the site has not posted the new season yet. |

When a row combines sources, record the weakest one: a site title confirmed only by a fan page is `UNOFFICIAL`, and a carried-over coach whose new title a fan page shows is still `ASSUMED`.

## Roles

`ROLE` takes one of these `StaffRole` values. The long name is the enum's `getLongName()`.

| `ROLE` | Long name |
|---|---|
| `HEAD_COACH` | Head Coach |
| `ACTING_HEAD_COACH` | Acting Head Coach |
| `ASSOC_HEAD_COACH` | Associate Head Coach |
| `ASST_HEAD_COACH` | Assistant Head Coach |
| `FIRST_ASST_COACH` | First Assistant Coach |
| `ASST_COACH` | Assistant Coach |
| `ACTING_ASST_COACH` | Acting Assistant Coach |
| `INTERIM_ASST_COACH` | Interim Assistant Coach |
| `GRADUATE_ASST_COACH` | Graduate Student Assistant Coach |
| `GRADUATE_COACH` | Graduate Student Coach |
| `STUDENT_ASST_COACH` | Student Assistant Coach |
| `STUDENT_COACH` | Student Coach |
| `UNDERGRAD_ASST_COACH` | Undergraduate Student Assistant Coach |
| `UNDERGRAD_COACH` | Undergraduate Student Coach |
| `VOLUNTEER_ASST_COACH` | Volunteer Assistant Coach |
| `VOLUNTEER_COACH` | Volunteer Coach |

A new role needs a gym-common release that adds it to `StaffRole` before it can be used here.

## Who is included

- Coaching staff only. Support staff (directors of operations, athletic trainers, strength coaches, managers, communications staff) are left out, even when the roster page lists them.
- Co-head coaches are each a `HEAD_COACH` row in the same season.
- A person appears at most once per season. Someone who holds two coaching roles in a season gets one row, with the more senior role.

## Row order

- Seasons are listed newest first.
- Within a season, rows usually go from the most senior role to the least, in the order of the [Roles](#roles) table.

## Completeness and sources

- A season covers the staff for that season, not the staff at the time the row was written.
- Older seasons may be incomplete. Some list only the coaches whose career histories mention the college, so a season can have no `HEAD_COACH` row. Seasons with no staff on record have no rows; there is no placeholder.
- College sites are a source, not the authority. Some sites show their current staff on every past season's roster page, and redesigned sites may show current titles on old seasons. Check rows taken from a site for a past season against another source, such as that season's media guide or archived pages, before adding them.

## Example

```
COLLEGE_CODE_NAME,YEAR,FIRST_NAME,LAST_NAME,ROLE,TITLE,SOURCE
FLORIDA,2027,Jenny,Rowland,HEAD_COACH,Head Coach,SITE
FLORIDA,2027,Adrian,Burde,ASSOC_HEAD_COACH,Associate Head Coach,SITE
FLORIDA,2027,Owen,Field,ASSOC_HEAD_COACH,Associate Head Coach / General Manager,SITE
FLORIDA,2027,Jeremy,Miranda,ASST_COACH,Assistant Coach,SITE
FLORIDA,2027,eMjae,Frazier,STUDENT_ASST_COACH,Student Assistant Coach,SITE
FLORIDA,2026,Jenny,Rowland,HEAD_COACH,,
```
