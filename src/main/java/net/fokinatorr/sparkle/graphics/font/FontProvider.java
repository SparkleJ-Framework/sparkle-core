package net.fokinatorr.sparkle.graphics.font;

import net.fokinatorr.sparkle.util.Constants;

import java.nio.file.Path;

/**
 * Provides TrueType fonts for family, weight and posture.
 */
@FunctionalInterface
public interface FontProvider {

    /**
     * Attempts to find a path to a TrueType font matching the given characteristics.
     * <p>Implementations are free to return a fallback font if no match is found (e.g. family doesn't exist,
     * no such weight or posture).
     * @param family the font's preferred family
     * @param weight the font's preferred weight
     * @param posture the font's preferred posture
     * @return the respective TTF file path
     * @throws NullPointerException if any argument is {@code null} (optional)
     */
    Path getTTF(String family, FontWeight weight, FontPosture posture);

    /**
     * Returns a {@code FontProvider} that loads default fonts from this framework's <tt>/assets/fonts</tt>
     * directory.
     * @return a new default font provider
     */
    static FontProvider defaultProvider() {
        return new FilesystemFontProvider(
                Constants.ROOT.resolve("assets/fonts"),
                "Noto Sans"
        );
    }
}
