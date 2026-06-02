package net.fokinatorr.sparkle.audio.impl;

import lombok.experimental.UtilityClass;
import net.fokinatorr.sparkle.effect.sounds.SoundEffect;

/**
 * Sound effect value conversion utils.
 */
@UtilityClass
class PitchConversion {
    // OpenAL pitch formula is 2^octaves
    // Pitch effect value formula is 10*semitones

    /**
     * Number of 0.1-semitone units per octave (12 semitones * 10). (The pitch effect unit
     * is {@code 0.1} semitones, and OpenAL requires octaves)
     */
    private final double STEPS_PER_OCTAVE = 120.0;
    /**
     * Precomputed scale factor: {@code ln(2) / }{@link #STEPS_PER_OCTAVE}.
     * <p>
     * Used to convert {@code ln(alPitch)} to {@code log₂(alPitch) * STEPS_PER_OCTAVE} via division:
     * <pre><code>
     * log₂(alPitch) * STEPS_PER_OCTAVE =
     * = ln(alPitch) / ln(2) * STEPS_PER_OCTAVE =
     * = ln(alPitch) / (ln(2) / STEPS_PER_OCTAVE) =
     * = ln(alPitch) / LOG_TO_PITCH_SCALE
     * </code></pre>
     */
    private final double LOG_TO_PITCH_SCALE = Math.log(2) / STEPS_PER_OCTAVE;

    /**
     * Converts the given {@link SoundEffect#PITCH pitch sound effect} value to a valid OpenAL pitch.
     * @param pitch the pitch effect value
     * @return the corresponding OpenAL pitch value
     * @throws IllegalArgumentException if the given argument is infinite or NaN
     */
    double toALPitch(double pitch) {
        if (Double.isNaN(pitch) || Double.isInfinite(pitch)) {
            throw new IllegalArgumentException("Invalid pitch: " + pitch);
        }
        // OpenAL's pitch value formula is 2^octaves
        return Math.pow(2.0, pitch / STEPS_PER_OCTAVE);
    }

    /**
     * Converts the given OpenAL pitch value to a sound effect pitch value (not normalized).
     * @param alPitch the AL pitch value
     * @return the corresponding sound effect pitch value
     * @throws IllegalArgumentException if the given argument is infinite, NaN or non-positive
     */
    double fromALPitch(double alPitch) {
        if (alPitch <= 0.0 || Double.isNaN(alPitch) || Double.isInfinite(alPitch)) {
            throw new IllegalArgumentException("Invalid AL pitch: " + alPitch);
        }
        // The below expression is effectively equal to log₂(alPitch) * STEPS_PER_OCTAVE
        return Math.log(alPitch) / LOG_TO_PITCH_SCALE;
    }
}
