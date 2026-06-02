package net.fokinatorr.sparkle.stage;

import net.fokinatorr.sparkle.stage.sprite.Sprite;

/**
 * Represents an ID of a renderable object on a stage.
 *
 * @param <T> the type of the object
 */
public sealed interface RenderableID<T> permits
        RenderableID.SpriteID,
        RenderableID.OtherID {

    /**
     * Gets a renderable object from the given {@link Stage} by this ID.
     *
     * @param stage the stage to retrieve from
     * @return the object
     */
    T getFrom(Stage stage);

    /**
     * A sprite ID.
     *
     * @param spriteId the ID (usually the name)
     * @param cloneId  the clone ID (0 for main sprite)
     */
    record SpriteID(String spriteId, int cloneId) implements RenderableID<Sprite> {

        @Override
        public Sprite getFrom(Stage stage) {
            return stage.getSprite(spriteId, cloneId);
        }
    }

    /**
     * An arbitrary object ID.
     *
     * @param id the ID
     */
    record OtherID(String id) implements RenderableID<Object> {

        @Override
        public Object getFrom(Stage stage) {
            return stage.getRenderable(id);
        }
    }
}
