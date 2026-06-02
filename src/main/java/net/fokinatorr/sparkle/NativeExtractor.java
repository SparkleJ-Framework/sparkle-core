package net.fokinatorr.sparkle;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Interface for extracting platform-specific native libraries into the specified directory.
 * <p>This framework uses LWJGL for native bindings, so, if you want to implement this interface,
 * use <b>strictly only their</b> natives.
 * <p>Libraries used by the core module: LWJGL core, GLFW, NanoSVG, OpenAL, OpenGL (core profile), STB.
 */
public interface NativeExtractor {
    /**
     * Extracts all native libraries into the given directory.
     * @param dir the directory
     * @throws IOException if an I/O error occurs
     */
    void extractTo(Path dir) throws IOException;
}
