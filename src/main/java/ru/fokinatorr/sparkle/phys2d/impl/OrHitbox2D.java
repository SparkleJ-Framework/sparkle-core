package ru.fokinatorr.sparkle.phys2d.impl;

import ru.fokinatorr.sparkle.phys2d.Hitbox2D;
import ru.fokinatorr.sparkle.phys2d.Point2D;

import java.awt.geom.Area;
import java.util.*;
import java.util.List;
import java.util.function.Predicate;

/**
 * A union of 2D hitboxes. This hitbox is finite only if all child hitboxes are finite.
 *
 * @param children the child hitboxes
 */
public record OrHitbox2D(Collection<? extends Hitbox2D> children) implements Hitbox2D {

    private static final Predicate<Hitbox2D> IS_NEVER_HITBOX = child -> child instanceof NeverHitbox2D;
    private static final Set<Hitbox2D> NEVER_HITBOX_SET = Set.of(NeverHitbox2D.INSTANCE);

    /**
     * @throws NullPointerException if children is {@code null}
     */
    public OrHitbox2D {
        Objects.requireNonNull(children, "children");
    }

    /**
     * Array version of {@link #OrHitbox2D(Collection)}.
     * @throws NullPointerException if children is {@code null}
     */
    public OrHitbox2D(Hitbox2D... children) {
        this(Arrays.asList(Objects.requireNonNull(children, "children")));
    }

    /**
     * Returns an {@code OrHitbox2D} with same children as this one, but without those
     * that are fully contained by other children (they're effectively redundant); if 
     * there are no children, returns {@link NeverHitbox2D#INSTANCE}.
     * @return an optimized version of this hitbox
     */
    public Hitbox2D optimize() {
        if (children.isEmpty() || children.stream().allMatch(IS_NEVER_HITBOX)) {
            return NeverHitbox2D.INSTANCE;
        } else if (children.contains(AlwaysHitbox2D.INSTANCE)) {
            return AlwaysHitbox2D.INSTANCE;
        }
        Collection<? extends Hitbox2D> optChildren = optimizeChildren(children);
        if (optChildren.isEmpty() || NEVER_HITBOX_SET.equals(optChildren)) {
            return NeverHitbox2D.INSTANCE;
        } else if (optChildren.contains(AlwaysHitbox2D.INSTANCE)) {
            return AlwaysHitbox2D.INSTANCE;
        }
        return new OrHitbox2D(optChildren);
    }

    @Override
    public boolean intersects(Hitbox2D other) {
        return reduceChildrenOr(children, child -> child.intersects(other), false);
    }

    @Override
    public boolean contains(Hitbox2D other) {
        return reduceChildrenOr(children, child -> child.contains(other), false);
    }

    @Override
    public boolean contains(Point2D point) {
        return reduceChildrenOr(children, child -> child.contains(point), false);
    }

    @Override
    public Optional<Area> createArea() {
        Area area = new Area();
        for (Hitbox2D child : children) {
            Area addend = child.createArea().orElse(null);
            if (addend == null) return Optional.empty();
            area.add(addend);
        }
        return Optional.of(area);
    }

    @Override
    public Optional<Point2D> getCenter() {
        if (children.isEmpty()) return Optional.empty();
        double xSum = 0, ySum = 0;
        int childCount = children.size();
        for (Hitbox2D child : children) {
            Point2D childCenter = child.getCenter().orElse(null);
            if (childCenter == null) return Optional.empty();
            xSum += childCenter.x();
            ySum += childCenter.y();
        }
        return Optional.of(new Point2D(xSum / childCount, ySum / childCount));
    }

    @Override
    public boolean isFinite() {
        return AndHitbox2D.reduceChildrenAnd(children, Hitbox2D::isFinite, true);
    }

    @Override
    public Hitbox2D not() {
        // !c1 || !c2 || ... || !cn
        // can be replaced with
        // !(c1 && c2 && ... && cn)
        List<Hitbox2D> newChildren = new ArrayList<>(children.size());
        for (Hitbox2D child : children) {
            if (child instanceof NotHitbox2D(Hitbox2D delegate)) {
                newChildren.add(delegate);
            } else {
                return Hitbox2D.super.not();
            }
        }
        return new NotHitbox2D(new AndHitbox2D(newChildren));
    }


    @Override
    public boolean equals(Hitbox2D other) {
        if (other instanceof OrHitbox2D(Collection<? extends Hitbox2D> thatChildren)) {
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
     * Applies the reduction operator to all children and returns {@code c1 || c2 || ... || cn}, where
     * {@code ci} is the result of the reduction operator applied on the {@code i}th child. If there are no children,
     * returns the given default value.
     * @param children the children
     * @param reduceOp the reduction operator
     * @param defaultValue the value returned when {@code children} is empty
     * @return boolean values from applying the reduction operator to children merged with OR operation, or the default value if
     * {@code children} is empty
     */
    static boolean reduceChildrenOr(Collection<? extends Hitbox2D> children, Predicate<? super Hitbox2D> reduceOp, boolean defaultValue) {
        if (children.isEmpty()) return defaultValue;
        boolean result = false;
        for (Hitbox2D child : children) {
            result = reduceOp.test(child);
            if (result) break;
        }
        return result;
    }

    /**
     * Remove children that are fully contained by other children.
     * <p>Would be even better if this was invoked for each {@code OrHitbox2D} at compile time ^u^
     * sadly Collections are not compile-time constants :\
     */
    private static Collection<Hitbox2D> optimizeChildren(Collection<? extends Hitbox2D> children) {
        if (children.stream().allMatch(IS_NEVER_HITBOX)) return NEVER_HITBOX_SET;

        List<Hitbox2D> list = new ArrayList<>(children);
        Set<Hitbox2D> toRemove = new HashSet<>(NEVER_HITBOX_SET);

        // Sort by approximate area size (larger first) to improve pruning
        list.sort((a, b) -> Double.compare(areaSize(b), areaSize(a)));

        for (int i = 0; i < list.size(); i++) {
            Hitbox2D outer = list.get(i);
            if (!toRemove.contains(outer)) {
                for (int j = i + 1; j < list.size(); j++) {
                    Hitbox2D inner = list.get(j);
                    if (!toRemove.contains(inner)) {
                        if (outer.contains(inner)) {
                            toRemove.add(inner);
                        } else if (inner.contains(outer)) {
                            toRemove.add(outer);
                            break;
                        }
                    }
                }
            }
        }

        list.removeAll(toRemove);
        return Collections.unmodifiableList(list);
    }

    /**
     * Returns the area size of the given hitbox. Returns {@link Double#POSITIVE_INFINITY}
     * for infinite hitboxes.
     */
    static double areaSize(Hitbox2D hitbox) {
        return hitbox.createArea()
                .map(area -> area.getBounds2D().getWidth() * area.getBounds2D().getHeight())
                .orElse(Double.POSITIVE_INFINITY);
    }
}
