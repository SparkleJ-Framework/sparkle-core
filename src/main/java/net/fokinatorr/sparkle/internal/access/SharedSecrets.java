package net.fokinatorr.sparkle.internal.access;

import lombok.SneakyThrows;
import lombok.experimental.UtilityClass;

import java.lang.invoke.MethodHandles;

/**
 * Similarly to Java's {@code jdk.internal.access.SharedSecrets}, this class is a repository of "shared secrets"
 * used to avoid reflection when calling package-private methods in bounds of this module.
 */
@UtilityClass
public class SharedSecrets {

    private final MethodHandles.Lookup lookup = MethodHandles.lookup();

    /**
     * Accesses package-private methods of {@link ru.fokinatorr.sparkle.stage.sprite} package.
     */
    private SpriteAccess spriteAccess;
    /**
     * Accesses package-private methods of {@link ru.fokinatorr.sparkle.stage} package.
     */
    private StageAccess stageAccess;
    /**
     * Accesses package-private methods of {@link ru.fokinatorr.sparkle.event.lifecycle} package.
     */
    private EventLifecycleAccess eventLifecycleAccess;


    @SneakyThrows(IllegalAccessException.class)
    public SpriteAccess getSpriteAccess() {
        if (spriteAccess == null) {
            lookup.ensureInitialized(SpriteAccess.INIT);
        }
        return spriteAccess;
    }

    public void setSpriteAccess(SpriteAccess spriteAccess) {
        if (SharedSecrets.spriteAccess != null) {
            throw new IllegalStateException("spriteAccess already initialized");
        }
        SharedSecrets.spriteAccess = spriteAccess;
    }

    @SneakyThrows(IllegalAccessException.class)
    public StageAccess getStageAccess() {
        if (stageAccess == null) {
            lookup.ensureInitialized(StageAccess.INIT);
        }
        return stageAccess;
    }

    public void setStageAccess(StageAccess stageAccess) {
        if (SharedSecrets.stageAccess != null) {
            throw new IllegalStateException("stageAccess already initialized");
        }
        SharedSecrets.stageAccess = stageAccess;
    }

    @SneakyThrows(IllegalAccessException.class)
    public EventLifecycleAccess getEventLifecycleAccess() {
        if (eventLifecycleAccess == null) {
            lookup.ensureInitialized(EventLifecycleAccess.INIT);
        }
        return eventLifecycleAccess;
    }

    public void setEventLifecycleAccess(EventLifecycleAccess eventLifecycleAccess) {
        if (SharedSecrets.eventLifecycleAccess != null) {
            throw new IllegalStateException("eventLifecycleAccess already initialized");
        }
        SharedSecrets.eventLifecycleAccess = eventLifecycleAccess;
    }
}
