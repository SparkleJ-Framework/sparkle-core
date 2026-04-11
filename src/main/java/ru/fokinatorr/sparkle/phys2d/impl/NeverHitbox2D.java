package ru.fokinatorr.sparkle.phys2d.impl;

import ru.fokinatorr.sparkle.phys2d.Hitbox2D;
import ru.fokinatorr.sparkle.phys2d.Point2D;

import java.awt.geom.Area;
import java.util.Collection;
import java.util.Optional;

/**
 * A 2D hitbox that covers no points. Useful for objects that are purely a visual (e.g. particles).
 */
public enum NeverHitbox2D implements Hitbox2D {
    INSTANCE;

    @Override
    public boolean contains(Point2D point) {
        return false;
    }

    @Override
    public boolean intersects(Hitbox2D other) {
        return false;
    }

    @Override
    public boolean contains(Hitbox2D other) {
        return false;
    }

    @Override
    public boolean isFinite() {
        return true;
    }

    @Override
    public Optional<Area> createArea() {
        return Optional.of(new Area());
    }

    @Override
    public Optional<Point2D> getCenter() {
        return Optional.empty();
    }

    @Override
    public Hitbox2D not() {
        return AlwaysHitbox2D.INSTANCE;
    }

    @Override
    public boolean equals(Hitbox2D other) {
        return other instanceof NeverHitbox2D
                || other instanceof AndHitbox2D and && and.optimize() instanceof NeverHitbox2D
                || other instanceof OrHitbox2D or && or.optimize() instanceof NeverHitbox2D;
    }
}
