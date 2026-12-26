package com.gym.parser.model;

/**
 * Where a staff roster row came from: the {@code SOURCE} column of a staff
 * file, described in {@code docs/data-staff-roster.md}. A row with no
 * source recorded has none.
 */
public enum StaffSource {
    /** The team's official roster or coaches page. */
    SITE,
    /** A source that is not official, such as a fan-run page. */
    UNOFFICIAL,
    /** Inferred, such as staff carried over from an earlier season. */
    ASSUMED
}
