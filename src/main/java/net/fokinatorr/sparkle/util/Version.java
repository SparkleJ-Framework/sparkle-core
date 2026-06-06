package net.fokinatorr.sparkle.util;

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
    V0_1_1_BETA(0, 1, 1, "beta"),
    V0_1_BETA(0, 1, 0, "beta");

    // NOTE: Prepend new versions to the top!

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
     * Variant string. Examples: empty for stable releases, "beta" for beta builds.
     */
    String variant;
    /**
     * Name of the version.
     */
    String name;

    Version(int major, int minor, int patch, String variant) {
        this(major, minor, patch, variant, makeVersionString(major, minor, patch, variant));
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

    /**
     * {@return a name string in <code>major.minor.patch-variant</code> format}
     * <p>Patch omitted if zero, variant omitted if empty
     */
    private static String makeVersionString(int major, int minor, int patch, String variant) {
        return major + "." + minor + (patch != 0 ? "." + patch : "") + (variant.isEmpty() ? "" : "-" + variant);
    }
}
