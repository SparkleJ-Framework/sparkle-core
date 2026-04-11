package ru.fokinatorr.sparkle.phys2d.impl;

import ru.fokinatorr.sparkle.effect.graphics.GraphicEffectMap;
import ru.fokinatorr.sparkle.graphics.ARGB;
import ru.fokinatorr.sparkle.graphics.render.RenderCanvas;
import ru.fokinatorr.sparkle.graphics.render.renderer.Renderable2D;
import ru.fokinatorr.sparkle.phys2d.Hitbox2D;
import ru.fokinatorr.sparkle.phys2d.Point2D;

import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.util.Optional;

/**
 * A decorator 2D hitbox that is also renderable. Useful for debugging/cheat menu mods.
 *
 * @param delegate     the hitbox to render
 * @param outlineColor the outline color of the hitbox's area in ARGB format
 * @param fillColor    the fill color of the hitbox's area in ARGB format
 * @see ARGB
 */
public record RenderableHitbox2D(
        Hitbox2D delegate,
        int outlineColor,
        int fillColor
) implements Renderable2D, Hitbox2D {
    // @formatter:off
    // Renderable properties
    // Most of them are stored in the hitbox itself, so don't apply external movement, rotation, or stretching.
    @Override public double           getX()              { return 0;                      }
    @Override public double           getY()              { return 0;                      }
    @Override public double           getDirection()      { return 90;                     }
    @Override public double           getStretchX()       { return 100;                    }
    @Override public double           getStretchY()       { return 100;                    }
    @Override public Hitbox2D         getHitbox()         { return delegate;               } // return the delegate instead of this for smaller stack size
    // maybe add customization for these two?
    @Override public boolean          isVisible()         { return true;                   }
    @Override public GraphicEffectMap getGraphicEffects() { return new GraphicEffectMap(); }
    // @formatter:on


    @Override
    public void render(RenderCanvas canvas) {
        switch (delegate) {
            case ShapeHitbox2D hb -> fillShape(hb.shape(), canvas);
            case AlwaysHitbox2D _ -> {
                canvas.save();
                canvas.setStrokeARGB(fillColor);
                canvas.setFillARGB(fillColor);
                canvas.fillRect(Point2D.ZERO, canvas.getDimensions());
                canvas.restore();
            }
            case NeverHitbox2D _ -> {
            }
            case RenderableHitbox2D hb -> hb.render(canvas);
            case NotHitbox2D hb -> hb.createArea().ifPresentOrElse(
                    area -> fillShape(area, canvas),
                    () -> hb.delegate().createArea().ifPresent(area -> {
                        // NotHitbox's delegate is usually finite
                        Point2D dimensions = canvas.getDimensions();
                        Area negated = new Area(new Rectangle2D.Double(0, 0, dimensions.x(), dimensions.y()));
                        negated.subtract(area);
                        fillShape(negated, canvas);
                    })
            );
            default -> delegate.createArea().ifPresent(area -> fillShape(area, canvas));
        }
    }

    // @formatter:off
    // Hitbox API
    @Override public boolean           contains(Point2D point)    { return delegate.contains(point);   }
    @Override public boolean           intersects(Hitbox2D other) { return delegate.intersects(other); }
    @Override public boolean           contains(Hitbox2D other)   { return delegate.contains(other);   }
    @Override public boolean           equals(Hitbox2D other)     { return delegate.equals(other);     }
    @Override public boolean           isFinite()                 { return delegate.isFinite();        }
    @Override public Optional<Area>    createArea()               { return delegate.createArea();      }
    @Override public Optional<Point2D> getCenter()                { return delegate.getCenter();       }
    // @formatter:on

    @Override
    public Hitbox2D not() {
        // Special handling here to allow chained calls
        return new RenderableHitbox2D(
                delegate.not(),
                outlineColor,
                fillColor
        );
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof RenderableHitbox2D(Hitbox2D thatDelegate, int thatOutline, int thatFill)
               && delegate.equals(thatDelegate) && outlineColor == thatOutline && fillColor == thatFill;
    }

    @Override
    public Renderable2D asRenderable(int outlineColor, int fillColor) {
        // Don't do double decoration, but allow changing colors
        return new RenderableHitbox2D(
                delegate,
                outlineColor,
                fillColor
        );
    }

    private void fillShape(Shape shape, RenderCanvas canvas) {
        canvas.save();
        canvas.setStrokeARGB(outlineColor);
        canvas.setFillARGB(fillColor);
        canvas.fillShape(shape);
        canvas.restore();
    }
}
