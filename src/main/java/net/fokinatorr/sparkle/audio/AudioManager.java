package net.fokinatorr.sparkle.audio;

import it.unimi.dsi.fastutil.Pair;
import net.fokinatorr.sparkle.audio.io.SoundDecoder;
import net.fokinatorr.sparkle.stage.sprite.Sprite;
import net.fokinatorr.sparkle.util.NonThrowingAutoCloseable;

import java.io.IOException;
import java.nio.file.Path;

/**
 * An audio manager is responsible for sound loading and managing {@link SoundInstance sound instances}.
 * <p><i>Note: Do not manually close sound instance objects returned by an audio manager. Instead, use
 * the </i><b>{@link #destroySoundInstance(String)}</b><i> method for proper cleanup.</i>
 */
public interface AudioManager extends NonThrowingAutoCloseable {

    /**
     * Loads a sound from file at the given path. If a sound is already loaded at the given path, it is closed, removed and replaced with a new one.
     * The sprite/stage assets are loaded automatically, so there's usually no need to call this method manually.
     * <p><b>See {@link SoundDecoder} for supported formats list.</b>
     *
     * @param path the path to the sound file
     * @throws IOException if something goes wrong during loading, or if the file format isn't recognized
     * @see #loadSounds(Path...)
     * @see #loadSounds(Iterable)
     * @see SoundDecoder
     */
    void loadSound(Path path) throws IOException;

    /**
     * Array bulk version of {@link #loadSound(Path)}.
     * The sprite/stage assets are loaded automatically, so there's usually no need to call this method manually.
     *
     * @param paths the paths to sound files
     * @throws IOException if something goes wrong during loading, or if the file format isn't recognized
     * @implNote By default, if loading of a sound file fails, this method will continue loading other files
     * and then throw the exception. If multiple sound files fail to load, their exceptions will get suppressed into one.
     * @see #loadSound(Path)
     */
    default void loadSounds(Path... paths) throws IOException {
        IOException ex = null;
        for (Path path : paths) {
            try {
                loadSound(path);
            } catch (IOException e) {
                if (ex == null) {
                    ex = e;
                } else {
                    ex.addSuppressed(e);
                }
            }
        }
        if (ex != null) {
            throw ex;
        }
    }

    /**
     * {@link Iterable} bulk version of {@link #loadSound(Path)}.
     * The sprite/stage assets are loaded automatically, so there's usually no need to call this method manually.
     *
     * @param paths the paths to sound files
     * @throws IOException if something goes wrong during loading, or if the file format isn't recognized
     * @implNote By default, if loading of a sound file fails, this method will continue loading other files
     * and then throw the exception. If multiple sound files fail to load, their exceptions will get suppressed into one.
     * @see #loadSound(Path)
     */
    default void loadSounds(Iterable<? extends Path> paths) throws IOException {
        IOException ex = null;
        for (Path path : paths) {
            try {
                loadSound(path);
            } catch (IOException e) {
                if (ex == null) {
                    ex = e;
                } else {
                    ex.addSuppressed(e);
                }
            }
        }
        if (ex != null) {
            throw ex;
        }
    }

    /**
     * Determines whether a sound is already loaded from file at the given path. This can be useful
     * to prevent unnecessary sound reloading.
     * This is always true for sprite/stage assets since they're loaded automatically.
     * @param path the file path
     * @return {@code true} if a sound from file at the given path is already loaded by this manager, {@code false}
     * otherwise.
     */
    boolean hasLoadedSound(Path path);

    /**
     * Creates a new sound instance from the loaded sound at the given path.
     * <p>This is ideal for short sounds like sound effects or UI feedback that should load quickly and play immediately.
     * <p>A sound must be loaded at the given path using {@link #loadSound(Path)} before calling this method. (For sprite/stage assets,
     * this is done automatically.)
     * <p><i>Note for Scratchers: "Static" sound instances are similar to how all sounds work in Scratch.
     * The sound is fully loaded into memory, so it starts playing instantly and can be played multiple times efficiently.</i>
     * <p><i>To play a sound just like it's done in Scratch (from a sprite's assets, one-shot), it's better
     * to use the {@code startSound(...)} methods of {@link Sprite}. They handle the sound instance's lifecycle automatically.</i>
     *
     * @param filePath the path to the (already loaded!) sound file
     * @return a {@link Pair} containing:
     * <ul>
     *     <li><b>Key:</b> The unique ID of the new sound instance</li>
     *     <li><b>Value:</b> The sound instance itself, ready to play</li>
     * </ul>
     * @throws IllegalArgumentException if no sound is loaded at the given path
     * @throws IllegalStateException    if this audio manager is closed
     */
    Pair<String, ? extends SoundInstance<?>> createStaticSoundInstance(Path filePath);

    /**
     * Creates a new "streaming" sound instance from the loaded sound at the given path.
     * <p>Streaming sound instances are dynamic; they don't store their data all at once but instead request chunks on demand.
     * This works well with long ambient music tracks, since they don't get loaded entirely immediately, which would cause lags.
     * <p>A sound must be loaded at the given path using {@link #loadSound(Path)} before calling this method. (For sprite/stage assets,
     * this is done automatically.)
     * <p><i>Note for Scratchers: This is different from how sounds work in Scratch. In Scratch, all sounds are loaded fully before playing.
     * Here, streaming allows very long sounds (like background music) to play without delay and with low memory usage.
     * Use this for tracks longer than ~30 seconds.</i>
     *
     * @param filePath the path to the (already loaded!) sound file
     * @param loop     whether the sound instance must loop
     * @return a {@link Pair} containing:
     * <ul>
     *     <li><b>Key:</b> The unique ID of the new sound instance</li>
     *     <li><b>Value:</b> The sound instance itself, ready to play</li>
     * </ul>
     * @throws IllegalArgumentException if no sound is loaded at the given path
     * @throws IllegalStateException    if this audio manager is closed
     */
    Pair<String, ? extends SoundInstance<?>> createStreamingSoundInstance(Path filePath, boolean loop);

    /**
     * Returns a sound source by the given ID, if any, otherwise returns {@code null}.
     *
     * @param id the ID
     * @return the respective sound source or {@code null}
     * @throws IllegalStateException if the audio manager is closed
     */
    SoundInstance<?> getSoundInstance(String id);

    /**
     * If a sound source with the given ID exists, stops, closes and removes it, otherwise does nothing.
     *
     * @param id the ID
     * @throws IllegalStateException if the audio manager is closed
     */
    void destroySoundInstance(String id);

    /**
     * Advances the audio manager by one tick. This method is called regularly from the audio loop, no
     * need to call in manually in your code.
     *
     * @throws IllegalStateException if the audio manager is closed
     */
    void tick();

    /**
     * Destroys this audio manager. The manager can not be used after call to this method.
     * Calling this method more than once does not have any effect.
     */
    @Override
    void close();
}
