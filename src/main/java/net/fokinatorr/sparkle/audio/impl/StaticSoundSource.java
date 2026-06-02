package net.fokinatorr.sparkle.audio.impl;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import java.util.Objects;

import static org.lwjgl.openal.ALC10.alcMakeContextCurrent;
import static net.fokinatorr.lwjgl.util.openal.AL10errchk.*;

/**
 * Manages a static OpenAL sound source, a sound source with only one static buffer.
 */
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StaticSoundSource extends BaseSoundSource<StaticSoundSource> {

    SoundBuffer buffer;
    boolean open = true;

    /**
     * Creates a new {@code SoundSource} with the given buffer attached.
     *
     * @param buffer the buffer
     * @throws NullPointerException if the buffer is {@code null}
     */
    public StaticSoundSource(SoundBuffer buffer) {
        alcMakeContextCurrent(buffer.getAlcContext());
        super(buffer.getAlcContext(), alGenSources());
        this.buffer = Objects.requireNonNull(buffer);
        alSourcei(sourceId, AL_BUFFER, buffer.getBufferId());
    }

    /**
     * {@inheritDoc}
     *
     * @return {@inheritDoc}
     */
    @Override
    protected StaticSoundSource self() {
        return this;
    }

    /**
     * Sets this sound source to be looping if the given value is {@code true}, or sets
     * this sound source not to be looping if the given value is {@code false}.
     *
     * @param newLooping the new looping value
     * @return this sound source
     */
    public StaticSoundSource looping(boolean newLooping) {
        alcMakeContextCurrent(alcContext);
        alSourcei(sourceId, AL_LOOPING, newLooping ? AL_TRUE : AL_FALSE);
        return this;
    }

    /**
     * Determines whether this sound source is looping when played. Returns {@code true}
     * if so, or {@code false} otherwise.
     *
     * @return whether this sound source is looping
     */
    public boolean looping() {
        alcMakeContextCurrent(alcContext);
        return alGetSourcei(sourceId, AL_LOOPING) == AL_TRUE;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void close() {
        if (open) {
            alcMakeContextCurrent(alcContext);
            stop();
            try {
                alDeleteSources(sourceId);
            } finally {
                try {
                    buffer.close();
                } finally {
                    buffer = null;
                    open = false;
                }
            }
        }
    }
}
