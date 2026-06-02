package net.fokinatorr.sparkle.internal.access;

import net.fokinatorr.sparkle.assets.Assets;
import net.fokinatorr.sparkle.context.AppContext;
import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.stage.Stage;
import net.fokinatorr.sparkle.stage.StageCreator;

public interface StageAccess {

    /// The class in which this interface is implemented.
    Class<?> INIT = Stage.class;

    void setSuppressRedraw(Stage s, boolean suppress);

    boolean isSuppressRedraw(Stage s);

    Stage newStage(Assets assets, AppContext context);

    void setRenderContext(Stage stage, RenderingContext renderContext);

    default Stage newStage(StageCreator creator, AppContext context) {
        Stage stage = newStage(creator.getStageAssets(), context);
        creator.customize(stage);
        return stage;
    }
}
