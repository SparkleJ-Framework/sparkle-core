package net.fokinatorr.sparkle.phys2d;

import net.fokinatorr.sparkle.phys2d.impl.*;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.util.Optional;

/**
 * Represents a 2D hitbox used for collision and interaction detection.
 * <p>
 * A hitbox defines a region in 2D space that can:
 * <ul>
 *   <li>Check if a point is inside ({@link #contains(Point2D)})</li>
 *   <li>Detect overlap with another hitbox ({@link #intersects(Hitbox2D)})</li>
 * </ul>
 *
 * <h3>Design Notes</h3>
 * <ul>
 *   <li>Hitboxes may be infinite (e.g. {@link Hitbox2D#always()}) — always check {@link #isFinite()} when needed</li>
 *   <li>Bounds may not exist (e.g. infinite or complex shapes) — {@link #getBounds()} returns {@code Optional}</li>
 *   <li>Implementations should be immutable and thread-safe where possible</li>
 * </ul>
 *
 * @see #shape(Shape)
 * @see #or(Hitbox2D...)
 * @see #and(Hitbox2D...)
 * @see #not()
 * @see #never()
 * @see #always()
 */
public sealed interface Hitbox2D permits AlwaysHitbox2D, AndHitbox2D, NeverHitbox2D, NotHitbox2D, OrHitbox2D, ShapeHitbox2D, TransformedHitbox2D {

    /**
     * Checks whether the given point lies within this hitbox.
     *
     * @param point the point to test
     * @return whether the point is contained by this hitbox
     */
    boolean contains(Point2D point);

    /**
     * Checks whether this hitbox intersects with the given one.
     * <p>
     * Intersection is symmetric: {@code a.intersects(b) == b.intersects(a)}
     *
     * @param other the other hitbox, must not be null
     * @return whether the hitboxes overlap
     */
    boolean intersects(Hitbox2D other);

    /**
     * Checks whether this hitbox fully contains the given one.
     * <p>
     * Containment is not always symmetric, unlike {@link #intersects intersection}. It's symmetric
     * only for equal hitboxes; otherwise, it's asymmetric.
     * <p>
     * A finite hitbox can never contain an infinite one. If this hitbox and the given one are infinite,
     * this method checks for equality instead.
     *
     * @param other the other hitbox, must not be null
     * @return whether this hitbox fully contains the given one
     */
    boolean contains(Hitbox2D other);

    /**
     * Returns whether this hitbox and the given one cover exactly the same points.
     * <p>This method may return false negative results. False positives must not occur.
     * @param other the other hitbox
     * @return whether the two hitboxes are equivalent
     */
    default boolean equals(Hitbox2D other) {
        return this == other || (other != null && this.contains(other) && other.contains(this));
    }

    /**
     * Determines whether this hitbox represents a finite region.
     * <p>
     * Example: {@link Hitbox2D#always()} returns {@code false}, while a rectangle returns {@code true}.
     *
     * @return whether the hitbox is finite
     */
    boolean isFinite();

    /**
     * Returns a rectangle that completely encloses this hitbox, if any.
     * <p>
     * Typically returns empty for infinite hitboxes.
     *
     * @return the bounding box, or empty if undefined
     * @see #getBounds(AffineTransform)
     */
    Optional<Rectangle2D> getBounds();

    /**
     * Returns a rectangle that completely encloses this hitbox transformed using the provided {@link AffineTransform} instance.
     * @param affine the transform
     * @return the bounding box after transformation, or empty if undefined
     * @see #getBounds()
     */
    default Optional<Rectangle2D> getBounds(AffineTransform affine) {
        return getBounds()
                .map(affine::createTransformedShape)
                .map(Shape::getBounds2D);
    }

    /**
     * Creates an {@link Area} representing all points covered by this hitbox, if it's {@link #isFinite finite},
     * otherwise returns an empty optional.
     * @return a new area of this hitbox, if applicable
     * @see #createArea(AffineTransform)
     */
    Optional<Area> createArea();

    /**
     * Creates an {@link Area} representing all points covered by this hitbox and applies the given
     * {@link AffineTransform} instance to it.
     * @param affine the transform
     * @return a new area of this hitbox, if applicable
     * @see #createArea()
     */
    default Optional<Area> createArea(AffineTransform affine) {
        return createArea().map(area -> area.createTransformedArea(affine));
    }


    // Factory methods

    /**
     * Creates a 2D hitbox matching the given shape without rotating the shape.
     * @param shape the shape
     * @return a new 2D hitbox
     */
    static Hitbox2D shape(Shape shape) {
        return new ShapeHitbox2D(shape);
    }

    /**
     * Creates a 2D hitbox that is a union of the given hitboxes. The hitbox list is optimized
     * (all hitboxes that are fully contained by other hitboxes in the list are removed).
     * @param hitboxes the hitboxes
     * @return a new 2D hitbox
     * @see #or(boolean, Hitbox2D...)
     */
    static Hitbox2D or(Hitbox2D... hitboxes) {
        return or(true, hitboxes);
    }

    /**
     * Creates a 2D hitbox that is a union of the given hitboxes.
     * @param hitboxes the hitboxes
     * @param optimize whether to optimize the hitbox list (removes all hitboxes that are fully contained by other hitboxes in the list)
     * @return a new 2D hitbox
     */
    static Hitbox2D or(boolean optimize, Hitbox2D... hitboxes) {
        OrHitbox2D or = new OrHitbox2D(hitboxes);
        return optimize ? or.optimize() : or;
    }

    /**
     * Creates a 2D hitbox that is an intersection of the given hitboxes. The hitbox list is optimized
     * (all hitboxes that fully contain any other hitbox in the list are removed).
     * @param hitboxes the hitboxes
     * @return a new 2D hitbox
     * @see #and(boolean, Hitbox2D...)
     */
    static Hitbox2D and(Hitbox2D... hitboxes) {
        return and(true, hitboxes);
    }

    /**
     * Creates a 2D hitbox that is an intersection of the given hitboxes.
     * @param hitboxes the hitboxes
     * @param optimize whether to optimize the hitbox list (removes all hitboxes that fully contain any other hitbox in the list)
     * @return a new 2D hitbox
     */
    static Hitbox2D and(boolean optimize, Hitbox2D... hitboxes) {
        AndHitbox2D and = new AndHitbox2D(hitboxes);
        return optimize ? and.optimize() : and;
    }

    /**
     * Intersects this hitbox with the given one and returns the optimized intersection.
     * @param hb the hitbox to intersect with
     * @return a new 2D hitbox
     * @see #and(Hitbox2D...)
     */
    default Hitbox2D and(Hitbox2D hb) {
        return and(this, hb);
    }

    /**
     * Intersects this hitbox with the given one and returns the intersection.
     * @param optimize whether to optimize hitboxes
     * @param hb the hitbox to intersect with
     * @return a new 2D hitbox
     * @see #and(boolean, Hitbox2D...)
     */
    default Hitbox2D and(boolean optimize, Hitbox2D hb) {
        return and(optimize, this, hb);
    }

    /**
     * Unites this hitbox with the given one and returns the optimized union.
     * @param hb the hitbox to unite with
     * @return a new 2D hitbox
     * @see #or(Hitbox2D...)
     */
    default Hitbox2D or(Hitbox2D hb) {
        return or(this, hb);
    }

    /**
     * Unites this hitbox with the given one and returns the union.
     * @param optimize whether to optimize hitboxes
     * @param hb the hitbox to unite with
     * @return a new 2D hitbox
     * @see #or(boolean, Hitbox2D...)
     */
    default Hitbox2D or(boolean optimize, Hitbox2D hb) {
        return or(optimize, this, hb);
    }

    /**
     * Creates a 2D hitbox that covers every point except those covered by this hitbox. In other words,
     * returns a negation/complement of this hitbox.
     * @return a new 2D hitbox
     */
    default Hitbox2D not() {
        return new NotHitbox2D(this);
    }

    /**
     * Transforms this hitbox using the given {@link AffineTransform} instance.
     * @param affine the transform object
     * @return a new 2D hitbox
     */
    default Hitbox2D transform(AffineTransform affine) {
        return affine.isIdentity() ? this : new TransformedHitbox2D(this, affine);
    }

    /**
     * Returns a 2D hitbox that doesn't cover any points. Useful for purely visual objects, like particles, etc.
     * <p>It doesn't have a {@linkplain #getBounds bounding box} and {@linkplain #createArea returns} an empty {@link Area}.
     * @return an empty 2D hitbox
     */
    static Hitbox2D never() {
        return NeverHitbox2D.INSTANCE;
    }

    /**
     * Returns a 2D hitbox that covers all points.
     * <p>It doesn't have a {@linkplain #getBounds bounding box} or an {@link Area}.
     * @return an "all-points" 2D hitbox
     */
    static Hitbox2D always() {
        return AlwaysHitbox2D.INSTANCE;
    }
}