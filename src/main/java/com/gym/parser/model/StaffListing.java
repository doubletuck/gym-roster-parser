package com.gym.parser.model;

/**
 * One person in a staff table on a roster page, as the site wrote them.
 *
 * @param name  The person's full name.
 * @param title The person's title, with surrounding spaces trimmed. Empty
 *              if the site gave none.
 */
public record StaffListing(String name, String title) {
}
