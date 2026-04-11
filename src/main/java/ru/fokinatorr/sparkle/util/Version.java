package ru.fokinatorr.sparkle.util;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import static lombok.AccessLevel.PRIVATE;

/**
 * Framework version info.
 * <p>Used mostly for logging/debugging purposes.
 */
@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = PRIVATE)
public enum Version {
    V0_1_BETA(0, 1, 0, "0.1-beta");

    // Prepend new versions to the top

    /**
     * Major version (0 for betas).
     * <p>Incremented for breaking changes.
     */
    int major;
    /**
     * Minor release number.
     * <p>Incremented for new features, backward-compatible.
     */
    int minor;
    /**
     * Patch version.
     * <p>Incremented for purely bugfix updates.
     */
    int patch;
    /**
     * Name of the version.
     */
    String name;

    Version(int major, int minor, int patch) {
        this(major, minor, patch, major + "." + minor + "." + patch);
    }

    @Override
    public String toString() {
        return name;
    }

    /**
     * Returns the current version of the framework.
     * @return the current version
     */
    public static Version current() {
        return values()[0];
    }
}
