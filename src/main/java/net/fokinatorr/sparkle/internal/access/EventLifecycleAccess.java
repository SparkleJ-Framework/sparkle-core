package net.fokinatorr.sparkle.internal.access;

import net.fokinatorr.sparkle.event.lifecycle.StageStateChangeEvent;
import net.fokinatorr.sparkle.event.lifecycle.TickEvent;
import net.fokinatorr.sparkle.stage.Stage;

public interface EventLifecycleAccess {

    /// The class in which this interface is implemented.
    Class<?> INIT = TickEvent.class;

    StageStateChangeEvent.StartEvent newStartEvent(Stage stage);

    StageStateChangeEvent.StopEvent newStopEvent(Stage stage);
}
