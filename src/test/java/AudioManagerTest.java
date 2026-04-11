import it.unimi.dsi.fastutil.Pair;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.*;
import ru.fokinatorr.sparkle.audio.AudioManager;
import ru.fokinatorr.sparkle.audio.SoundInstance;
import ru.fokinatorr.sparkle.audio.impl.OpenALAudioManager;
import ru.fokinatorr.sparkle.audio.impl.StaticSoundSource;
import ru.fokinatorr.sparkle.audio.impl.StreamingSoundSource;
import ru.fokinatorr.sparkle.audio.impl.io.VorbisSoundDecoder;
import ru.fokinatorr.sparkle.audio.io.SoundDecoder;
import ru.fokinatorr.sparkle.context.AppContext;
import ru.fokinatorr.sparkle.context.DefaultAppContext;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static ru.fokinatorr.sparkle.util.WaitUtils.*;

@SuppressWarnings("resource")
@Slf4j
@Disabled("Temporary")
public class AudioManagerTest {


    static final Path
            BEEP = resource("beep.ogg"), // ~1 second, mostly silence
            BOOM = resource("boom.ogg"), // ~1 second
            NOCK_EM = resource("nock_em.ogg"); // 3:31

    static AppContext context;
    static OpenALAudioManager audioManager;
    static Thread audioThread;

    @Test
    void testState() {
        Pair<String, StaticSoundSource> beepInstance = audioManager.createStaticSoundInstance(BEEP);
        assertEquals(beepInstance.value(), audioManager.getSoundInstance(beepInstance.key()));
        assertEquals(SoundInstance.State.INITIAL, beepInstance.value().getState());

        beepInstance.value().play();
        assertEquals(SoundInstance.State.PLAYING, beepInstance.value().getState());
        log.warn("You must hear two beep sounds");

        waitUntil(() -> beepInstance.value().getState() == SoundInstance.State.STOPPED);
        log.warn("The sound must have ended now");
        waitFor(750); // enough to react to log

        audioManager.destroySoundInstance(beepInstance.key());
        assertNull(audioManager.getSoundInstance(beepInstance.key()));
    }

    @Test
    void testPauseResumeRewind() {
        Pair<String, StaticSoundSource> boomInstance = audioManager.createStaticSoundInstance(BOOM); // a bit longer than beep
        assertEquals(SoundInstance.State.INITIAL, boomInstance.value().getState());
        log.warn("You must hear the boom sound start, then a pause for about 1 second and the rest of the sound");
        waitFor(750);

        boomInstance.value().play();
        log.warn("The sound must have started playing");
        assertEquals(SoundInstance.State.PLAYING, boomInstance.value().getState());

        waitFor(500);
        boomInstance.value().pause();
        log.warn("The sound must have been paused");
        assertEquals(SoundInstance.State.PAUSED, boomInstance.value().getState());

        waitFor(1000);
        boomInstance.value().play();
        log.warn("The sound must have been resumed");
        assertEquals(SoundInstance.State.PLAYING, boomInstance.value().getState());

        waitUntil(() -> boomInstance.value().getState() == SoundInstance.State.STOPPED);
        log.warn("The sound must have ended");
        log.warn("The sound must now play again without pauses");
        waitFor(750);

        boomInstance.value().rewind();
        assertEquals(SoundInstance.State.INITIAL, boomInstance.value().getState());
        boomInstance.value().play();
        assertEquals(SoundInstance.State.PLAYING, boomInstance.value().getState());
        waitUntil(() -> boomInstance.value().getState() == SoundInstance.State.STOPPED);

        audioManager.destroySoundInstance(boomInstance.key());
        assertNull(audioManager.getSoundInstance(boomInstance.key()));
    }

    @Test
    void testStreamingAndEffectsAndStop() {
        Pair<String, StreamingSoundSource> musicInstance = audioManager.createStreamingSoundInstance(NOCK_EM, true);

        musicInstance.value().play();
        log.warn("Music must have started playing");

        waitFor(2000);
        musicInstance.value()
                .volume(50) // 50%
                .pitch(40); // 2 tones up
        log.warn("The music must have become quieter and faster");

        waitFor(2000);
        musicInstance.value()
                .volume(100)
                .pitch(-40)
                .pan(-100);
        log.warn("The music must have become normal volume, slower, and panned fully to left");

        waitFor(2000);
        musicInstance.value().pan(100);
        log.warn("The music must have become panned fully to right");

        waitFor(2000);
        musicInstance.value()
                .volume(0)
                .pitch(0)
                .pan(0);
        log.warn("The music must have stopped playing because of 0% volume");

        waitFor(2000);
        musicInstance.value().volume(100);
        log.warn("The music must have continued playing normally");

        waitFor(2000);
        musicInstance.value().stop();
        assertEquals(SoundInstance.State.STOPPED, musicInstance.value().getState());
        log.warn("The music must have stopped playing again");
        waitFor(750);

        audioManager.destroySoundInstance(musicInstance.key());
    }


    @BeforeAll
    static void init() {
            log.warn("------------ AUDIO TESTS ------------");
        log.warn("Please watch out for warn warn logs and make sure the tests pass");
        waitFor(750);

        context = new DefaultAppContext().register(SoundDecoder.class, VorbisSoundDecoder.INSTANCE);
        AtomicBoolean initDone = new AtomicBoolean();
        audioThread = Thread.ofPlatform() // not virtual to avoid context switch, which may cause invalid engine state
                .daemon()
                .name("sparkle-audio")
                .start(() -> {
                    log.info("Initializing the audio manager...");
                    try (var _ = audioManager = new OpenALAudioManager(context)) {
                        context.register(AudioManager.class, audioManager);
                        log.info("Loading sounds...");
                        assertDoesNotThrow(() -> audioManager.loadSounds(BEEP, BOOM, NOCK_EM), "Audio manager failed to load sounds");
                        initDone.set(true);
                        log.info("Done. Entering main loop...");
                        while (!Thread.interrupted()) {
                            audioManager.tick();
                            waitFor(1);
                        }
                        log.info("Requested interrupt; cleaning up...");
                    } catch (Throwable t) {
                        log.error("Exception in audio loop", t);
                        log.info("Cleaning up...");
                    } // implicit "finally"; try-with-resources closes the audio manager
                    log.info("Stopping...");
                });
        waitUntil(initDone::get);
    }

    @AfterAll
    static void destroy() throws Exception {
        audioThread.interrupt();
        audioThread.join();
        context.close();
        log.warn("------------- END AUDIO TESTS --------------");
    }

    /**
     * Get a file (relative to the test resources directory) as a {@link Path}.
     * @param path the relative location of the resource
     */
    private static Path resource(String path) {
        try {
            return Path.of(Objects.requireNonNull(AudioManagerTest.class.getResource("/" + path)).toURI());
        } catch (URISyntaxException e) {
            throw new RuntimeException(e);
        } catch (NullPointerException _) {
            throw new RuntimeException("Resource not found: " + path);
        }
    }
}
