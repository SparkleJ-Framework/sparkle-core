package net.fokinatorr.sparkle.assets;

import it.unimi.dsi.fastutil.objects.Object2IntFunction;
import net.fokinatorr.sparkle.util.Constants;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import static java.util.function.Predicate.not;

/**
 * A set of assets (textures and sounds) with names. Can be queried by name and index.
 * <p><i>Note for Scratchers: The indexes, unlike in Scratch, are starting from {@code 0} and <b>NOT</b> {@code 1}.
 * Also, this interface is used both by stages and sprites, so the respective asset names (<b>costumes</b>
 * for sprites, <b>backdrops</b> for stages) are unified under the term "textures".</i>
 * @see Constants#ROOT
 */
public interface Assets {

    /**
     * Returns an immutable list of textures.
     *
     * @return textures to query by index
     */
    List<NamedAsset> texturesByIndex();

    /**
     * Returns a function that maps texture names to texture indexes,
     * and returns value less than {@code 0} for absent names.
     * @return indexes to query by name
     */
    Object2IntFunction<String> texturesIndexesByName();

    /**
     * Returns an immutable list of sounds.
     *
     * @return sounds to query by index
     */
    List<NamedAsset> soundsByIndex();

    /**
     * Returns a function that maps sound names to sound indexes,
     * and returns value less than {@code 0} for absent names.
     * @return sound indexes to query by name
     */
    Object2IntFunction<String> soundsIndexesByName();

    /**
     * An asset pointer with a name.
     *
     * @param name     the asset name
     * @param location the location of the asset
     */
    record NamedAsset(String name, Path location) {}

    /**
     * Creates and returns a {@code Assets} instance with contents of the given lists.
     *
     * @param textures the texture list
     * @param sounds   the sound list
     * @return a new {@code Assets}
     * @throws NullPointerException     if one of the elements is {@code null}
     * @throws IllegalArgumentException if there was a duplicate texture/sound name
     */
    static Assets fromLoaded(List<? extends NamedAsset> textures, List<? extends NamedAsset> sounds) {
        return new DefaultAssets(textures, sounds);
    }

    /**
     * Creates and returns a {@code Assets} instance with resolved assets from the given textures and sounds directories.
     * The name of each asset will be the same as the file name, but without the last filename extension.
     * <p>Note: files will only be read directly from the given directories, not recursively. The order of assets will be undefined.
     * <p><i>Special handling for empty textures' directory: there will be only one empty SVG texture.</i>
     *
     * @param texturesDir path to the textures directory
     * @param soundsDir   path to the sounds directory
     * @return a new resolved {@code Assets}
     * @throws IllegalArgumentException if one of the given paths does not locate a directory
     * @throws NullPointerException if one of the paths is {@code null}
     * @throws UncheckedIOException if one of the directories could not be opened
     */
    static Assets resolve(Path texturesDir, Path soundsDir) {
        checkIfDirectory(Objects.requireNonNull(texturesDir, "textures path"));
        checkIfDirectory(Objects.requireNonNull(soundsDir, "sounds path"));
        List<NamedAsset> texturesList, soundsList;
        try (Stream<Path> textures = Files.list(texturesDir);
             Stream<Path> sounds = Files.list(soundsDir)) {
            texturesList = createAssets(textures);
            soundsList = createAssets(sounds);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return fromLoaded(texturesList, soundsList);
    }

    /**
     * Returns an empty assets instance (one empty texture named {@code default} and no sounds).
     * @return empty assets
     */
    static Assets empty() {
        return DefaultAssets.EMPTY_ASSETS;
    }

    private static void checkIfDirectory(Path path) {
        if (!Files.isDirectory(path)) {
            throw new IllegalArgumentException("Not a directory: " + path.normalize());
        }
    }

    private static List<NamedAsset> createAssets(Stream<Path> fromPaths) {
        return fromPaths.filter(not(Files::isDirectory))
                .map(path -> {
                    String fileName = path.getFileName().toString();
                    int lastDotIndex = fileName.lastIndexOf('.');
                    String name = lastDotIndex > 0
                            ? fileName.substring(0, lastDotIndex)
                            : fileName; // no extension
                    return new NamedAsset(name, path);
                })
                .toList();
    }
}
