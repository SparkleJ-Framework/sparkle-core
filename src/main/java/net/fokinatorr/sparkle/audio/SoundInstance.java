package net.fokinatorr.sparkle.audio;

import net.fokinatorr.sparkle.effect.EffectMap;
import net.fokinatorr.sparkle.effect.sounds.SoundEffect;

import java.util.Objects;

/**
 * A playable sound instance. It has a {@link State state} and may have {@link SoundEffect sound effects}.
 * <p><i>This interface is implemented by the internal APIs, which expect a concrete implementation,
 * and thus this interface must not be implemented directly or indirectly by other classes.</i>
 * @param <SELF> the type of this sound instance
 */
public interface SoundInstance<SELF extends SoundInstance<SELF>> {

    // Sound state

    /**
     * A state of a sound instance.
     */
    enum State {
        /**
         * The initial state. The sound position is at the beginning, and the sound is not playing.
         * This state does not guarantee that the sound was never played yet.
         */
        INITIAL,
        /**
         * The playing state. The sound is currently playing.
         */
        PLAYING,
        /**
         * The paused state. The sound position is at where the sound was paused, and the sound is not playing.
         * Changing from this state to playing state will resume the sound.
         */
        PAUSED,
        /**
         * The stopped state. The sound position is at the beginning, and the sound is not playing.
         * This state guarantees that the sound has already been played at least once.
         */
        STOPPED
    }

    /**
     * If this sound is stopped, firstly {@link #rewind() rewinds} it, then plays.
     * Otherwise, if it is already playing, does nothing, otherwise plays it.
     */
    void play();

    /**
     * If this sound is playing, pauses it, otherwise does nothing.
     */
    void pause();

    /**
     * If this sound is in initial state or stopped, does nothing, otherwise
     * stops this sound.
     */
    void stop();

    /**
     * If the state of this sound is already initial, does nothing. If this sound
     * is playing or paused, firstly {@link #stop() stops} it, then rewinds it and sets the state to initial.
     * If this sound is stopped, just sets the state to initial.
     */
    void rewind();

    /**
     * Calls one of the state changing methods depending on the given state enum.
     * <ul>
     *     <li>If the given state is {@link State#PLAYING}, calls {@link #play()} on this sound;</li>
     *     <li>For {@link State#PAUSED}, calls {@link #pause()};</li>
     *     <li>For {@link State#STOPPED}, calls {@link #stop()};</li>
     *     <li>For {@link State#INITIAL}, calls {@link #rewind()}.</li>
     * </ul>
     * @param newState the new state
     * @return the actual current state after calling the corresponding method
     * @throws NullPointerException if the state is {@code null}
     */
    default State setState(State newState) {
        switch (Objects.requireNonNull(newState)) {
            case PLAYING -> play();
            case PAUSED -> pause();
            case STOPPED -> stop();
            case INITIAL -> rewind();
        }
        return getState();
    }

    /**
     * Returns the current state of this sound.
     * @return the current state
     */
    State getState();


    // Properties

    /**
     * Sets the given effect to the given value, which is normalized according to the given effect's rules.
     * @param effect the effect
     * @param value the new value
     * @throws NullPointerException if the given sound effect is {@code null}
     * @return this sound instance
     */
    SELF effect(SoundEffect effect, double value);

    /**
     * Sets the volume for this sound. The given new volume value is normalized according to the rules of the volume effect.
     * @param newVolume the new volume
     * @return this sound instance
     */
    default SELF volume(double newVolume) {
        return effect(SoundEffect.VOLUME, newVolume);
    }

    /**
     * Sets the pitch for this sound. The given new pitch value is normalized according to the rules of the pitch effect.
     * @param newPitch the new pitch
     * @return this sound instance
     */
    default SELF pitch(double newPitch) {
        return effect(SoundEffect.PITCH, newPitch);
    }

    /**
     * Sets the pan for this sound. The given new pan value is normalized according to the rules of the pan effect.
     * @param newPan the new pan
     * @return this sound instance
     */
    default SELF pan(double newPan) {
        return effect(SoundEffect.PAN, newPan);
    }

    /**
     * Returns the given effect's value for this sound.
     * @param effect the effect
     * @return the effect's value
     * @throws NullPointerException if the effect is {@code null}
     */
    double effect(SoundEffect effect);

    /**
     * Returns the volume of this sound.
     * @return the volume
     */
    default double volume() {
        return effect(SoundEffect.VOLUME);
    }

    /**
     * Returns the pitch of this sound.
     * @return the pitch
     */
    default double pitch() {
        return effect(SoundEffect.PITCH);
    }

    /**
     * Returns the pan of this sound.
     * @return the pan
     */
    default double pan() {
        return effect(SoundEffect.PAN);
    }

    /**
     * Copies the sound effects to this sound.
     *
     * @param soundEffects the sound effects to copy
     * @return this sound instance
     * @throws NullPointerException if the given sound effect map is {@code null}
     */
    SELF copyPropertiesFrom(EffectMap<? super SoundEffect> soundEffects);

    /**
     * Attaches the sound effects to this sound. The values from this map will be copied
     * to this sound constantly.
     * @param soundEffects the sound effect map to listen to
     * @return this sound instance
     * @throws NullPointerException if the given sound effect map is {@code null}
     */
    SELF attachProperties(EffectMap<? super SoundEffect> soundEffects);

    /**
     * Detaches the sound effects from this sound. The properties of this sound will no longer
     * be constantly changing after calling this method.
     *
     * @return this sound instance
     */
    SELF detachProperties();
}
