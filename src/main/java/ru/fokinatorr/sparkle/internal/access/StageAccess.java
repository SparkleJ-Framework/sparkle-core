package ru.fokinatorr.sparkle.internal.access;

import org.checkerframework.checker.units.qual.Current;
import ru.fokinatorr.sparkle.assets.Assets;
import ru.fokinatorr.sparkle.context.AppContext;
import ru.fokinatorr.sparkle.graphics.image.Image;
import ru.fokinatorr.sparkle.stage.Stage;
import ru.fokinatorr.sparkle.stage.StageCreator;

public interface StageAccess {

    /// The class in which this interface is implemented.
    Class<?> INIT = Stage.class;

    void setSuppressRedraw(Stage s, boolean suppress);

    boolean isSuppressRedraw(Stage s);

    Stage newStage(Assets assets, AppContext context);

    AppContext getContext(Stage stage);

    default Stage newStage(StageCreator creator, AppContext context) {
        Stage stage = newStage(creator.getStageAssets(), context);
        creator.customize(stage);
        return stage;
    }
}
