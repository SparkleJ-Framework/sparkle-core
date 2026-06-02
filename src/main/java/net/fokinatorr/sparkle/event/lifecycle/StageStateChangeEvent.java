package net.fokinatorr.sparkle.event.lifecycle;

import lombok.Value;
import net.fokinatorr.sparkle.event.Event;
import net.fokinatorr.sparkle.stage.Stage;

/**
 * Base interface for events that are fired when a stage's state is changed.
 */
public sealed interface StageStateChangeEvent extends Event
        permits StageStateChangeEvent.StartEvent,
        StageStateChangeEvent.StopEvent {

    /**
     * Returns the state which is set within a stage before this event is fired.
     *
     * @return the state
     */
    Stage.State getState();

    /**
     * Returns the stage whose state was changed.
     *
     * @return the stage
     */
    Stage getStage();

    /**
     * This event is fired when the start button is clicked.
     * <p><i>Note for Scratchers: This event is similar to "when green flag clicked" event in Scratch.</i>
     */
    @Value
    class StartEvent implements StageStateChangeEvent {
        Stage stage;

        /**
         * @param stage the stage on which the start button was clicked
         */
        StartEvent(Stage stage) {
            this.stage = stage;
        }

        /**
         * {@inheritDoc}
         *
         * @return {@inheritDoc}
         */
        @Override
        public Stage.State getState() {
            return Stage.State.RUNNING;
        }

        /**
         * {@inheritDoc}
         *
         * @return {@inheritDoc}
         */
        @Override
        public Stage getStage() {
            return stage;
        }

    }

    // There is no event for pause button; it just calls DebugUtils.debugSuspend()

    /**
     * This event is fired when the stop button is clicked, or the stage was closed.
     * <p>To intercept stage closing, use {@link CloseRequestedEvent}.
     */
    @Value
    class StopEvent implements StageStateChangeEvent {
        Stage stage;

        /**
         * @param stage the stage on which the stop button is clicked
         */
        StopEvent(Stage stage) {
            this.stage = stage;
        }

        /**
         * {@inheritDoc}
         *
         * @return {@inheritDoc}
         */
        @Override
        public Stage.State getState() {
            return Stage.State.STOPPING;
        }

        /**
         * {@inheritDoc}
         * @return {@inheritDoc}
         */
        @Override
        public Stage getStage() {
            return stage;
        }
    }
}
