package net.fokinatorr.sparkle.graphics.font;

import lombok.Builder;
import lombok.NonNull;
import lombok.Value;
import lombok.experimental.Tolerate;

import java.util.Objects;

/**
 * Represents a font and its properties.
 * <p>This class has a builder, see {@link FontBuilder} and {@code Font.builder()}.
 * <p>Only standard fonts are supported by default; use {@link FontProvider} to associate custom
 * font families to font files on disk or other locations.
 * <p><i>Note for Scratchers: Default fonts are the ones used in Scratch! The fonts for Chinese, Japanese and Korean
 * are not present yet, since there are actually multiple font variations for these.</i>
 *
 * @see FontWeight
 * @see FontPosture
 * @see FontProvider
 */
@Builder(toBuilder = true)
@Value
public class Font {
    @NonNull
    String family;
    @Builder.Default
    double size = 20.0;
    @NonNull
    @Builder.Default
    FontWeight weight = FontWeight.NORMAL;
    @Builder.Default
    FontPosture posture = FontPosture.NORMAL;
    boolean underline;
    boolean strikethrough;


    /**
     * Creates a new font.
     * @param family the font's family
     * @param size the font's size, in points (1 pt = ~3/4 px)
     * @param weight the font's {@linkplain FontWeight weight}
     * @param posture the font's {@linkplain FontPosture posture}
     * @param underline whether to apply underlining to text
     * @param strikethrough whether to apply strikethrough to text
     * @throws NullPointerException     if any argument is {@code null}
     * @throws IllegalArgumentException if size is non-positive, infinite or NaN
     */
    public Font(@NonNull String family, double size,
                @NonNull FontWeight weight, @NonNull FontPosture posture,
                boolean underline, boolean strikethrough) {
        this.family = Objects.requireNonNull(family, "family");
        checkSize(size);
        this.size = size;
        this.weight = Objects.requireNonNull(weight, "weight");
        this.posture =  Objects.requireNonNull(posture, "posture");
        this.underline = underline;
        this.strikethrough = strikethrough;
    }

    // Standard Scratch fonts;
    // copying Scratch's font names to method names for Scratchers' convenience, but listing the actual font family in Javadoc

    /**
     * Creates a font builder with "Noto Sans" family and the given size.
     *
     * @param size the font size
     * @return a new builder
     */
    public static FontBuilder sansSerif(double size) {
        return new FontBuilder()
                .family("Noto Sans")
                .size(size);
    }

    /**
     * Creates a font builder with the default family and the given size.
     *
     * @param size the font size
     * @return a new builder
     */
    public static FontBuilder serif(double size) {
        return new FontBuilder()
                .family("")
                .size(size);
    }

    /**
     * Creates a font builder with "Handlee" family and the given size.
     *
     * @param size the font size
     * @return a new builder
     */
    public static FontBuilder handwriting(double size) {
        return new FontBuilder()
                .family("Handlee")
                .size(size);
    }

    /**
     * Creates a font builder with "Knewave" family and the given size.
     *
     * @param size the font size
     * @return a new builder
     */
    public static FontBuilder marker(double size) {
        return new FontBuilder()
                .family("Knewave")
                .size(size);
    }

    /**
     * Creates a font builder with "Griffy" family and the given size.
     *
     * @param size the font size
     * @return a new builder
     */
    public static FontBuilder curly(double size) {
        return new FontBuilder()
                .family("Griffy")
                .size(size);
    }

    /**
     * Creates a font builder with "Grand9K Pixel" family and the given size.
     *
     * @param size the font size
     * @return a new builder
     */
    public static FontBuilder pixel(double size) {
        return new FontBuilder()
                .family("Grand9K Pixel")
                .size(size);
    }

    /**
     * A builder for conveniently creating {@link Font}s.
     */
    public static class FontBuilder {

        /**
         * Makes the font builder underlined.
         * <p>This is a shortcut for {@code .underline(true)}.
         *
         * @return this builder
         */
        @Tolerate
        public FontBuilder underline() {
            this.underline = true;
            return this;
        }

        /**
         * Makes the font builder struck through.
         * <p>This is a shortcut for {@code .strikethrough(true)}.
         *
         * @return this builder
         */
        @Tolerate
        public FontBuilder strikethrough() {
            this.strikethrough = true;
            return this;
        }

        /**
         * Sets the desired size for the resulting font.
         *
         * @param size the size
         * @return this builder
         * @throws IllegalArgumentException if size is non-positive, infinite or NaN
         */
        public FontBuilder size(double size) {
            checkSize(size);
            size$set = true;
            size$value = size;
            return this;
        }

        // the rest generated by Lombok
    }

    private static void checkSize(double size) {
        if (!(Double.isFinite(size) && size > 0)) {
            throw new IllegalArgumentException("Size must be finite and positive, found: " + size);
        }
    }
}
