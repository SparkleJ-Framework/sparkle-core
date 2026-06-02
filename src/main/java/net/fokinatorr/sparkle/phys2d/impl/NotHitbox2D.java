package net.fokinatorr.sparkle.phys2d.impl;

import net.fokinatorr.sparkle.phys2d.Hitbox2D;
import net.fokinatorr.sparkle.phys2d.Point2D;

import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.util.Objects;
import java.util.Optional;

/**
 * A negation of a 2D hitbox. Usually infinite; can be finite if the backing hitbox is a negation of a finite one.
 * @param delegate the hitbox to negate
 */
public record NotHitbox2D(Hitbox2D delegate) implements Hitbox2D {

    /**
     * @throws NullPointerException if delegate is {@code null}
     */
    public NotHitbox2D {
        Objects.requireNonNull(delegate, "delegate");
    }

    /**
     * Creates an optimized negation of the given hitbox. This method
     * is preferred to the {@link #NotHitbox2D constructor} if you don't need the hitbox
     * to be an instance of this class.
     * @param hitbox the hitbox to negate
     * @return a negated hitbox
     */
    public static Hitbox2D of(Hitbox2D hitbox) {
        return hitbox.not(); // Some classes override this method to potentially optimize negation
    }

    @Override
    public boolean contains(Point2D point) {
        return !delegate.contains(point);
    }

    @Override
    public boolean intersects(Hitbox2D other) {
        return !delegate.contains(other);
    }

    @Override
    public boolean contains(Hitbox2D other) {
        return !delegate.intersects(other);
    }

    @Override
    public boolean isFinite() {
        return delegate instanceof NotHitbox2D(Hitbox2D thatDelegate) && thatDelegate.isFinite();
    }

    @Override
    public Optional<Area> createArea() {
        return delegate instanceof NotHitbox2D(Hitbox2D thatDelegate)
                ? thatDelegate.createArea()
                : Optional.empty();
    }

    @Override
    public Optional<Rectangle2D> getBounds() {
        return delegate instanceof NotHitbox2D(Hitbox2D thatDelegate)
                ? thatDelegate.getBounds()
                : Optional.empty();
    }

    @Override
    public Hitbox2D not() {
        return delegate;
    }

    @Override
    public boolean equals(Hitbox2D other) {
        if (other instanceof NotHitbox2D(Hitbox2D thatDelegate)) {
            return delegate.equals(thatDelegate);
        }
        return Hitbox2D.super.equals(other);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Hitbox2D hitbox && equals(hitbox);
    }
}
