package net.fokinatorr.sparkle.phys2d.impl;

import net.fokinatorr.sparkle.phys2d.Hitbox2D;
import net.fokinatorr.sparkle.phys2d.Point2D;

import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.util.*;
import java.util.function.Predicate;

import static java.lang.Double.NEGATIVE_INFINITY;
import static java.lang.Double.POSITIVE_INFINITY;
import static net.fokinatorr.sparkle.phys2d.impl.OrHitbox2D.areaSize;

/**
 * An intersection of 2D hitboxes. This hitbox is finite only if at least one child hitbox is finite.
 *
 * @param children the child hitboxes
 */
public record AndHitbox2D(Collection<? extends Hitbox2D> children) implements Hitbox2D {

    private static final Predicate<Hitbox2D> IS_ALWAYS_HITBOX = child -> child instanceof AlwaysHitbox2D;
    private static final Set<Hitbox2D> ALWAYS_HITBOX_SET = Set.of(AlwaysHitbox2D.INSTANCE);

    /**
     * @throws NullPointerException if children is {@code null}
     */
    public AndHitbox2D {
        Objects.requireNonNull(children, "children");
    }

    /**
     * Array version of {@link #AndHitbox2D(Collection)}.
     *
     * @throws NullPointerException if children is {@code null}
     */
    public AndHitbox2D(Hitbox2D... children) {
        this(Set.of(Objects.requireNonNull(children, "children")));
    }

    /**
     * Returns an {@code AndHitbox2D} with same children as this one, but without those
     * that fully contain any other child (they're effectively redundant); if
     * there are no children, returns {@link NeverHitbox2D#INSTANCE}.
     *
     * @return an optimized version of this hitbox
     */
    public Hitbox2D optimize() {
        if (children.isEmpty() || children.contains(NeverHitbox2D.INSTANCE)) {
            return NeverHitbox2D.INSTANCE;
        } else if (children.stream().allMatch(IS_ALWAYS_HITBOX)) {
            return AlwaysHitbox2D.INSTANCE;
        }
        Collection<Hitbox2D> optChildren = optimizeChildren(children);
        if (optChildren.isEmpty() || optChildren.contains(NeverHitbox2D.INSTANCE)) {
            return NeverHitbox2D.INSTANCE;
        } else if (ALWAYS_HITBOX_SET.equals(optChildren)) {
            return AlwaysHitbox2D.INSTANCE;
        }
        return new AndHitbox2D(optChildren);
    }

    @Override
    public boolean intersects(Hitbox2D other) {
        return reduceChildrenAnd(children, child -> child.intersects(other), false);
    }

    @Override
    public boolean contains(Hitbox2D other) {
        return reduceChildrenAnd(children, child -> child.contains(other), false);
    }

    @Override
    public boolean contains(Point2D point) {
        return reduceChildrenAnd(children, child -> child.contains(point), false);
    }

    @Override
    public Optional<Area> createArea() {
        Area area = new Area();
        for (Hitbox2D child : children) {
            child.createArea().ifPresent(area::add);
        }
        return Optional.of(area);
    }

    @Override
    public Optional<Rectangle2D> getBounds() {
        if (children.isEmpty()) return Optional.empty();
        double minX = NEGATIVE_INFINITY, minY = NEGATIVE_INFINITY;
        double maxX = POSITIVE_INFINITY, maxY = POSITIVE_INFINITY;
        boolean infinite = true;
        for (Hitbox2D child : children) {
            Rectangle2D childBounds = child.getBounds().orElse(null);
            if (childBounds != null) {
                minX = Math.max(minX, childBounds.getMinX()); // rightmost left
                minY = Math.max(minY, childBounds.getMinY());
                maxX = Math.min(maxX, childBounds.getMaxX()); // leftmost right
                maxY = Math.min(maxY, childBounds.getMaxY());
                infinite = false;
            }
            // If child is infinite, just ignore it
        }
        if (infinite || maxX < minX || maxY < minY) {
            return Optional.empty();
        }
        return Optional.of(new Rectangle2D.Double(minX, minY, maxX - minX, maxY - minY));
    }

    @Override
    public boolean isFinite() {
        return OrHitbox2D.reduceChildrenOr(children, Hitbox2D::isFinite, true);
    }


    @Override
    public Hitbox2D not() {
        // !(!c1 && !c2 && ... && !cn)
        // can be replaced with
        // c1 || c2 || ... || cn
        List<Hitbox2D> newChildren = new ArrayList<>(children.size());
        for (Hitbox2D child : children) {
            if (child instanceof NotHitbox2D(Hitbox2D delegate)) {
                newChildren.add(delegate);
            } else {
                return Hitbox2D.super.not();
            }
        }
        return new OrHitbox2D(newChildren);
    }


    @Override
    public boolean equals(Hitbox2D other) {
        if (other instanceof AndHitbox2D(Collection<? extends Hitbox2D> thatChildren)) {
            Collection<Hitbox2D> optChildren = optimizeChildren(children);
            Collection<Hitbox2D> thatOptChildren = optimizeChildren(thatChildren);
            return optChildren.containsAll(thatOptChildren) && thatOptChildren.containsAll(optChildren);
        }
        return Hitbox2D.super.equals(other);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Hitbox2D hitbox && equals(hitbox);
    }

    /**
     * Applies the reduction operator to all children and returns {@code c1 && c2 && ... && cn}, where
     * {@code ci} is the result of the reduction operator applied on the {@code i}th child. If there are no children,
     * returns the given default value.
     *
     * @param children     the children
     * @param reduceOp     the reduction operator
     * @param defaultValue the value returned when {@code children} is empty
     * @return boolean values from applying the reduction operator to children merged with AND operation, or the default value if
     * {@code children} is empty
     */
    static boolean reduceChildrenAnd(Collection<? extends Hitbox2D> children, Predicate<? super Hitbox2D> reduceOp, boolean defaultValue) {
        if (children.isEmpty()) return defaultValue;
        boolean result = true;
        for (Hitbox2D child : children) {
            result = reduceOp.test(child);
            if (!result) break;
        }
        return result;
    }

    /**
     * Remove children that fully contain any other child. If there's a child that doesn't intersect any other child, return an empty collection.
     */
    private static Collection<Hitbox2D> optimizeChildren(Collection<? extends Hitbox2D> children) {
        if (children.stream().allMatch(IS_ALWAYS_HITBOX)) return ALWAYS_HITBOX_SET;

        List<Hitbox2D> list = new ArrayList<>(children);
        Set<Hitbox2D> toRemove = new HashSet<>(ALWAYS_HITBOX_SET);

        // Sort by approximate area size (larger first) to improve pruning
        list.sort((a, b) -> Double.compare(areaSize(b), areaSize(a)));

        for (int i = 0; i < list.size(); i++) {
            Hitbox2D outer = list.get(i);
            if (!toRemove.contains(outer)) {
                boolean intersectsWithAny = false;
                for (int j = i + 1; j < list.size(); j++) {
                    Hitbox2D inner = list.get(j);
                    if (!toRemove.contains(inner)) {
                        intersectsWithAny |= outer.intersects(inner);
                        if (outer.contains(inner)) {
                            toRemove.add(outer);
                            break;
                        } else if (inner.contains(outer)) {
                            toRemove.add(inner);
                        }
                    }
                }
                if (!intersectsWithAny) {
                    return Set.of();
                }
            }
        }

        list.removeAll(toRemove);
        return Set.copyOf(list);
    }
}
