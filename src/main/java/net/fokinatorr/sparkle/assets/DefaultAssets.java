package net.fokinatorr.sparkle.assets;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntMaps;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;

import java.util.List;
import java.util.Objects;

import static net.fokinatorr.sparkle.util.Constants.ROOT;

/**
 * Default implementation of {@link Assets}.
 */
record DefaultAssets(
        List<NamedAsset> texturesByIndex,
        Object2IntMap<String> texturesIndexesByName,
        List<NamedAsset> soundsByIndex,
        Object2IntMap<String> soundsIndexesByName
) implements Assets {

    DefaultAssets {
        if (texturesByIndex.isEmpty()) {
            texturesByIndex = List.of(EMPTY_TEXTURE);
            texturesIndexesByName = Object2IntMaps.singleton(EMPTY_NAME, 0);
        }
    }

    static final String EMPTY_NAME = "default";
    static final NamedAsset EMPTY_TEXTURE = new NamedAsset(EMPTY_NAME, ROOT.resolve("assets/textures/empty.svg"));
    static final DefaultAssets EMPTY_ASSETS = new DefaultAssets(
            List.of(EMPTY_TEXTURE),
            Object2IntMaps.singleton(EMPTY_NAME, 0),
            List.of(),
            Object2IntMaps.emptyMap()
    );

    DefaultAssets(List<? extends NamedAsset> costumes, List<? extends NamedAsset> sounds) {
        Objects.requireNonNull(costumes, "Costumes list cannot be null");
        Objects.requireNonNull(sounds, "Sounds list cannot be null");
        this(costumes.isEmpty() ? List.of() : List.copyOf(costumes), mapNamesToIndexes(costumes),
                List.copyOf(sounds), mapNamesToIndexes(sounds));
    }

    private static Object2IntMap<String> mapNamesToIndexes(List<? extends NamedAsset> assets) {
        Object2IntMap<String> map = new Object2IntOpenHashMap<>(assets.size());
        map.defaultReturnValue(-1);
        for (int i = 0; i < assets.size(); i++) {
            NamedAsset asset = assets.get(i);
            if (map.put(asset.name(), i) >= 0) {
                throw new IllegalArgumentException("Duplicate asset name: " + asset.name());
            }
        }
        // Return immutable map
        return Object2IntMaps.unmodifiable(map);
    }
}
