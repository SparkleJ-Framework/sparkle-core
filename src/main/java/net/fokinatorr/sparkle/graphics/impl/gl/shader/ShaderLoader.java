package net.fokinatorr.sparkle.graphics.impl.gl.shader;

import lombok.experimental.UtilityClass;
import net.fokinatorr.sparkle.util.Constants;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Loads shader files, replacing snippet placeholders with actual snippets.
 */
@UtilityClass
public class ShaderLoader {

    private static final Map<String, String> SNIPPETS;
    private static final Map<Path, String> SHADERS = new HashMap<>();

    private static final Path SHADERS_DIR;
    private static final Path SNIPPETS_DIR;

    /**
     * Loads a GLSL file at the given location.
     * @param loc the location of the shader file in <tt>/resources/shaders</tt>
     * @return the shader's code
     * @throws RuntimeException if loading fails
     */
    public static String loadShader(String loc) {
        return SHADERS.computeIfAbsent(SHADERS_DIR.resolve(loc), shaderFile -> {
            try {
                String sourceCode = Files.readString(shaderFile);
                for (var entry : SNIPPETS.entrySet()) {
                    sourceCode = sourceCode.replace(entry.getKey(), entry.getValue());
                }
                return sourceCode;
            } catch (IOException e) {
                throw new RuntimeException("Failed to read shader '" + loc + "'", e);
            }
        });
    }

    static {
        SHADERS_DIR = Constants.ROOT.resolve("shaders");
        SNIPPETS_DIR = SHADERS_DIR.resolve("snippets");

        Map<String, String> snippetMap = new HashMap<>();
        try (Stream<Path> snippets = Files.list(SNIPPETS_DIR)) {
            snippets.forEach(snippet -> {
                String name = snippet.getFileName().toString();
                int lastIndexOfDot = name.lastIndexOf(".");
                if (lastIndexOfDot >= 0) {
                    name = name.substring(0, lastIndexOfDot);
                }
                snippetMap.put("// {{" + name + "}}", loadSnippet(snippet));
            });
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }

        SNIPPETS = Collections.unmodifiableMap(snippetMap);
    }

    private static String loadSnippet(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read snippet '" + path.getFileName() + "'", e);
        }
    }
}
