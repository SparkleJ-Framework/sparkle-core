package net.fokinatorr.sparkle.effect.graphics;

import net.fokinatorr.sparkle.effect.EffectMap;
import net.fokinatorr.sparkle.graphics.render.renderer.Renderable;

/**
 * An effect map that stores a {@link Renderable}'s graphic effects.
 */
public class GraphicEffectMap extends EffectMap<GraphicEffect> {
    /**
     * Creates a new empty {@code GraphicEffectMap} with all effect values set to respective default ones.
     */
    public GraphicEffectMap() {
        super(GraphicEffect.values());
    }

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public GraphicEffectMap copy() {
        GraphicEffectMap copy = new GraphicEffectMap();
        for (int i = 0; i < values.length(); i++) {
            copy.values.set(i, values.get(i));
        }
        return copy;
    }
}
