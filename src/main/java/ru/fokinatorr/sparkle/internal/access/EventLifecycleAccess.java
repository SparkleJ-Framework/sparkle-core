package ru.fokinatorr.sparkle.internal.access;

import ru.fokinatorr.sparkle.event.AbstractCancellableEvent;
import ru.fokinatorr.sparkle.event.lifecycle.StageStateChangeEvent;
import ru.fokinatorr.sparkle.event.lifecycle.TickEvent;
import ru.fokinatorr.sparkle.stage.Stage;

public interface EventLifecycleAccess {

    /// The class in which this interface is implemented.
    Class<?> INIT = TickEvent.class;

    StageStateChangeEvent.StartEvent newStartEvent(Stage stage);

    StageStateChangeEvent.StopEvent newStopEvent(Stage stage);
}
