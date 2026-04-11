package ru.fokinatorr.sparkle.phys2d.impl;

import ru.fokinatorr.sparkle.phys2d.Hitbox2D;
import ru.fokinatorr.sparkle.phys2d.Point2D;

import java.awt.geom.Area;
import java.util.Optional;

/**
 * A 2D hitbox that covers all points.
 * <p>IDK why anyone would use this, but it's here as an opposite to {@link NeverHitbox2D}.
 */
public enum AlwaysHitbox2D implements Hitbox2D {
    INSTANCE;

    @Override
    public boolean contains(Point2D point) {
        return true;
    }

    @Override
    public boolean intersects(Hitbox2D other) {
        return true;
    }

    @Override
    public boolean contains(Hitbox2D other) {
        return true;
    }

    @Override
    public boolean isFinite() {
        return false;
    }

    @Override
    public Optional<Area> createArea() {
        return Optional.empty();
    }

    @Override
    public Optional<Point2D> getCenter() {
        return Optional.empty();
    }

    @Override
    public Hitbox2D not() {
        return NeverHitbox2D.INSTANCE;
    }

    @Override
    public boolean equals(Hitbox2D other) {
        return other instanceof AlwaysHitbox2D
               || other instanceof AndHitbox2D and && and.optimize() instanceof AlwaysHitbox2D
               || other instanceof OrHitbox2D or && or.optimize() instanceof AlwaysHitbox2D;
    }
}
