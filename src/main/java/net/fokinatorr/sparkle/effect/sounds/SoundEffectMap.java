package net.fokinatorr.sparkle.effect.sounds;

import net.fokinatorr.sparkle.effect.EffectMap;

/**
 * An effect map that stores sound effects.
 */
public class SoundEffectMap extends EffectMap<SoundEffect> {
    /**
     * Creates a new {@code SoundEffectMap} with all effect values set to respective default ones.
     */
    public SoundEffectMap() {
        super(SoundEffect.values());
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public SoundEffectMap copy() {
        SoundEffectMap copy = new SoundEffectMap();
        for (int i = 0; i < values.length(); i++) {
            copy.values.set(i, values.get(i));
        }
        return copy;
    }
}
