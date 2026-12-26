package com.gym.parser.cli;

import com.doubletuck.gym.common.model.College;

/**
 * Describes the seasons a college's program competed, as recorded on
 * {@link College}.
 */
final class Seasons {

    private Seasons() {
    }

    /**
     * Describes the college's known seasons, e.g. "seasons 2023-2026",
     * "first season 2024" or "last season 2026".
     *
     * @return The description, or an empty string if neither the first
     *         nor the last season is known.
     */
    static String describe(College college) {
        Integer first = college.getFirstSeason();
        Integer last = college.getLastSeason();
        if (first != null && last != null) {
            return String.format("seasons %d-%d", first, last);
        }
        if (first != null) {
            return "first season " + first;
        }
        if (last != null) {
            return "last season " + last;
        }
        return "";
    }
}
