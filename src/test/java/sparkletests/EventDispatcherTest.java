package sparkletests;

import lombok.EqualsAndHashCode;
import lombok.Value;
import lombok.experimental.ExtensionMethod;
import lombok.extern.slf4j.Slf4j;
import nl.altindag.log.LogCaptor;
import org.junit.jupiter.api.Test;
import net.fokinatorr.sparkle.event.AbstractCancellableEvent;
import net.fokinatorr.sparkle.event.CancellableEvent;
import net.fokinatorr.sparkle.event.Event;
import net.fokinatorr.sparkle.event.MessageEvent;
import net.fokinatorr.sparkle.event.annotation.EventListener;
import net.fokinatorr.sparkle.event.dispatcher.EventDispatcher;
import net.fokinatorr.sparkle.graphics.ARGB;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static net.fokinatorr.sparkle.util.WaitUtils.waitFor;

@Slf4j
@ExtensionMethod(ARGB.class)
public class EventDispatcherTest {

    @Test
    void test() throws Throwable {
        try (EventDispatcher eventDispatcher = EventDispatcher.newDefault()) {
            eventDispatcher.register(EventDispatcherTest.class);
            String[] strings = new String[]{"Hello", "World", "!"};
            try (LogCaptor logCaptor = LogCaptor.forClass(EventDispatcherTest.class)) {
                MessageEvent message1 = new MessageEvent("message1"); // no data
                MessageEvent message2 = new MessageEvent("message2", "Hello World!"); // has data
                MessageEvent message3 = new MessageEvent("message3", Arrays.toString(strings)); // string array data
                ExplodeUniverseEvent customEvent = new ExplodeUniverseEvent(120);
                eventDispatcher.fireEventAndWait(message1);
                eventDispatcher.fireEventAndWait(message2);
                eventDispatcher.fireEventAndWait(message3);
                eventDispatcher.fireEventAndWait(customEvent);
                // Handler priority order from highest to lowest:
                // -128 handleMessage2(MessageEvent)
                // 0    handleMessage(MessageEvent)
                // 0    handleEnd(ExplodeUniverseEvent)
                // 126  handleCancellableEvent(CancellableEvent)
                // 127  handleAnyEvent(Event)
                List<String> expectedLogs = List.of(
                        // message1
                        //  #handleMessage:
                        "Message with ID message1 received",
                        "No data received",
                        //  #handleAnyEvent:
                        "Event received: " + message1,
                        // message2
                        //  #handleMessage2:
                        "Received message2! This should be before \"Message with ID message2 received\"",
                        //  #handleMessage:
                        "Message with ID message2 received",
                        "Received data: Hello World!",
                        //  #handleAnyEvent:
                        "Event received: " + message2,
                        // message3
                        //  #handleMessage:
                        "Message with ID message3 received",
                        "Received data: " + Arrays.toString(strings),
                        //  #handleAnyEvent:
                        "Event received: " + message3,
                        // customEvent
                        //  #handleEnd:
                        "Universe exploding in 120 seconds",
                        "JK I cancelled it",
                        //  #handleCancellableEvent:
                        "Cancellable event received: " + customEvent + "; cancelled = true",
                        //  #handleAnyEvent:
                        "Event received: " + customEvent
                );
                List<String> actualLogs = logCaptor.getLogs();
                log.info("Expected logs: {}\nActual logs: {}", expectedLogs, actualLogs);
                assertEquals(expectedLogs, actualLogs);
            }
        }
    }

    @Value
    @EqualsAndHashCode(callSuper = false)
    private static class ExplodeUniverseEvent extends AbstractCancellableEvent {
        long inSeconds;
    }

    @EventListener
    private static void handleEnd(ExplodeUniverseEvent event) {
        log.info("Universe exploding in {} seconds", event.getInSeconds());
        waitFor(1000);
        event.cancel();
        log.info("JK I cancelled it");
    }

    @EventListener
    private static void handleMessage(MessageEvent e) {
        log.info("Message with ID {} received", e.messageId());
        e.receivedData().ifPresentOrElse(
                data -> log.info("Received data: {}", data),
                () -> log.info("No data received")
        );
    }

    @EventListener(priority = EventDispatcher.MAX_PRIORITY)
    private static void handleMessage2(MessageEvent e) {
        if (e.messageId().equals("message2")) {
            log.info("Received message2! This should be before \"Message with ID message2 received\"");
        }
    }

    @EventListener(priority = EventDispatcher.MIN_PRIORITY)
    private static Object handleAnyEvent(Event event) {
        log.info("Event received: {}", event);
        return "This value should be ignored";
    }

    @EventListener(priority = 126)
    private static void handleCancellableEvent(CancellableEvent event) {
        log.info("Cancellable event received: {}; cancelled = {}", event, event.isCancelled());
    }
}