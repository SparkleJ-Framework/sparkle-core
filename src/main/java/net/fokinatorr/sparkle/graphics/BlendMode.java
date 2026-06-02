package net.fokinatorr.sparkle.graphics;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.util.function.IntBinaryOperator;

import static lombok.AccessLevel.PRIVATE;

/**
 * Enum representing different blending strategies for combining source and destination pixels.
 * Each blend mode uses a specific mathematical operation to compute the resulting color.
 */
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = PRIVATE)
public enum BlendMode {
    /**
     * Standard blending, dependent on the graphics backend used.
     */
    NORMAL((_, b)->b, BlendType.ARGB),
    /**
     * Sums the colors' components.
     * Suitable for glow and lighting effects.
     * @see ARGB#add(int, int)
     */
    ADD(ARGB::add, BlendType.ARGB),
    /**
     * Subtracts the colors' components.
     * Produces inverted, transparent results.
     * @see ARGB#blendSubtract(int, int)
     */
    BLEND_SUBTRACT(ARGB::blendSubtract, BlendType.ARGB),
    /**
     * Subtracts RGB color channels, summing alpha instead.
     * Produces more opaque results than {@link #BLEND_SUBTRACT}.
     * @see ARGB#rgbSubtract(int, int)
     */
    RGB_SUBTRACT(ARGB::rgbSubtract, BlendType.RGB),
    /**
     * Multiplies the colors' components.
     * Produces darker results, useful for shadows and darkening effects.
     * @see ARGB#blendMultiply(int, int)
     */
    BLEND_MULTIPLY(ARGB::blendMultiply, BlendType.ARGB),
    /**
     * Multiplies RGB color channels, summing alpha instead.
     * Produces more opaque results than {@link #BLEND_MULTIPLY}.
     * @see ARGB#rgbMultiply(int, int)
     */
    RGB_MULTIPLY(ARGB::rgbMultiply, BlendType.RGB);

    IntBinaryOperator op;
    /**
     * -- GETTER --
     * <p>
     * The blend type that determines how alpha channel is handled during blending.
     * @return the blend type (ARGB or RGB)
     * @see BlendType
     */
    @Getter BlendType type;

    /**
     * Applies this blend mode to two colors.
     *
     * @param color1 the source color
     * @param color2 the destination color
     * @return the blended color result
     */
    public int apply(int color1, int color2) {
        return op.applyAsInt(color1, color2);
    }

    /**
     * Enum representing how blending operations handle the alpha channel.
     */
    public enum BlendType {
        /**
         * Applies the same blending operation to all channels including alpha.
         */
        ARGB, 
        /**
         * Applies blending only to RGB color channels while using additive blending for the alpha channel.
         */
        RGB 
    }
}
