package net.fokinatorr.sparkle.internal.access;

import it.unimi.dsi.fastutil.Pair;
import net.fokinatorr.sparkle.stage.RenderableID;
import net.fokinatorr.sparkle.stage.Stage;
import net.fokinatorr.sparkle.stage.sprite.Sprite;

public interface SpriteAccess {

    /// The class in which this interface is implemented.
    Class<?> INIT = Sprite.class;

    Pair<Stage, RenderableID.SpriteID> getParent(Sprite sprite);

    void attach(Sprite sprite, Stage toStage, String spriteId, int cloneId);

    void onRenderContextInitialized(Sprite sprite);

    void detach(Sprite sprite);
}
