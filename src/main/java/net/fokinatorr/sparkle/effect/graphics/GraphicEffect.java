package net.fokinatorr.sparkle.effect.graphics;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import net.fokinatorr.sparkle.effect.NormalizableEffect;
import net.fokinatorr.sparkle.util.Mth;

/**
 * A graphic effect.
 * <p>Some graphic effects can only be applied to rasterized content (images)
 */
@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public enum GraphicEffect implements NormalizableEffect {
    /**
     * The hue-shift graphic effect.
     * <p><i>Note for Scratchers: This effect is similar to the "color" effect in Scratch.
     * Unlike in Scratch, the max meaningful value of this effect is {@code 360} and not {@code 200}.</i>
     */
    HUE_SHIFT(0, 360, true),
    /**
     * The bulge graphic effect.
     * <p><i>Note for Scratchers: This effect is similar to the "fisheye" effect in Scratch.</i>
     */
    BULGE,
    /**
     * The whirl graphic effect.
     */
    WHIRL,
    /**
     * The skew graphic effect. Skew is performed along the X axis.
     */
    SKEW_X,
    /**
     * The skew graphic effect. Skew is performed along the Y axis.
     */
    SKEW_Y,
    /**
     * The pixelation graphic effect.
     * <p><i>Note for Scratchers: This effect is similar to the "pixelate" effect in Scratch.</i>
     */
    PIXELATION(0, Double.POSITIVE_INFINITY, false),
    /**
     * The mosaic graphic effect.
     */
    MOSAIC(0, Double.POSITIVE_INFINITY, false),
    /**
     * The brightness graphic effect.
     */
    BRIGHTNESS(-100, 100, false),
    /**
     * The fade graphic effect. {@code 0} - fully opaque, {@code 100} - fully transparent.
     * <p><i>Note for Scratchers: This effect is similar to the "ghost" effect in Scratch.</i>
     */
    FADE(0, 100, false);

    /**
     * The minimal value of this effect.
     */
    double min;
    /**
     * The maximal value of this effect.
     */
    double max;
    /**
     * If {@code true} then uses wrap-around clamping in normalization, otherwise normal clamping.
     */
    boolean useWrapClamp;

    /**
     * Constructor for effects without range
     */
    GraphicEffect() {
        this(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, false);
    }

    /**
     * {@inheritDoc}
     *
     * @param value {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public double normalize(double value) {
        return useWrapClamp ? Mth.wrapClamp(value, min, max) : Mth.clamp(value, min, max);
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public double getDefaultValue() {
        return 0;
    }
}
