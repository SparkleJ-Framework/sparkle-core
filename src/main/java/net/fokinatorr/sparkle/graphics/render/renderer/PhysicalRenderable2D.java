package net.fokinatorr.sparkle.graphics.render.renderer;

import net.fokinatorr.sparkle.graphics.render.RenderingContext;
import net.fokinatorr.sparkle.phys.RotationMode;
import net.fokinatorr.sparkle.phys2d.Hitbox2D;
import net.fokinatorr.sparkle.phys2d.Physical2D;

import java.awt.geom.AffineTransform;

/**
 * A 2D renderable object with physical properties.
 */
public interface PhysicalRenderable2D extends Renderable2D, Physical2D {
    @Override
    default double getScreenX(RenderingContext ctx) {
        return (ctx.getStage().getWidth() - getPreferredCanvasSize(ctx).x()) / 2d + getX();
    }

    @Override
    default double getScreenY(RenderingContext ctx) {
        return (ctx.getStage().getHeight() - getPreferredCanvasSize(ctx).y()) / 2d - getY();
    }

    @Override
    default double getAnchorX(RenderingContext ctx) {
        return getPreferredCanvasSize(ctx).x() / 2;
    }

    @Override
    default double getAnchorY(RenderingContext ctx) {
        return getPreferredCanvasSize(ctx).y() / 2;
    }

    @Override
    default double getRotation(RenderingContext ctx) {
        return getRotationMode() == RotationMode.ALL_AROUND || getRotationMode() == RotationMode.LOOK_AT
                ? (getDirection() - 90) % 360
                : 0;
    }

    @Override
    default double getScreenScaleX(RenderingContext ctx) {
        double direction = getDirection() % 360;
        return getRotationMode() == RotationMode.LEFT_RIGHT && direction > 180
                ? getStretchX() / -100
                : getStretchX() / 100;
    }

    @Override
    default double getScreenScaleY(RenderingContext ctx) {
        double direction = getDirection() % 360;
        return (getRotationMode() == RotationMode.UP_DOWN && direction > 90 && direction < 270)
               || (getRotationMode() == RotationMode.LOOK_AT && direction > 180)
                ? getStretchY() / -100
                : getStretchY() / 100;
    }

    @Override
    default Hitbox2D getBounds(RenderingContext ctx) {
        AffineTransform at = new AffineTransform();
        at.translate(ctx.getStage().getWidth() / 2d, ctx.getStage().getHeight() / -2d);
        at.scale(1, -1);
        return getHitbox().transform(at);
    }
}
