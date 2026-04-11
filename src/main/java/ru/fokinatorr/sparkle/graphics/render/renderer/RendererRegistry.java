package ru.fokinatorr.sparkle.graphics.render.renderer;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import ru.fokinatorr.sparkle.util.GUID;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import static lombok.AccessLevel.PRIVATE;

/**
 * A registry that maps type -> renderer for that type or supertype.
 * <p>Also contains a separate class of renderers: debug renderers. They are disabled be default and can not be registered;
 * to enable them, use {@link #enableDebug()}.
 * <p>If both a regular and a debug renderer were found for the same type, the latter is used instead.
 *
 * @see Renderer
 */
@Slf4j
@FieldDefaults(makeFinal = true, level = PRIVATE)
public final class RendererRegistry {

    /**
     * The ID of this registry. Useful for debugging purposes to differentiate between registries.
     */
    @Getter
    String id = GUID.generate();
    Map<Class<?>, Renderer<?>> renderers = new Reference2ObjectOpenHashMap<>();
    Map<Class<?>, Renderer<?>> debugRenderers = new Reference2ObjectOpenHashMap<>();
    /**
     * Whether debug renderers are enabled and can be registered.
     */
    @NonFinal
    @Getter
    volatile boolean debugEnabled;


    // Registration methods

    /**
     * Registers a renderer for the given type.
     *
     * @param type     the type
     * @param renderer the renderer for that type or its subtypes
     * @param <T>      the type of the object
     * @return this registry, for chaining calls
     */
    public <T> RendererRegistry register(Class<T> type, Renderer<? extends T> renderer) {
        if (renderers.containsKey(type)) {
            log.warn(
                    "[RendererRegistry id={}] Replacing existing entry '{}' -> {} with {}",
                    id, type.getSimpleName(), renderers.get(type), renderer
            );
        }
        renderers.put(type, renderer);
        log.debug("[RendererRegistry id={}] Registered a renderer '{}' -> {}", id, type.getSimpleName(), renderer);
        return this;
    }

    /**
     * Registers a debug renderer for the given type.
     * <p>If debug renderers are disabled, calling this method does not have any effect.
     *
     * @param type     the type
     * @param renderer the debug renderer for that type or its subtypes
     * @param <T>      the type of the object
     * @return this registry, for chaining calls
     */
    public <T> RendererRegistry registerDebug(Class<T> type, Renderer<? extends T> renderer) {
        if (debugRenderers.containsKey(type)) {
            log.warn(
                    "[RendererRegistry id={}] Replacing existing debug entry '{}' -> {} with {}",
                    id, type.getSimpleName(), renderers.get(type), renderer
            );
        }
        if (debugEnabled) {
            debugRenderers.put(type, renderer);
            log.debug("[RendererRegistry id={}] Registered a debug renderer '{}' -> {}", id, type.getSimpleName(), renderer);
        } else {
            log.warn(
                    "[RendererRegistry id={}] Ignoring debug renderer registration '{}' -> {}; debug renderers are disabled",
                    id, type.getSimpleName(), renderer
            );
        }
        return this;
    }

    /**
     * Enables registering and using debug renderers in addition to regular ones. This can't be reversed.
     * @return this registry, for chaining calls
     */
    public RendererRegistry enableDebug() {
        debugEnabled = true;
        log.debug("[RendererRegistry id={}] Debug renderers enabled", id);
        return this;
    }

    // Retrieval methods

    /**
     * Returns a renderer suitable for rendering instances of the given type or its supertype.
     * <p>If debug renderers are enabled and both a regular and a debug one were found for the given type, the latter is used instead.
     * @param type the type
     * @return the appropriate renderer, if any
     * @throws NullPointerException if no renderers were found for the given type
     * @param <T> the type of the object
     */
    public <T> Renderer<T> get(Class<T> type) {
        Renderer<T> renderer = null;
        if (debugEnabled) {
            renderer = find(debugRenderers, type);
        }
        if (renderer == null) {
            renderer = find(renderers, type);
        }

        if (renderer != null) {
            log.trace("[RendererRegistry id={}] Resolved '{}' -> {}", id, type.getSimpleName(), renderer);
            return renderer;
        } else {
            log.error(
                    "[RendererRegistry id={}] No renderers found for type '{}'. Debug renderers are {}",
                    id, type.getSimpleName(), debugEnabled ? "enabled" : "disabled"
            );
            throw new NullPointerException("No renderers found for type " + type);
        }
    }

    // Factory methods

    /**
     * Creates a renderer registry with default renderers pre-registered. This registry
     * has debug renderers disabled.
     * @return a new defaulted registry
     */
    public static RendererRegistry withDefaults() {
        return new RendererRegistry()
                .register(Renderable.class, new Renderer.ForRenderable<>())
                .register(Renderable2D.class, new Renderer.ForRenderable2D<>());
    }

    // Private implementation

    /**
     * Finds the first renderer registered for any supertype or implemented interface of {@code type}.
     * Performs breadth-first search through the type hierarchy to ensure the closest matches win.
     *
     * @param m the map of type -> renderer
     * @param type the queried type
     * @param <T> the object type
     * @return the best matching renderer, or {@code null} if none found
     */
    @SuppressWarnings("unchecked")
    private static <T> Renderer<T> find(Map<Class<?>, Renderer<?>> m, Class<T> type) {
        if (type == null) return null;

        // Use a queue or stack to avoid deep recursion
        Queue<Class<?>> queue = new LinkedList<>();
        Set<Class<?>> visited = new HashSet<>();

        visited.add(type);
        queue.offer(type);

        while (!queue.isEmpty()) {
            Class<?> current = queue.poll();

            // Check direct match
            Renderer<?> renderer = m.get(current);
            if (renderer != null) {
                return (Renderer<T>) renderer;
            }

            // Add interfaces
            for (Class<?> iface : current.getInterfaces()) {
                if (visited.add(iface)) {
                    queue.offer(iface);
                }
            }

            // Add superclass
            Class<?> superClass = current.getSuperclass();
            if (superClass != null && visited.add(superClass)) {
                queue.offer(superClass);
            }
        }

        return null;
    }
}
