package ru.fokinatorr.sparkle.audio.impl;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
//import lombok.extern.lwjgl.ALCheckError;

import java.util.Objects;

import static ru.fokinatorr.lwjgl.util.openal.AL10errchk.*;

/**
 * Manages a static OpenAL sound source, a sound source with only one static buffer.
 */
//@ALCheckError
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
        super(alGenSources());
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
        return alGetSourcei(sourceId, AL_LOOPING) == AL_TRUE;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void close() {
        if (open) {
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
