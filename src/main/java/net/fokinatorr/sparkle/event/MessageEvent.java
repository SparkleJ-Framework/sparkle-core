package net.fokinatorr.sparkle.event;

import lombok.NonNull;

import java.util.Optional;

/**
 * This event is fired when a message is broadcasted (from user code).
 * <p><i>Note for Scratchers: This event is similar to "when I receive </i>[ v]<i>" event in Scratch.</i>
 *
 * @param messageId    the message's ID. Not necessary to be registered, unlike in Scratch.
 * @param receivedData an optional data of the message
 */
public record MessageEvent(
        @NonNull String messageId,
        @NonNull Optional<?> receivedData
) implements Event {

    /**
     * Creates a new {@code MessageEvent}. This is an alternate constructor which constructs an {@link Optional}
     * fron the given received data object.
     * @param messageId the message's ID
     * @param receivedData the received data; may be {@code null}
     * @throws NullPointerException if message ID is {@code null}
     */
    public MessageEvent(String messageId, Object receivedData) {
        this(messageId, Optional.ofNullable(receivedData));
    }

    /**
     * Creates a new {@code MessageEvent} without received data.
     * @param messageId the message ID
     * @throws NullPointerException if message ID is {@code null}
     */
    public MessageEvent(String messageId) {
        this(messageId, Optional.empty());
    }

    /**
     *
     * @return
     */
    public boolean hasReceivedData() {
        return receivedData.isPresent();
    }
}
