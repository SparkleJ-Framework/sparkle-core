package net.fokinatorr.sparkle.util;

import lombok.experimental.UtilityClass;

import java.security.SecureRandom;
import java.util.random.RandomGenerator;

/**
 * UID generator, from Blockly. Taken from Scratch's source code and changed it to use a secure RNG.
 * <p>
 * GUID stands for "Globally Unique Identifier", and produces short, safe strings
 * ideal for block IDs, sprite names, etc.
 */
@UtilityClass
public class GUID {

    /**
     * Legal characters for the unique ID.
     * Should be all on a US keyboard.  No XML special characters or control codes.
     */
    private static final char[] SOUP
            = "!#%()*+,-./:;=?@[]^_`{|}~ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789".toCharArray();

    /**
     * The length of a UID.
     */
    private static final int LENGTH = 20;

    /**
     * The length of the legal characters array. Cached because UIDs are created constantly.
     */
    private static final int SOUP_LENGTH = SOUP.length;

    /**
     * A cryptographically strong RNG, like in UUID.
     */
    private static final RandomGenerator RNG = new SecureRandom();

    /**
     * Generates a new UID. This should be globally unique.
     * <p>87 characters ^ 20 length > 128 bits (better than a UUID).
     *
     * @return A globally unique ID string.
     */
    public String generate() {
        StringBuilder id = new StringBuilder();
        for (int i = 0; i < LENGTH; i++) {
            id.append(SOUP[RNG.nextInt(SOUP_LENGTH)]);
        }
        return id.toString();
    }
}
