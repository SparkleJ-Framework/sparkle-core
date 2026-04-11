package ru.fokinatorr.sparkle.audio.impl;

import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.objects.ObjectObjectImmutablePair;
import lombok.AccessLevel;
import lombok.experimental.ExtensionMethod;
import lombok.experimental.FieldDefaults;
//import lombok.extern.lwjgl.ALCheckError;
import lombok.extern.slf4j.Slf4j;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.ALCCapabilities;
import ru.fokinatorr.sparkle.audio.AudioManager;
import ru.fokinatorr.sparkle.audio.impl.bufferprovider.SoundBufferProvider;
import ru.fokinatorr.sparkle.audio.impl.io.ParsedSoundImpl;
import ru.fokinatorr.sparkle.audio.io.SoundDecoder;
import ru.fokinatorr.sparkle.context.AppContext;
import ru.fokinatorr.sparkle.util.GUID;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.lwjgl.openal.ALC.*;
import static org.lwjgl.openal.ALC10.*;
import static org.lwjgl.system.MemoryUtil.NULL;
import static ru.fokinatorr.lwjgl.util.openal.AL10errchk.*;
import static ru.fokinatorr.sparkle.audio.impl.BaseSoundSource.SourceState.PLAYING;

/**
 * The entry point for creating an OpenAL audio engine.
 * <p>
 * The audio manager is <b>not thread-safe</b>. All methods except {@link #close()}
 * should be called from the same thread that calls {@link #tick()} (usually the main/game loop).
 * <p><i>Note: Do not manually close sound source objects returned by an instance of this class. Instead, use
 * the </i><b>{@link #destroySoundInstance(String)}</b><i> method for proper cleanup.</i>
 */
@Slf4j
@ExtensionMethod(OpenALAudioManager.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
//@ALCheckError
public class OpenALAudioManager implements AudioManager {

    private static final int DEFAULT_STREAMING_BUFFER_SIZE = 8192;
    // Look along negative Z (standard right-handed coordinate system)
    private static final float[] DEFAULT_ORIENTATION =
            {0.0f, 0.0f, -1.0f,  // look direction
                    0.0f, 1.0f, 0.0f}; // up vector

    private static final AtomicBoolean CREATE_LOCK = new AtomicBoolean();

    long device; // pointer
    long alcContext; // pointer
    final Map<Path, ParsedSoundImpl> parsedSounds = new HashMap<>();
    final Map<String, BaseSoundSource<?>> sources = new HashMap<>();
    final AppContext appContext;


    /**
     * Creates a new audio engine that opens the default audio device.
     *
     * @param appContext the application context (used to get sound decoders)
     * @throws IllegalStateException if initialization fails for any reason
     */
    public OpenALAudioManager(AppContext appContext) {
        if (!CREATE_LOCK.compareAndSet(false,true)) {
            throw new IllegalStateException("OpenALAudioManager is a singleton, only one instance allowed");
        }

        this.appContext = appContext;

        device = alcOpenDevice((ByteBuffer) null); // null = default device
        if (device == NULL) {
            throw new IllegalStateException("Could not open an audio device");
        }
        ALCCapabilities deviceCaps = createCapabilities(device);
        alcContext = alcCreateContext(device, createContextAttributes(null));
        if (alcContext == NULL) {
            throw new IllegalStateException("Could not create OpenAL device context");
        }
        alcMakeContextCurrent(alcContext);
        AL.createCapabilities(deviceCaps);
        alListener3f(AL_POSITION, 0.0f, 0.0f, 0.0f);
        alListenerfv(AL_ORIENTATION, DEFAULT_ORIENTATION);
    }

    // Loading sound data (only OGG support so far)

    /**
     * {@inheritDoc}
     *
     * @param path {@inheritDoc}
     * @throws IOException {@inheritDoc}
     */
    @Override
    public void loadSound(Path path) throws IOException {
        IOException ex = null;
        ParsedSoundImpl newSound = null;
        if (device != NULL && alcContext != NULL) {
            for (SoundDecoder decoder : appContext.getAll(SoundDecoder.class)) {
                try {
                    newSound = ParsedSoundImpl.fromPublicAPI(decoder.parseFile(path));
                    if (decoder.getSupportedExtensions().stream().noneMatch(ext -> path.getFileName().toString().endsWith(ext))) {
                        logWrongFilenameExt(decoder.getFormatName(), decoder.getSupportedExtensions(), path);
                    }
                    break;
                } catch (IOException e) {
                    log.debug("Could not read '{}' as {}", path.getFileName(), decoder.getFormatName(), e);
                    if (ex == null) {
                        ex = e;
                    } else {
                        ex.addSuppressed(e);
                    }
                }
            }
        }
        if (newSound == null) {
            if (ex != null) {
                log.error("Could not load '{}' as audio; either not an audio file or the format is unsupported", path.getFileName(), ex);
                throw ex;
            } else {
                log.error("Could not load '{}' as audio; no sound decoders available", path.getFileName());
                throw new IOException("No supported formats found");
            }
        } else {
            ParsedSoundImpl oldSound = parsedSounds.put(path, newSound);
            if (oldSound != null) {
                oldSound.close();
            }
        }
    }

    /**
     * {@inheritDoc}
     *
     * @param path {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean hasLoadedSound(Path path) {
        return parsedSounds.containsKey(path);
    }

    // Creating/managing sound sources

    /**
     * Creates a new {@link StaticSoundSource} from the loaded sound at the given path. A sound must be
     * loaded with {@link #loadSound(Path)} before calling this method.
     *
     * @param path the path to the loaded sound
     * @return a pair containing the ID of the new sound source and the sound source itself
     * @throws IllegalArgumentException if no sound is loaded at the given path
     * @throws IllegalStateException    if the audio manager is closed
     */
    @Override
    public Pair<String, StaticSoundSource> createStaticSoundInstance(Path path) {
        ensureOpen();
        ensureContext();
        ParsedSoundImpl parsed = getParsedSound(path);
        SoundBuffer buffer = parsed.createStandAloneBuffer();

        String id = GUID.generate();
        StaticSoundSource source = new StaticSoundSource(buffer);
        sources.put(id, source);
        return new ObjectObjectImmutablePair<>(id, source);
    }

    /**
     * {@inheritDoc}
     *
     * @param path {@inheritDoc}
     * @param loop {@inheritDoc}
     * @return {@inheritDoc}
     * @throws IllegalArgumentException {@inheritDoc}
     * @throws IllegalStateException    {@inheritDoc}
     */
    @Override
    public Pair<String, StreamingSoundSource> createStreamingSoundInstance(Path path, boolean loop) {
        return createStreamingSoundInstance(path, DEFAULT_STREAMING_BUFFER_SIZE, loop);
    }

    /**
     * Creates a new streaming sound source from the loaded sound at the given path. A sound must be
     * loaded with {@link #loadSound(Path)} before calling this method.
     *
     * @param path          the path to the loaded sound
     * @param maxBufferSize the maximum size (in samples per channel) for each streamed buffer
     * @param loop          whether the source should loop
     * @return a pair containing the ID of the new sound source and the sound source itself
     * @throws IllegalArgumentException if no sound is loaded at the given path
     * @throws IllegalStateException    if the audio manager is closed
     */
    public Pair<String, StreamingSoundSource> createStreamingSoundInstance(Path path, int maxBufferSize, boolean loop) {
        ensureOpen();
        ensureContext();
        ParsedSoundImpl parsed = getParsedSound(path);
        SoundBufferProvider provider = parsed.createProvider(maxBufferSize, loop);

        String id = GUID.generate();
        StreamingSoundSource source = new StreamingSoundSource(provider, 3);
        sources.put(id, source);
        return new ObjectObjectImmutablePair<>(id, source);
    }

    /**
     * Returns a sound source by the given ID, if any, otherwise returns {@code null}.
     *
     * @param id the ID
     * @return the respective sound source or {@code null}
     * @throws IllegalStateException if the audio manager is closed
     */
    @Override
    public BaseSoundSource<?> getSoundInstance(String id) {
        ensureOpen();
        return sources.get(id);
    }

    /**
     * If a sound source with the given ID exists, stops, closes and removes it, otherwise does nothing.
     *
     * @param id the ID
     * @throws IllegalStateException if the audio manager is closed
     */
    @Override
    public void destroySoundInstance(String id) {
        ensureOpen();
        ensureContext();
        if (sources.containsKey(id)) {
            BaseSoundSource<?> source = sources.remove(id);
            // The source is stopped in close() in all current implementations,
            // but maybe a new one will appear, and we'll forget about adding stop() there
            source.stop();
            source.close();
        }
    }

    // Engine state management

    /**
     * Advances the audio manager by one tick. Should be called regularly from the main/game loop.
     *
     * @throws IllegalStateException if the audio manager is closed
     */
    @Override
    public void tick() {
        ensureOpen();
        ensureContext();
        for (BaseSoundSource<?> source : sources.values()) {
            if (source.getALState() == PLAYING) source.tick();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void close() {
        parsedSounds.values().forEach(ParsedSoundImpl::close);
        parsedSounds.clear();
        sources.values().forEach(BaseSoundSource::close);
        sources.clear();
        if (alcContext != NULL) {
            alcMakeContextCurrent(NULL);
            alcDestroyContext(alcContext);
            alcContext = NULL;
        }
        if (device != NULL) {
            alcCloseDevice(device);
            device = NULL;
        }
        CREATE_LOCK.set(false);
    }

    // Private methods

    private void ensureOpen() {
        if (device == NULL || alcContext == NULL) {
            throw new IllegalStateException("AudioManager is closed");
        }
    }

    private void ensureContext() {
        if (alcContext != NULL && alcGetCurrentContext() == NULL) {
            alcMakeContextCurrent(alcContext);
        }
    }

    private ParsedSoundImpl getParsedSound(Path path) {
        if (hasLoadedSound(path)) {
            return parsedSounds.get(path);
        }
        throw new IllegalArgumentException("No sound loaded at path: " + path);
    }

    /**
     * @throws OutOfMemoryError if there is not enough space for the buffer
     */
    @SuppressWarnings("SameParameterValue")
    private static IntBuffer createContextAttributes(Int2IntMap source) {
        if (source == null || source.isEmpty()) return null;

        IntBuffer result = BufferUtils.createIntBuffer(source.size() * 2 + 1);
        for (Int2IntMap.Entry entry : source.int2IntEntrySet()) {
            result.put(entry.getIntKey())
                    .put(entry.getIntValue());
        }
        return result.put(0) // null-terminate the buffer
                .flip();
    }


    /**
     * Logs a warning about an incorrect filename extension.
     */
    private static void logWrongFilenameExt(String formatName, Collection<String> correctExt, Path filePath) {
        log.warn(
                "Loaded {} audio from '{}', but file has non-standard extension.",
                formatName, filePath.getFileName()
        );
        log.warn(
                "This is not a fatal error, but the filename may cause confusion. Consider giving it one of these extensions: {} for clarity.",
                correctExt
        );
        log.warn("Full file path: {}", filePath);
    }
}
