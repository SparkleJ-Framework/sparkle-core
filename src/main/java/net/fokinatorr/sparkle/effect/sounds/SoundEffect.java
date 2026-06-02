package net.fokinatorr.sparkle.effect.sounds;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import net.fokinatorr.sparkle.effect.NormalizableEffect;
import net.fokinatorr.sparkle.util.Mth;

/**
 * A sound effect.
 */
@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public enum SoundEffect implements NormalizableEffect {
    /**
     * The volume sound effect.
     * <p><i>Note for Scratchers: Unlike in Scratch, the volume is a sound effect rather than a separate property.</i>
     */
    VOLUME(0, 100, 100),
    /**
     * The pitch sound effect.
     * <p><i>Note for Scratchers: The effect is similar to the "pitch" sound effect in Scratch. The only thing different
     * from Scratch's "pitch" effect is the value range, being as in TurboWarp when "Remove Miscellaneous Limits" is enabled.</i>
     */
    PITCH(-1000, 1000, 0),
    /**
     * The left-right pan sound effect. This is only guaranteed to work with mono sounds.
     * <p><i>Note for Scratchers: The effect is similar to the "pan left/right" sound effect in Scratch.</i>
     */
    PAN(-100, 100, 0);

    double min;
    double max;
    double defaultValue;

    /**
     * {@inheritDoc}
     * @param value {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public double normalize(double value) {
        return Mth.clamp(value, min, max);
    }
}
