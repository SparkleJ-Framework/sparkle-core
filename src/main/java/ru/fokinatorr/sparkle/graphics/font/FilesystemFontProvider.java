package ru.fokinatorr.sparkle.graphics.font;

import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.objects.ObjectReferenceImmutablePair;
import lombok.NonNull;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.util.function.Predicate.not;
import static lombok.AccessLevel.PRIVATE;

/**
 * A font provider that loads fonts from a base directory, using this format for locating TTF files:
 * <pre>{@code <base_dir>/<family>/<posture>/<weight>.ttf}</pre>
 * where:
 * <ul>
 *     <li>
 *         <tt>&lt;base_dir&gt;</tt> is the base directory path provided in the constructor;
 *     </li>
 *     <li>
 *         <tt>&lt;family&gt;</tt> is the font family name as-is (without replacing spaces or changing case);
 *     </li>
 *     <li>
 *         <tt>&lt;posture&gt;</tt> is the font's desired posture in lowercase;
 *     </li>
 *     <li>
 *         <tt>&lt;weight&gt;</tt> is the font's desired weight in lowercase.
 *     </li>
 * </ul>
 */
@Slf4j
@FieldDefaults(level = PRIVATE)
public class FilesystemFontProvider implements FontProvider {
    @NonNull
    final Path baseDir;
    @NonNull
    final String fallbackFamily;
    final Map<FontParams, Path> cache = new HashMap<>();

    Set<String> availableFamilies;
    final Map<String, Set<FontPosture>> availablePostures = new HashMap<>();
    final Map<Pair<String, FontPosture>, Set<FontWeight>> availableWeights = new HashMap<>();

    /**
     * Creates a new filesystem font provider.
     * @param baseDir the base directory to locate fonts in
     * @param fallbackFamily the fallback font family, if one cannot be found (must exist in available families)
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if the base path does not exist or does not represent a directory
     */
    public FilesystemFontProvider(@NonNull Path baseDir, @NonNull String fallbackFamily) {
        this.baseDir = Objects.requireNonNull(baseDir, "base directory");
        this.fallbackFamily = Objects.requireNonNull(fallbackFamily, "fallback family");
        if (!Files.exists(baseDir)) {
            throw new IllegalArgumentException("Path does not exist: " + baseDir);
        }
        if (!Files.isDirectory(baseDir)) {
            throw new IllegalArgumentException("Not a directory: " + baseDir);
        }
    }

    @Override
    public Path getTTF(String family, FontWeight weight, FontPosture posture) {
        return cache.computeIfAbsent(new FontParams(family, weight, posture), params -> {
            Set<String> families = availableFamilies();
            if (families.isEmpty()) {
                throw new IllegalArgumentException("No font families found in " + baseDir);
            }

            String actualFamily = family;
            if (!families.contains(actualFamily)) actualFamily = fallbackFamily;
            if (!families.contains(actualFamily)) {
                throw new IllegalArgumentException("Fallback family doesn't exist: '" + fallbackFamily + "' in " + baseDir);
            }

            Set<FontPosture> postures = availablePostures(actualFamily);
            if (postures.isEmpty()) {
                throw new IllegalArgumentException("No font postures available for family: '" + actualFamily + "' in " + baseDir);
            }
            FontPosture actualPosture = posture;
            if (!postures.contains(actualPosture)) actualPosture = postures.iterator().next(); // If more postures appear later, choose a closer one

            Set<FontWeight> weights = availableWeights(actualFamily, actualPosture);
            if (weights.isEmpty()) {
                throw new IllegalArgumentException("No font weights available for family: '" + actualFamily + "' in " + baseDir);
            }

            FontWeight actualWeight = weight;
            if (!weights.contains(actualWeight)) actualWeight = actualWeight.closestOf(weights);

            Path ttfPath = baseDir.resolve(actualFamily)
                    .resolve(actualPosture.name().toLowerCase())
                    .resolve(actualWeight.name().toLowerCase() + ".ttf");
            log.trace("Resolved font: {} -> {}", params, baseDir.relativize(ttfPath));
            return ttfPath.toAbsolutePath();
        });
    }

    private Set<String> availableFamilies() {
        if (availableFamilies == null) {
            try (Stream<Path> list = Files.list(baseDir)) {
                availableFamilies = list.filter(Files::isDirectory)
                        .map(Path::getFileName)
                        .map(Path::toString)
                        .collect(Collectors.toUnmodifiableSet());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return availableFamilies;
    }

    private Set<FontPosture> availablePostures(String family) {
        return availablePostures.computeIfAbsent(family, _ -> {
            try (Stream<Path> list = Files.list(baseDir.resolve(family))) {
                return list.filter(Files::isDirectory)
                        .map(Path::getFileName)
                        .map(Path::toString)
                        .map(String::toUpperCase)
                        .map(name -> {
                            try {
                                return FontPosture.valueOf(name);
                            } catch (IllegalArgumentException _) { // no such enum constant
                                return null;
                            }
                        })
                        .filter(Objects::nonNull)
                        .collect(Collectors.toUnmodifiableSet());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    private Set<FontWeight> availableWeights(String family, FontPosture posture) {
        return availableWeights.computeIfAbsent(new ObjectReferenceImmutablePair<>(family, posture), _ -> {
            try (Stream<Path> list = Files.list(baseDir.resolve(family).resolve(posture.name().toLowerCase()))) {
                return list.filter(not(Files::isDirectory))
                        .map(Path::getFileName)
                        .map(Path::toString)
                        .filter(fileName -> fileName.endsWith(".ttf"))
                        .map(fileName -> fileName.substring(0, fileName.lastIndexOf(".")))
                        .map(String::toUpperCase)
                        .map(name -> {
                            try {
                                return FontWeight.valueOf(name);
                            } catch (IllegalArgumentException _) { // no such enum constant
                                return null;
                            }
                        })
                        .filter(Objects::nonNull)
                        .collect(Collectors.toUnmodifiableSet());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    private record FontParams(
            @NonNull String family,
            @NonNull FontWeight weight,
            @NonNull FontPosture posture
    ) {}
}
