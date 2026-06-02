package net.fokinatorr.sparkle.phys2d.impl;

import net.fokinatorr.sparkle.phys2d.Hitbox2D;
import net.fokinatorr.sparkle.phys2d.Point2D;

import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Rectangle2D;
import java.util.Objects;
import java.util.Optional;

/**
 * A 2D hitbox transformed with an {@link AffineTransform} instance.
 * <p>Uses bounds to check containment and intersection first, which quickly catches most cases. The rest
 * cases and handled with actual hitbox transformation, which is more expensive.
 * @param delegate the original hitbox
 * @param transform the transform object
 */
public record TransformedHitbox2D(Hitbox2D delegate, AffineTransform transform) implements Hitbox2D {

    /**
     * @throws NullPointerException if any argument is {@code null}
     */
    public TransformedHitbox2D {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(transform, "transform");
    }

    @Override
    public boolean contains(Point2D point) {
        try {
            double[] flat = {point.x(), point.y()};
            transform.inverseTransform(flat, 0, flat, 0, 1);
            return delegate.contains(new Point2D(flat[0], flat[1]));
        } catch (NoninvertibleTransformException e) {
            // degenerate transform
            return false;
        }
    }

    @Override
    public boolean intersects(Hitbox2D other) {
        return intersects(delegate, transform, other);
    }

    @Override
    public boolean contains(Hitbox2D other) {
        return contains(delegate, transform, other);
    }

    @Override
    public boolean isFinite() {
        return delegate.isFinite();
    }

    @Override
    public Optional<Rectangle2D> getBounds() {
        return delegate.getBounds(transform);
    }

    @Override
    public Optional<Area> createArea() {
        return delegate.createArea(transform);
    }

    @Override
    public boolean equals(Hitbox2D other) {
        if (other instanceof TransformedHitbox2D(Hitbox2D thatDelegate, AffineTransform thatTransform)) {
            return delegate.equals(thatDelegate) && transform.equals(thatTransform);
        }
        return Hitbox2D.super.equals(other);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Hitbox2D hb && equals(hb);
    }

    @Override
    public Hitbox2D transform(AffineTransform affine) {
        if (affine.isIdentity()) return this;
        AffineTransform newTransform = (AffineTransform) transform.clone();
        newTransform.concatenate(affine);
        return new TransformedHitbox2D(delegate, newTransform); // don't stack TransformedHitbox2D instances
    }

    private static boolean intersects(Hitbox2D hb, AffineTransform tfm, Hitbox2D other) {
        // using boolean algebra notation
        if (AlwaysHitbox2D.INSTANCE.equals(hb)) {
            return true; // ⊤ ∩ hb ≡ ⊤
        } else if (NeverHitbox2D.INSTANCE.equals(hb)) {
            return false; // ⊥ ∩ hb ≡ ⊥
        } else if (hb instanceof NotHitbox2D(Hitbox2D negated)) {
            return !contains(negated, tfm, other); // (¬hb) ∩ other ≡ ¬(hb ⊇ other)
        } else {
            // hb is highly likely finite
            Optional<Rectangle2D> bounds = hb.getBounds(tfm);
            Optional<Rectangle2D> thatBounds = other.getBounds();
            // fast reject if bounds don't intersect
            if (bounds.isPresent() && thatBounds.isPresent() && !bounds.get().intersects(thatBounds.get())) {
                return false;
            }

            // hb ∩ ⊤ = ⊤ (anything intersects with always)
            // hb ∩ ⊥ = ⊥ (nothing intersects with never)
            // hb ∩ (¬other) = ¬(other ⊆ ¬hb) (symmetric complement property)
            if (AlwaysHitbox2D.INSTANCE.equals(other)) {
                return true; // other ∩ ⊤ ≡ ⊤
            } else if (NeverHitbox2D.INSTANCE.equals(other)) {
                return false; // other ∩ ⊥ ≡ ⊥
            } else if (other instanceof NotHitbox2D(Hitbox2D negated)) {
                try {
                    return !contains(negated, tfm.createInverse(), hb); // hb ∩ (¬other) ≡ ¬(other ⊆ ¬hb)
                } catch (NoninvertibleTransformException e) {
                    return false; // degenerate transform
                }
            } else {
                Area thisArea = hb.createArea(tfm).orElseThrow();
                Area thatArea = other.createArea().orElseThrow();
                thisArea.intersect(thatArea);
                return !thisArea.isEmpty();
            }
        }
    }

    private static boolean contains(Hitbox2D hb, AffineTransform tfm, Hitbox2D other) {
        if (AlwaysHitbox2D.INSTANCE.equals(hb)) {
            return true; // ⊤ ⊇ hb ≡ ⊤
        } else if (NeverHitbox2D.INSTANCE.equals(hb)) {
            return false; // ⊥ ⊇ hb ≡ ⊥
        } else if (hb instanceof NotHitbox2D(Hitbox2D negated)) {
            return !intersects(negated, tfm, other); // (¬hb) ⊇ other ≡ ¬(hb ∩ other)
        } else {
            // hb is highly likely finite
            Optional<Rectangle2D> bounds = hb.getBounds(tfm);
            Optional<Rectangle2D> thatBounds = other.getBounds();
            // fast reject with bounds and other is infinite (finite can't contain infinite):
            if (thatBounds.isEmpty() || bounds.isPresent() && !bounds.get().contains(thatBounds.get())) {
                return false;
            }
            Area thisArea = hb.createArea(tfm).orElseThrow();
            Area thatArea = other.createArea().orElseThrow();
            thatArea.subtract(thisArea);
            return thatArea.isEmpty();
        }
    }
}
