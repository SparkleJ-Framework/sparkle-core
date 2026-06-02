package net.fokinatorr.sparkle.event.input;

import net.fokinatorr.sparkle.event.Event;
import net.fokinatorr.sparkle.stage.Stage;

/**
 * Base interface for events representing a user input (keyboard, mouse, etc.)
 */
public interface InputEvent extends Event {

    /**
     * Returns the stage on which the input was performed.
     * @return the target stage
     */
    Stage stage();
}
