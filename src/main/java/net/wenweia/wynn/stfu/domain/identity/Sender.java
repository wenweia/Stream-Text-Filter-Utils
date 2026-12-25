package net.wenweia.wynn.stfu.domain.identity;

/**
 * The player a line is from.
 *
 * @param name their real name, or null when only a nickname could be read
 * @param colour the colour of their name, as in a § code but without the §
 */
public record Sender(String name, String colour) {}
