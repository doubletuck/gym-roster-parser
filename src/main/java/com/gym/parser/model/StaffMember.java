package com.gym.parser.model;

import com.doubletuck.gym.common.model.College;
import com.doubletuck.gym.common.model.StaffRole;

/**
 * One row of a staff roster file: a coach in a season. The format is in
 * {@code docs/data-staff-roster.md}.
 *
 * @param title  The title exactly as the college published it, or empty.
 * @param source Where the row came from, or null if not recorded.
 */
public record StaffMember(College college, int year, String firstName, String lastName, StaffRole role, String title,
                          StaffSource source) {
}
