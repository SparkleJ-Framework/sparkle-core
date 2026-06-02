package net.fokinatorr.sparkle.stage.sprite;

import lombok.*;
import lombok.experimental.FieldDefaults;

/**
 * Holds data about a sprite's text bubble state.
 */
@Data
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Builder(toBuilder = true)
@With
public class BubbleState {
    /**
     * The text
     */
    @NonNull
    String text;
    /**
     * The type of the bubble
     *
     * @see BubbleType
     */
    @NonNull
    BubbleType type;
    /**
     * ID indicating the most recent usage of the bubble.
     * Used for comparison when determining whether to clear a bubble.
     * Can be {@code null}.
     */
    String usageId;

    /**
     * The limit of characters in text.
     */
    public static final int BUBBLE_TEXT_LIMIT = 330;

    /**
     * The default (empty) {@code BubbleState}, which represents no bubble at all.
     */
    public static BubbleState EMPTY = new BubbleState(
            "",
            BubbleType.SAY,
            null
    );

    /**
     * The type of text bubble.
     */
    public enum BubbleType {
        SAY,
        THINK
    }
}
