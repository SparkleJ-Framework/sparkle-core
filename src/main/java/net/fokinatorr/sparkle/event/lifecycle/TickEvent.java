package net.fokinatorr.sparkle.event.lifecycle;

import lombok.*;
import net.fokinatorr.sparkle.event.AbstractCancellableEvent;
import net.fokinatorr.sparkle.internal.access.EventLifecycleAccess;
import net.fokinatorr.sparkle.internal.access.SharedSecrets;
import net.fokinatorr.sparkle.stage.Stage;

import static lombok.AccessLevel.NONE;

/**
 * This event is fired every stage loop tick, up to {@link Stage#getFPSLimit()} times per second.
 * <p>If one of this event instances gets cancelled, the loop will be stopped and a {@link StageStateChangeEvent.StopEvent} will be fired.
 * <p><i>Note for Scratchers: This event is similar to the "forever" block in Scratch, and you should use it instead of
 * {@code while (true) {...}} loops without {@code break} statements for code that must run every cycle.</i>
 */
@Value
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor(access = NONE)
@RequiredArgsConstructor
public class TickEvent extends AbstractCancellableEvent {

    static {
        SharedSecrets.setEventLifecycleAccess(new EventLifecycleAccess() {
            @Override
            public StageStateChangeEvent.StartEvent newStartEvent(Stage stage) {
                return new StageStateChangeEvent.StartEvent(stage);
            }

            @Override
            public StageStateChangeEvent.StopEvent newStopEvent(Stage stage) {
                return new StageStateChangeEvent.StopEvent(stage);
            }
        });
    }

    /**
     * The stage being ticked.
     */
    Stage stage;
    /**
     * The time between the current and the previous tick in milliseconds.
     */
    double deltaTime;
}
