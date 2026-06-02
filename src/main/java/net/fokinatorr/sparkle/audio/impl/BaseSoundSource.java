package net.fokinatorr.sparkle.audio.impl;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import net.fokinatorr.sparkle.audio.SoundInstance;
import net.fokinatorr.sparkle.effect.EffectMap;
import net.fokinatorr.sparkle.effect.sounds.SoundEffect;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.nio.FloatBuffer;
import java.util.Objects;

import static org.lwjgl.openal.ALC10.alcMakeContextCurrent;
import static net.fokinatorr.lwjgl.util.openal.AL10errchk.*;
import static org.lwjgl.system.MemoryUtil.memAllocFloat;
import static org.lwjgl.system.MemoryUtil.memDuplicate;
import static net.fokinatorr.sparkle.util.BufferUtils.*;

/**
 * Base interface for managing OpenAL sound sources.
 *
 * @param <SELF> the type of this sound buffer
 */
@Slf4j
@Getter
public abstract class BaseSoundSource<SELF extends BaseSoundSource<SELF>> implements NonThrowingAutoCloseable, SoundInstance<SELF> {

    /**
     * The ALC context handle.
     */
    protected final long alcContext; // pointer
    /**
     * The OpenAL source ID.
     */
    protected final int sourceId;
    /**
     * The attached sound effect map that will be listened. Ignored if {@code null}.
     */
    protected EffectMap<? super SoundEffect> attachedEffects;

    /**
     * Constructor for subclasses to call.
     */
    protected BaseSoundSource(long alcContext, int sourceId) {
        alcMakeContextCurrent(alcContext);
        this.alcContext = alcContext;
        this.sourceId = sourceId;
        alSourcei(sourceId, AL_SOURCE_RELATIVE, AL_FALSE);
        alSource3f(sourceId, AL_POSITION, 0.0f, 0.0f, 0.0f);
    }

    /**
     * Enum class representing an OpenAL sound source state.
     */
    @Getter
    @RequiredArgsConstructor
    @FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
    public enum SourceState {
        INITIAL(AL_INITIAL),
        PLAYING(AL_PLAYING),
        PAUSED(AL_PAUSED),
        STOPPED(AL_STOPPED);

        /**
         * The corresponding OpenAL source state.
         */
        int openALSourceState;

        /**
         * Returns a source state corresponding to the given OpenAL source state.
         *
         * @param openALSourceState the OpenAL source state
         * @return the corresponding source state instance
         * @throws IllegalArgumentException if there is no such source state
         */
        public static SourceState valueOf(int openALSourceState) {
            return switch (openALSourceState) {
                case AL_INITIAL -> INITIAL;
                case AL_PLAYING -> PLAYING;
                case AL_PAUSED -> PAUSED;
                case AL_STOPPED -> STOPPED;
                default -> throw new IllegalArgumentException("Unexpected source state: " + openALSourceState);
            };
        }

        /**
         * Converts this OpenAL source state to a {@link SoundInstance.State}.
         * @return the corresponding {@link SoundInstance.State} to this source state
         */
        public SoundInstance.State toPublicAPIState() {
            return switch (this) {
                case INITIAL -> SoundInstance.State.INITIAL;
                case PLAYING -> SoundInstance.State.PLAYING;
                case PAUSED -> SoundInstance.State.PAUSED;
                case STOPPED -> SoundInstance.State.STOPPED;
            };
        }
    }

    /**
     * This method must return this sound source.
     *
     * @return this sound source
     */
    protected abstract SELF self();

    /**
     * If the state of this source is stopped, firstly sets it to initial, then to playing.
     * Otherwise, if the state is not already playing, sets it to playing.
     * <p>If the state was paused, the source is resumed, i.e. starts playing from the
     * current sampling offset. Otherwise, the source starts playing from the beginning.
     */
    @Override
    public void play() {
        alcMakeContextCurrent(alcContext);
        // alSourcePlay applied to a stopped sound changes the state
        // firstly to initial, then to playing, so allow for potential rewind() overrides
        if (getALState() == SourceState.STOPPED) {
            rewind();
        }
        // alSourcePlay applied to an already playing source will reset
        // the source's sampling offset, i.e. start playing it from the beginning.
        // We change that to a NOP to avoid confusion and encourage explicit stopping for that purpose
        if (getALState() != SourceState.PLAYING) {
            alSourcePlay(sourceId);
        }
    }

    /**
     * If the state of this source is playing, sets it to paused, otherwise does nothing.
     */
    @Override
    public void pause() {
        alcMakeContextCurrent(alcContext);
        alSourcePause(sourceId);
    }

    /**
     * If the state of this source is initial or stopped, does nothing, otherwise
     * sets the state of this source to stopped.
     */
    @Override
    public void stop() {
        alcMakeContextCurrent(alcContext);
        alSourceStop(sourceId);
    }

    /**
     * If the state of this source is already initial, does nothing. If the state
     * is playing or paused, firstly {@link #stop() stops} this source, then sets the state
     * to initial. If the state is stopped, just sets the state to initial.
     */
    @Override
    public void rewind() {
        alcMakeContextCurrent(alcContext);
        // alSourceRewind applied to a playing or paused sound changes the state
        // firstly to stopped, then to initial, so allow for potential stop() overrides
        SourceState alState = getALState();
        if (alState == SourceState.PAUSED || alState == SourceState.PLAYING) {
            stop();
        }
        alSourceRewind(sourceId);
    }

    /**
     * Returns the OpenAL source state of this source.
     * @return the source state
     */
    public SourceState getALState() {
        alcMakeContextCurrent(alcContext);
        return SourceState.valueOf(alGetSourcei(sourceId, AL_SOURCE_STATE));
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public SoundInstance.State getState() {
        return getALState().toPublicAPIState();
    }

    /**
     * Sets the pitch for this sound source.
     *
     * @param newPitch the new pitch
     * @return this sound source
     */
    public SELF alPitch(float newPitch) {
        alcMakeContextCurrent(alcContext);
        alSourcef(sourceId, AL_PITCH, newPitch);
        return self();
    }

    /**
     * Sets the gain for this sound source.
     *
     * @param newGain the new gain
     * @return this sound source
     */
    public SELF alGain(float newGain) {
        alcMakeContextCurrent(alcContext);
        alSourcef(sourceId, AL_GAIN, newGain);
        return self();
    }

    /**
     * Sets the position for this sound source (relative to the listener's position).
     *
     * @param x the X coordinate
     * @param y the Y coordinate
     * @param z the Z coordinate
     * @return this sound source
     */
    public SELF alPosition(float x, float y, float z) {
        alcMakeContextCurrent(alcContext);
        alSource3f(
                sourceId, AL_POSITION,
                x, y, z
        );
        return self();
    }

    /**
     * {@inheritDoc}
     * @param effect {@inheritDoc}
     * @param value {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public SELF effect(SoundEffect effect, double value) {
        Objects.requireNonNull(effect, "sound effect");
        value = effect.normalize(value);
        return switch (effect) {
            case VOLUME -> alGain((float) (value / 100d));
            case PITCH -> alPitch((float) PitchConversion.toALPitch(value));
            case PAN -> alPosition((float) (value / 100d), 0f, 0f);
        };
    }

    /**
     * {@inheritDoc}
     * @param effect {@inheritDoc}
     * @return {@inheritDoc}
     * @throws NullPointerException {@inheritDoc}
     */
    @Override
    public double effect(SoundEffect effect) {
        return switch (Objects.requireNonNull(effect, "sound effect")) {
            case VOLUME -> alGain() * 100d;
            case PITCH -> PitchConversion.fromALPitch(alPitch());
            case PAN -> alPosition()[0] * 100d;
        };
    }

    /**
     * {@inheritDoc}
     * @param soundEffects {@inheritDoc}
     * @return {@inheritDoc}
     * @throws NullPointerException {@inheritDoc}
     */
    @Override
    public SELF copyPropertiesFrom(EffectMap<? super SoundEffect> soundEffects) {
        Objects.requireNonNull(soundEffects, "sound effects");
        return alPitch((float) PitchConversion.toALPitch(soundEffects.getDouble(SoundEffect.PITCH)))
                .alGain((float) (soundEffects.getDouble(SoundEffect.VOLUME) / 100d))
                .alPosition((float) (soundEffects.getDouble(SoundEffect.PAN) / 100d), 0f, 0f);
    }

    /**
     * {@inheritDoc}
     * @param soundEffects {@inheritDoc}
     * @return {@inheritDoc}
     * @throws NullPointerException {@inheritDoc}
     */
    @Override
    public SELF attachProperties(EffectMap<? super SoundEffect> soundEffects) {
        this.attachedEffects = Objects.requireNonNull(
                soundEffects,
                "Sound effects map cannot be null"
        );
        return self();
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public SELF detachProperties() {
        this.attachedEffects = null;
        return self();
    }

    /**
     * {@return the pitch of this sound source}
     */
    public float alPitch() {
        alcMakeContextCurrent(alcContext);
        return alGetSourcef(sourceId, AL_PITCH);
    }

    /**
     * {@return the gain of this sound source}
     */
    public float alGain() {
        alcMakeContextCurrent(alcContext);
        return alGetSourcef(sourceId, AL_GAIN);
    }

    /**
     * Returns a {@code float} array with length {@code 3}, where the 0th element represents the X position
     * of this sound source, the 1st element represents the Y position of this sound source and
     * the 2nd element represents the Z position of this sound source. Changing the contents of the array
     * will not affect this sound source.
     *
     * @return the position of this sound source
     */
    public float[] alPosition() {
        alcMakeContextCurrent(alcContext);
        FloatBuffer pos = memAllocFloat(3);
        try (var _ = freeing(pos)) {
            alGetSource3f(
                    sourceId, AL_POSITION,
                    pos,
                    memDuplicate(pos).position(1),
                    memDuplicate(pos).position(2)
            );
            pos.clear();
            return new float[]{pos.get(), pos.get(), pos.get()};
        }
    }

    /**
     * Ticks this source. This method is executed repeatedly for each {@link SourceState#PLAYING playing} sound source in the audio engine loop.
     */
    public void tick() {
        alcMakeContextCurrent(alcContext);
        if (attachedEffects != null) {
            //noinspection resource
            copyPropertiesFrom(attachedEffects);
        }
    }

    /**
     * Destroys this sound source and releases all associated resources.
     * The sound source should not be able to be used after calling this method.
     * Calling this method more than once should not have any effect.
     */
    @Override
    public abstract void close(); // Overrides JavaDoc
}
