package net.fokinatorr.sparkle.phys2d.impl;

import net.fokinatorr.sparkle.phys2d.Hitbox2D;
import net.fokinatorr.sparkle.phys2d.Point2D;

import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.util.Objects;
import java.util.Optional;

/**
 * A 2D hitbox matching the given shape's position and bounds. This hitbox is always finite, i.e.
 * {@link #isFinite()} called on an instance of this class always returns {@code true}.
 * @param shape the shape
 */
public record ShapeHitbox2D(Shape shape) implements Hitbox2D {

    /**
     * @throws NullPointerException if the shape is {@code null}
     */
    public ShapeHitbox2D {
        Objects.requireNonNull(shape, "shape");
    }

    @Override
    public boolean contains(Point2D point) {
        return shape.contains(point.x(), point.y());
    }

    @Override
    public Optional<Rectangle2D> getBounds() {
        return Optional.of(shape.getBounds2D());
    }

    @Override
    public Optional<Area> createArea() {
        return Optional.of(new Area(shape));
    }

    @Override
    public boolean isFinite() {
        return true;
    }

    @Override
    public boolean intersects(Hitbox2D other) {
        Optional<Area> thatAreaOpt = other.createArea();
        if (thatAreaOpt.isPresent()) {
            Area thisArea = new Area(this.shape);
            Area thatArea = thatAreaOpt.get();
            thisArea.intersect(thatArea);
            return !thisArea.isEmpty();
        } else {
            // fall back to conservative check
            return other.intersects(this);
        }
    }

    @Override
    public boolean contains(Hitbox2D other) {
        Optional<Area> thatAreaOpt = other.createArea();
        if (thatAreaOpt.isPresent()) {
            Area thisArea = new Area(this.shape);
            Area thatArea = thatAreaOpt.get();
            thatArea.subtract(thisArea);
            return thatArea.isEmpty(); // Nothing left outside
        } else {
            return false; // finite hitboxes can't contain infinite ones
        }
    }

    @Override
    public boolean equals(Hitbox2D other) {
        return other instanceof ShapeHitbox2D(Shape thatShape) && shape.equals(thatShape) || Hitbox2D.super.equals(other);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Hitbox2D hitbox && equals(hitbox);
    }

    /**
     * {@return the center point of the given shape}
     * @param shape the shape
     */
    private static Point2D getShapeCenter(Shape shape) {
        Rectangle2D bounds = shape.getBounds2D();
        return new Point2D(bounds.getCenterX(), bounds.getCenterY());
    }
}
