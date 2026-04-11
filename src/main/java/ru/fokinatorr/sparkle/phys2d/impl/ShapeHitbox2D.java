package ru.fokinatorr.sparkle.phys2d.impl;

import ru.fokinatorr.sparkle.phys2d.Hitbox2D;
import ru.fokinatorr.sparkle.phys2d.Point2D;
import ru.fokinatorr.sparkle.util.Mth;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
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

    /**
     * Creates a {@code ShapeHitbox2D} with the given shape rotated by the given amount of degrees
     * @param shape the shape
     * @param directionInDegrees the rotation angle in degrees, relative to upper vertical axis (0 is facing upwards, 90 is no rotation). It will
     *                           be {@link Mth#wrapClamp(double, double, double) wrap-around clamped} between {@code -180} and {@code 180}.
     * @throws NullPointerException if the shape is {@code null}
     */
    public ShapeHitbox2D(Shape shape, double directionInDegrees) {
        Objects.requireNonNull(shape, "shape");
        directionInDegrees = Mth.wrapClamp(directionInDegrees, -180.0, 180.0);
        if (directionInDegrees != 90) {
            Point2D center = getShapeCenter(shape);
            shape = AffineTransform.getRotateInstance(
                    Math.toRadians(directionInDegrees), // angle
                    center.x(), // anchor x
                    center.y() // anchor y
            ).createTransformedShape(shape);
        }
        this(shape);
    }

    @Override
    public boolean contains(Point2D point) {
        return shape.contains(point.x(), point.y());
    }

    @Override
    public Optional<Point2D> getCenter() {
        return Optional.of(getShapeCenter(shape));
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
        if (other instanceof ShapeHitbox2D(Shape thatShape)) {
            return shape.equals(thatShape);
        }
        return Hitbox2D.super.equals(other);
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
