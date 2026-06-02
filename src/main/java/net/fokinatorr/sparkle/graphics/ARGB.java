package net.fokinatorr.sparkle.graphics;

import lombok.experimental.UtilityClass;

/**
 * Utility methods that help treating an {@code int} value as a ARGB-format color.
 * <p>
 * ARGB stands for <span style="background-color: #000000; color: rgba(255, 255, 255, 0.5);">Alpha</span> (opacity),
 * <span style="color: #FF0000">Red</span>,
 * <span style="color: #00FF00">Green</span>,
 * <span style="color: #0000FF">Blue</span>.
 * Each of these properties are called color components
 * or channels. Each component takes up 8 bits of the number, which means they range between 0 and 255 inclusive, and the
 * resulting component values in blending methods are clamped between that range.
 * <p>
 * The bits of an {@code int} value are treated as follows, assuming bit {@code 0} is
 * the most significant bit, and bit {@code 31} is the least significant bit:
 * <ul>
 * <li>bits from {@code 0} to {@code 7} representing alpha value,</li>
 * <li>bits from {@code 8} to {@code 15} representing red value,</li>
 * <li>bits from {@code 16} to {@code 23} representing green value,</li>
 * <li>bits from {@code 24} to {@code 31} representing blue value.</li>
 * </ul>
 *
 * <p><i>Note for Scratchers: Subtractive and multiplicative blendings have 2 different variations: layered ({@code rgbXxx()})
 * and true ({@code blendXxx()}). Layered variants always use additive blending for alpha channels - similarly to what Scratch does when
 * half-transparent sprites overlap. True variants use the same blending for all channels, which is what most modern software (including image
 * editors) do. <b>Be careful with true blendings; for example, using {@link #blendSubtract(int, int) true subtractive blending} on two opaque colors will
 * result in a fully transparent color!</b></i>
 */
@UtilityClass
public class ARGB {

    // Getting the color values

    /**
     * Returns the alpha value of the given color (unsigned).
     *
     * @param color the color
     * @return the alpha value
     */
    public byte alpha(int color) {
        return (byte) (color >>> 24);
    }

    /**
     * Returns the red value of the given color (unsigned).
     *
     * @param color the color
     * @return the red value
     */
    public byte red(int color) {
        return (byte) (color >>> 16 & 0xFF);
    }

    /**
     * Returns the green value of the given color (unsigned).
     *
     * @param color the color
     * @return the green value
     */
    public byte green(int color) {
        return (byte) (color >>> 8 & 0xFF);
    }

    /**
     * Returns the blue value of the given color (unsigned).
     *
     * @param color the color
     * @return the blue value
     */
    public byte blue(int color) {
        return (byte) (color & 0xFF);
    }

    // Setting color values

    /**
     * Sets the alpha value for the given color.
     *
     * @param color the color
     * @param alpha the new alpha value
     * @return the new color
     */
    public int alpha(int color, byte alpha) {
        return color & 0x00FFFFFF | (alpha & 0xFF) << 24;
    }

    /**
     * Sets the red value for the given color.
     *
     * @param color the color
     * @param red   the new red value
     * @return the new color
     */
    public int red(int color, byte red) {
        return color & 0xFF00FFFF | (red & 0xFF) << 16;
    }

    /**
     * Sets the green value for the given color.
     *
     * @param color the color
     * @param green the new green value
     * @return the new color
     */
    public int green(int color, byte green) {
        return color & 0xFFFF00FF | (green & 0xFF) << 8;
    }

    /**
     * Sets the blue value for the given color.
     *
     * @param color the color
     * @param blue  the new blue value
     * @return the new color
     */
    public int blue(int color, byte blue) {
        return color & 0xFFFFFF00 | blue & 0xFF;
    }

    // Construction

    /**
     * Creates a new color with the given values.
     *
     * @param alpha the alpha value
     * @param red   the red value
     * @param green the green value
     * @param blue  the blue value
     * @return a new color
     */
    public int color(byte alpha, byte red, byte green, byte blue) {
        return (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
    }

    /**
     * Creates a new, fully opaque color with the given values.
     *
     * @param red   the red value
     * @param green the green value
     * @param blue  the blue value
     * @return a new color
     */
    public int opaqueColor(byte red, byte green, byte blue) {
        return 0xFF000000 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
    }

    /**
     * Creates a new, fully transparent color with the given values. No matter which values were passed,
     * the color will not be visible until its alpha value becomes greater than {@code 0}.
     *
     * @param red   the red value
     * @param green the green value
     * @param blue  the blue value
     * @return a new color
     */
    public int transparentColor(byte red, byte green, byte blue) {
        return /* 0x00000000 | */(red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
    }

    /**
     * Returns a hexadecimal color notation string representation of the given color. That is,
     * <pre>{@code #AARRGGBB}</pre>
     * where each letter pair represents one component value in hexadecimal notation.
     * @param color the color
     * @return the color's string representation
     */
    public String toString(int color) {
        return "#%08X".formatted(color);
    }

    // Blending

    /**
     * Sums the given two colors' components. The layered additive blending and true additive blending
     * do the same thing, so this method is responsible for both of these blending variants.
     *
     * @param color1 the first color
     * @param color2 the second color
     * @return the additive blending of the given colors
     */
    public int add(int color1, int color2) {
        // @formatter:off
        byte    alpha1 = alpha(color1), alpha2 = alpha(color2),
                red1   = red(color1),   red2   = red(color2),
                green1 = green(color1), green2 = green(color2),
                blue1  = blue(color1),  blue2  = blue(color2);

        return    Math.min(255, Byte.toUnsignedInt(alpha1) + Byte.toUnsignedInt(alpha2)) << 24
                | Math.min(255, Byte.toUnsignedInt(red1)   + Byte.toUnsignedInt(red2))   << 16
                | Math.min(255, Byte.toUnsignedInt(green1) + Byte.toUnsignedInt(green2)) << 8
                | Math.min(255, Byte.toUnsignedInt(blue1)  + Byte.toUnsignedInt(blue2));
        // @formatter:on
    }

    /**
     * Subtracts the second color's RGB components from the first color's RGB components. The alpha channels get summed instead,
     * resulting in a layered blending.
     *
     * @param color1 the first color
     * @param color2 the second color
     * @return the layered subtractive blending of the given colors
     */
    public int rgbSubtract(int color1, int color2) {
        // @formatter:off
        byte    alpha1 = alpha(color1), alpha2 = alpha(color2),
                red1   = red(color1),   red2   = red(color2),
                green1 = green(color1), green2 = green(color2),
                blue1  = blue(color1),  blue2  = blue(color2);

        return    Math.min(255, Byte.toUnsignedInt(alpha1) + Byte.toUnsignedInt(alpha2)) << 24
                | Math.max(0,   Byte.toUnsignedInt(red1)   - Byte.toUnsignedInt(red2))   << 16
                | Math.max(0,   Byte.toUnsignedInt(green1) - Byte.toUnsignedInt(green2)) << 8
                | Math.max(0,   Byte.toUnsignedInt(blue1)  - Byte.toUnsignedInt(blue2));
        // @formatter:on
    }

    /**
     * Subtracts the second color's components from the first color's components. The alpha channels also get subtracted,
     * resulting in a true blending.
     *
     * @param color1 the first color
     * @param color2 the second color
     * @return the true subtractive blending of the given colors
     */
    public int blendSubtract(int color1, int color2) {
        // @formatter:off
        byte    alpha1 = alpha(color1), alpha2 = alpha(color2),
                red1   = red(color1),   red2   = red(color2),
                green1 = green(color1), green2 = green(color2),
                blue1  = blue(color1),  blue2  = blue(color2);

        return      Math.min(255, Byte.toUnsignedInt(alpha1) - Byte.toUnsignedInt(alpha2)) << 24
                  | Math.max(0,   Byte.toUnsignedInt(red1)   - Byte.toUnsignedInt(red2))   << 16
                  | Math.max(0,   Byte.toUnsignedInt(green1) - Byte.toUnsignedInt(green2)) << 8
                  | Math.max(0,   Byte.toUnsignedInt(blue1)  - Byte.toUnsignedInt(blue2));
        // @formatter:on
    }

    /**
     * Multiplies the given two colors' RGB components. The alpha channels get summed instead,
     * resulting in a layered blending.
     *
     * @param color1 the first color
     * @param color2 the second color
     * @return the layered multiplicative blending of the given colors
     */
    public int rgbMultiply(int color1, int color2) {
        // @formatter:off
        byte    alpha1 = alpha(color1), alpha2 = alpha(color2),
                red1   = red(color1),   red2   = red(color2),
                green1 = green(color1), green2 = green(color2),
                blue1  = blue(color1),  blue2  = blue(color2);

        return   Math.min(255, Byte.toUnsignedInt(alpha1) + Byte.toUnsignedInt(alpha2)            ) << 24
               | (             Byte.toUnsignedInt(red1)   * Byte.toUnsignedInt(red2)   + 127) / 255 << 16
               | (             Byte.toUnsignedInt(green1) * Byte.toUnsignedInt(green2) + 127) / 255 << 8
               | (             Byte.toUnsignedInt(blue1)  * Byte.toUnsignedInt(blue2)  + 127) / 255;
        // @formatter:on
    }

    /**
     * Multiplies the given two colors' components. The alpha channels also get multiplied,
     * resulting in a true blending.
     *
     * @param color1 the first color
     * @param color2 the second color
     * @return the true multiplicative blending of the given colors
     */
    public int blendMultiply(int color1, int color2) {
        // @formatter:off
        byte    alpha1 = alpha(color1), alpha2 = alpha(color2),
                red1   = red(color1),   red2   = red(color2),
                green1 = green(color1), green2 = green(color2),
                blue1  = blue(color1),  blue2  = blue(color2);

        return     (Byte.toUnsignedInt(alpha1) * Byte.toUnsignedInt(alpha2) + 127) / 255 << 24
                 | (Byte.toUnsignedInt(red1)   * Byte.toUnsignedInt(red2)   + 127) / 255 << 16
                 | (Byte.toUnsignedInt(green1) * Byte.toUnsignedInt(green2) + 127) / 255 << 8
                 | (Byte.toUnsignedInt(blue1)  * Byte.toUnsignedInt(blue2)  + 127) / 255;
        // @formatter:on
    }

    // Misc

    /**
     * Turns the given color into its fully opaque version.
     *
     * @param color the color
     * @return the new, fully opaque color
     */
    public int opaque(int color) {
        return color | 0xFF000000;
    }

    /**
     * Turns the given color into its fully transparent version. The color will not be visible until its alpha
     * value becomes more than {@code 0}.
     *
     * @param color the color
     * @return the new, fully transparent color
     */
    public int transparent(int color) {
        return color & 0x00FFFFFF;
    }
}
