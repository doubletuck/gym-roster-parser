package com.gym.parser.util;

import com.doubletuck.gym.common.model.StaffRole;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Interprets a staff title published by a college as a {@link StaffRole}.
 *
 * <p>The parser only maps titles it is sure of. A title can name several
 * duties, separated by {@code /}, {@code ,}, {@code ;}, {@code |},
 * {@code &} or "and"; each part is read on its own and the most senior
 * coaching role found wins, so "Associate Head Coach / Recruiting
 * Coordinator" is {@link StaffRole#ASSOC_HEAD_COACH}. Words that only describe the sport
 * ("Women's", "Gymnastics") are ignored, as is a "Co-" prefix, so
 * "Co-Head Women's Gymnastics Coach" is {@link StaffRole#HEAD_COACH}. An
 * interim head coach is {@link StaffRole#ACTING_HEAD_COACH}. Anything else
 * that is not clearly one role, such as "Head Coach Emeritus", is left
 * unmapped for a person to decide. "Graduate Assistant" is
 * {@link StaffRole#GRADUATE_ASST_COACH} and "Coaching Assistant" is
 * {@link StaffRole#ASST_COACH}; "Assistant to the Head Coach" is support
 * staff.
 * So is a title that directs the program itself ("Director of Women's
 * Gymnastics"), which some colleges give their head coach.
 */
public final class StaffTitleParser {

    /** How a title was read. */
    public enum Kind {
        /** The title names a coaching role. */
        COACH,
        /** The title mentions coaching but matches no role with certainty. */
        UNRECOGNIZED,
        /** The title is a support staff title, which staff rosters leave out. */
        SUPPORT
    }

    /**
     * The reading of a title.
     *
     * @param role The coaching role, or null unless {@code kind} is
     *             {@link Kind#COACH}.
     */
    public record Result(Kind kind, StaffRole role) {
    }

    private static final Set<String> IGNORED_WORDS = Set.of("women's", "womens", "women", "gymnastics", "co");

    private static final Set<String> SUPPORT_WORDS = Set.of(
            "strength", "conditioning", "trainer", "training", "director", "operations", "manager",
            "coordinator", "communications", "video", "nutrition", "nutritionist", "dietitian",
            "psychologist", "psychology", "performance", "dance", "choreographer", "physician",
            "therapist", "administrator", "administrative", "administration", "compliance", "ad",
            "academic", "advisor", "tutor", "medicine", "creative", "media", "equipment");

    private StaffTitleParser() {
    }

    /**
     * Reads a title.
     *
     * @param title The title as published; may be null.
     * @return The reading, never null.
     */
    public static Result parse(String title) {
        if (title == null || title.isBlank()) {
            return new Result(Kind.UNRECOGNIZED, null);
        }
        StaffRole best = null;
        boolean mentionsCoaching = false;
        for (String part : title.split("(?i)[/,;|&]|\\band\\b")) {
            List<String> words = words(part);
            StaffRole role = roleOf(words);
            if (role != null && (best == null || role.ordinal() < best.ordinal())) {
                best = role;
            }
            boolean support = words.stream().anyMatch(SUPPORT_WORDS::contains) || assistsAPerson(words);
            if (!support && (words.contains("coach") || words.contains("volunteer") || words.contains("assistant"))) {
                mentionsCoaching = true;
            }
            if (directsTheProgram(part, words)) {
                mentionsCoaching = true;
            }
        }
        if (best != null) {
            return new Result(Kind.COACH, best);
        }
        return new Result(mentionsCoaching ? Kind.UNRECOGNIZED : Kind.SUPPORT, null);
    }

    /**
     * Whether a title part assists a person rather than coaches, such as
     * "Assistant to the Head Coach".
     */
    private static boolean assistsAPerson(List<String> words) {
        int at = words.indexOf("assistant");
        return at >= 0 && at + 1 < words.size() && words.get(at + 1).equals("to");
    }

    /**
     * Whether a title part directs the gymnastics program itself, such as
     * "Director of Women's Gymnastics", rather than a part of it, such as
     * "Director of Gymnastics Operations".
     */
    private static boolean directsTheProgram(String part, List<String> words) {
        int size = words.size();
        return part.toLowerCase(Locale.ROOT).contains("gymnastics")
                && size >= 2
                && words.get(size - 2).equals("director")
                && words.get(size - 1).equals("of");
    }

    static List<String> words(String part) {
        String text = part.toLowerCase(Locale.ROOT).replace('\u2019', '\'');
        return Arrays.stream(text.split("[^a-z']+"))
                .map(word -> word.replaceAll("^'+|'+$", ""))
                .filter(word -> !word.isEmpty() && !IGNORED_WORDS.contains(word))
                .toList();
    }

    private static StaffRole roleOf(List<String> words) {
        if (words.contains("to")
                || words.contains("special")
                || words.contains("emeritus")
                || words.stream().anyMatch(SUPPORT_WORDS::contains)) {
            return null;
        }
        boolean head = words.contains("head");
        boolean assistant = words.contains("assistant");
        if (!words.contains("coach")) {
            return assistantWithoutCoach(words, head, assistant);
        }
        if (words.contains("volunteer")) {
            return head ? null : assistant ? StaffRole.VOLUNTEER_ASST_COACH : StaffRole.VOLUNTEER_COACH;
        }
        if (words.contains("graduate") || words.contains("grad")) {
            return head ? null : assistant ? StaffRole.GRADUATE_ASST_COACH : StaffRole.GRADUATE_COACH;
        }
        if (words.contains("undergraduate") || words.contains("undergrad")) {
            return head ? null : assistant ? StaffRole.UNDERGRAD_ASST_COACH : StaffRole.UNDERGRAD_COACH;
        }
        if (words.contains("student")) {
            return head ? null : assistant ? StaffRole.STUDENT_ASST_COACH : StaffRole.STUDENT_COACH;
        }
        if (words.contains("interim")) {
            if (head && !assistant && !words.contains("associate")) {
                return StaffRole.ACTING_HEAD_COACH;
            }
            return assistant && !head ? StaffRole.INTERIM_ASST_COACH : null;
        }
        if (words.contains("acting")) {
            if (head && !assistant) {
                return StaffRole.ACTING_HEAD_COACH;
            }
            return assistant && !head ? StaffRole.ACTING_ASST_COACH : null;
        }
        if (words.contains("associate")) {
            return head && !assistant ? StaffRole.ASSOC_HEAD_COACH : null;
        }
        if (assistant && head) {
            return StaffRole.ASST_HEAD_COACH;
        }
        if (words.contains("first")) {
            return assistant ? StaffRole.FIRST_ASST_COACH : null;
        }
        if (head) {
            return StaffRole.HEAD_COACH;
        }
        if (assistant) {
            return StaffRole.ASST_COACH;
        }
        return null;
    }

    /**
     * Reads the assistant titles that leave out the word "coach":
     * "Graduate Assistant" and "Coaching Assistant".
     */
    private static StaffRole assistantWithoutCoach(List<String> words, boolean head, boolean assistant) {
        if (!assistant || head || words.contains("volunteer")) {
            return null;
        }
        if (words.contains("graduate") || words.contains("grad")) {
            return StaffRole.GRADUATE_ASST_COACH;
        }
        return words.contains("coaching") ? StaffRole.ASST_COACH : null;
    }
}
