package net.fokinatorr.sparkle.event;

import lombok.EqualsAndHashCode;
import lombok.NonNull;
import lombok.Value;
import lombok.experimental.NonFinal;
import net.fokinatorr.sparkle.stage.Stage;

import java.util.Objects;

/**
 * Interface for events that indicate a stage's backdrop change.
 * <p><i>Note for Scratchers: This event is similar to "when backdrop switches to </i>[ v]<i>" event in Scratch.</i>
 */
public sealed interface BackdropChangeEvent extends Event
        permits BackdropChangeEvent.Before,
        BackdropChangeEvent.After {

    /**
     * {@return the stage whose backdrop is changed}
     */
    Stage stage();

    /**
     * {@return the old backdrop ID}
     */
    int oldBackdropId();

    /**
     * {@return the new backdrop ID}
     */
    int newBackdropId();

    /**
     * This event is fired before a backdrop is changed.
     */
    @Value
    @EqualsAndHashCode(callSuper = false)
    class Before extends AbstractCancellableEvent implements BackdropChangeEvent {
        @NonNull
        Stage stage;
        int oldBackdropId;
        @NonFinal
        int newBackdropId;

        /**
         * {@inheritDoc}
         * @return {@inheritDoc}
         */
        @Override
        public Stage stage() {
            return stage;
        }

        /**
         * {@inheritDoc}
         *
         * @return {@inheritDoc}
         */
        @Override
        public int oldBackdropId() {
            return oldBackdropId;
        }

        /**
         * {@inheritDoc}
         *
         * @return {@inheritDoc}
         */
        @Override
        public int newBackdropId() {
            return newBackdropId;
        }

        /**
         * Sets the new backdrop ID.
         *
         * @param newBackdropId the new backdrop ID
         * @throws IndexOutOfBoundsException if there is no such backdrop ID
         */
        public void setNewBackdropId(int newBackdropId) {
            Objects.checkIndex(newBackdropId, stage.getAssets().texturesByIndex().size());
            this.newBackdropId = newBackdropId;
        }

        /**
         * {@return a string representation of this event}
         */
        @Override
        public String toString() {
            return "BackdropChangeEvent.Before{" +
                    "stage=" + stage + ", " +
                    "oldCostumeId=" + oldBackdropId + ", " +
                    "newCostumeId=" + newBackdropId + '}';
        }

    }

    /**
     * This event is fired after a backdrop was changed.
     *
     * @param stage the stage whose backdrop was changed
     * @param oldBackdropId the old backdrop ID
     * @param newBackdropId the new backdrop ID
     */
    record After(
            @NonNull Stage stage,
            int oldBackdropId,
            int newBackdropId
    ) implements BackdropChangeEvent {
        /**
         * {@return a string representation of this event}
         */
        @Override
        @NonNull
        public String toString() {
            return "BackdropChangeEvent.After{" +
                    "stage=" + stage +
                    ", oldCostumeId=" + oldBackdropId +
                    ", newCostumeId=" + newBackdropId +
                    '}';
        }
    }
}
