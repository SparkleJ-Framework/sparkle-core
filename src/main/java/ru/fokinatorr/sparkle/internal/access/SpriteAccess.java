package ru.fokinatorr.sparkle.internal.access;

import it.unimi.dsi.fastutil.Pair;
import ru.fokinatorr.sparkle.assets.Assets;
import ru.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import ru.fokinatorr.sparkle.effect.sounds.SoundEffectMap;
import ru.fokinatorr.sparkle.stage.RenderableID;
import ru.fokinatorr.sparkle.stage.Stage;
import ru.fokinatorr.sparkle.stage.sprite.Sprite;

public interface SpriteAccess {

    /// The class in which this interface is implemented.
    Class<?> INIT = Sprite.class;

    Pair<Stage, RenderableID.SpriteID> getParent(Sprite sprite);

    void attach(Sprite sprite, Stage toStage, String spriteId, int cloneId);

    void detach(Sprite sprite);

    Sprite newSprite(Assets assets, GraphicEffectMap graphicEffects, SoundEffectMap soundEffects);
}
