package com.gym.parser.staff;

import com.doubletuck.gym.common.model.College;
import com.doubletuck.gym.common.model.StaffRole;
import com.gym.parser.model.StaffListing;
import com.gym.parser.model.StaffMember;
import com.gym.parser.model.StaffSource;
import com.gym.parser.util.StaffTitleParser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Turns the staff listed on a roster page into draft rows for a staff
 * roster file, for a person to review before adding them by hand.
 *
 * <p>Only titles that {@link StaffTitleParser} maps to a role become rows,
 * with the source {@link StaffSource#SITE}.
 * Names are split into first and last name the way the college's staff
 * file already records that person, if it does. Otherwise a quoted
 * nickname and a leading military rank are dropped, the first word is the
 * first name and the rest is the last name, so "Kaitlin De Guzman" is
 * Kaitlin, De Guzman. Everything a reviewer should look at is returned as
 * a note.
 */
public final class StaffDrafter {

    /**
     * A draft for one college and season.
     *
     * @param rows         The coaches, most senior role first.
     * @param unrecognized Listings whose title mentions coaching but maps
     *                     to no role; they are not in {@code rows}.
     * @param support      Listings with support staff titles, left out.
     * @param notes        Things to check before using the rows.
     */
    public record Draft(List<StaffMember> rows, List<StaffListing> unrecognized,
                        List<StaffListing> support, List<String> notes) {
    }

    private static final Set<String> MILITARY_RANKS = Set.of(
            "lt", "col", "ltc", "capt", "cpt", "maj", "gen", "sgt", "cmdr", "cdr",
            "lieutenant", "colonel", "captain", "major", "general", "sergeant", "commander");

    private StaffDrafter() {
    }

    /**
     * Drafts the staff rows for a season.
     *
     * @param listings The people on the roster page, in page order.
     * @param onFile   Every row of the college's staff file, newest season first.
     */
    public static Draft draft(College college, int year, List<StaffListing> listings, List<StaffMember> onFile) {
        Map<String, StaffMember> known = new LinkedHashMap<>();
        for (StaffMember member : onFile) {
            known.putIfAbsent(key(member.firstName() + " " + member.lastName()), member);
        }

        List<String> notes = new ArrayList<>();
        List<StaffListing> unrecognized = new ArrayList<>();
        List<StaffListing> support = new ArrayList<>();
        Map<String, StaffMember> coaches = new LinkedHashMap<>();

        for (StaffListing listing : listings) {
            StaffTitleParser.Result result = StaffTitleParser.parse(listing.title());
            switch (result.kind()) {
                case UNRECOGNIZED -> unrecognized.add(listing);
                case SUPPORT -> support.add(listing);
                case COACH -> {
                    String key = key(cleanName(listing.name()));
                    StaffMember earlier = coaches.get(key);
                    StaffMember member = toMember(college, year, listing, result.role(), known.get(key), notes);
                    if (earlier == null) {
                        coaches.put(key, member);
                    } else {
                        StaffMember kept = member.role().ordinal() < earlier.role().ordinal() ? member : earlier;
                        coaches.put(key, kept);
                        notes.add(String.format("%s is listed twice; kept %s (\"%s\")",
                                listing.name(), kept.role(), kept.title()));
                    }
                }
            }
        }

        List<StaffMember> rows = coaches.values().stream()
                .sorted(Comparator.comparing(member -> member.role().ordinal()))
                .toList();

        notes.addAll(changesFromFile(year, rows, onFile));
        long alreadyOnFile = onFile.stream().filter(member -> member.year() == year).count();
        if (alreadyOnFile > 0) {
            notes.add(0, String.format("the staff file already has %d rows for %d", alreadyOnFile, year));
        }
        return new Draft(rows, unrecognized, support, notes);
    }

    private static StaffMember toMember(College college, int year, StaffListing listing, StaffRole role,
                                        StaffMember known, List<String> notes) {
        String first;
        String last;
        if (known != null) {
            first = known.firstName();
            last = known.lastName();
        } else {
            String name = cleanName(listing.name());
            String[] names = splitName(name);
            first = names[0];
            last = names[1];
            boolean cleaned = !name.equals(listing.name().trim().replaceAll("\\s+", " "));
            if (cleaned || name.split(" ").length != 2) {
                notes.add(String.format("%s is new to the staff file; check the name split: first \"%s\", last \"%s\"",
                        listing.name(), first, last));
            }
        }
        return new StaffMember(college, year, first, last == null ? "" : last, role, listing.title(), StaffSource.SITE);
    }

    /**
     * Compares the draft with the latest earlier season on file: who is
     * new, whose role changed, and who is no longer listed.
     */
    private static List<String> changesFromFile(int year, List<StaffMember> rows, List<StaffMember> onFile) {
        List<String> notes = new ArrayList<>();
        int previous = onFile.stream()
                .mapToInt(StaffMember::year)
                .filter(season -> season < year)
                .max()
                .orElse(-1);
        if (previous < 0) {
            return notes;
        }
        Map<String, StaffMember> before = new LinkedHashMap<>();
        for (StaffMember member : onFile) {
            if (member.year() == previous) {
                before.put(key(member.firstName() + " " + member.lastName()), member);
            }
        }
        for (StaffMember row : rows) {
            StaffMember earlier = before.remove(key(row.firstName() + " " + row.lastName()));
            if (earlier == null) {
                notes.add(String.format("%s %s was not on staff in %d", row.firstName(), row.lastName(), previous));
            } else if (earlier.role() != row.role()) {
                notes.add(String.format("%s %s was %s in %d, now %s", row.firstName(), row.lastName(),
                        earlier.role(), previous, row.role()));
            }
        }
        for (StaffMember gone : before.values()) {
            notes.add(String.format("%s %s (%s in %d) is not listed as a coach", gone.firstName(), gone.lastName(),
                    gone.role(), previous));
        }
        return notes;
    }

    /**
     * The name without a quoted nickname or a leading military rank, with
     * single spaces.
     */
    static String cleanName(String name) {
        List<String> words = new ArrayList<>(Arrays.asList(
                name.replaceAll("\"[^\"]*\"|\u201c[^\u201d]*\u201d", " ").trim().split("\\s+")));
        while (words.size() > 2 && MILITARY_RANKS.contains(words.get(0).replace(".", "").toLowerCase(Locale.ROOT))) {
            words.remove(0);
        }
        return String.join(" ", words);
    }

    /**
     * Splits a cleaned name: the first word is the first name and the rest
     * is the last name, which is null for a single word.
     */
    static String[] splitName(String name) {
        String[] words = name.split(" ", 2);
        return new String[]{words[0], words.length > 1 ? words[1] : null};
    }

    static String key(String name) {
        return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
