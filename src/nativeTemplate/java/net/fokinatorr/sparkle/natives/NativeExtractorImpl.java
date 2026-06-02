package net.fokinatorr.sparkle.natives;

import net.fokinatorr.sparkle.NativeExtractor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import java.net.URI;
import java.util.Map;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;

/**
 * Implementation of {@link NativeExtractor}.
 */
public class NativeExtractorImpl implements NativeExtractor {
    /**
     * Root directory for native library files.
     */
    private static final Path NATIVES_ROOT;

    static {
        try {
            //noinspection DataFlowIssue
            URI url = NativeExtractorImpl.class.getResource("").toURI();
            if (url.getScheme().equals("file")) {
                //noinspection DataFlowIssue
                NATIVES_ROOT = Path.of(NativeExtractorImpl.class.getResource("/natives/NATIVES_NAME_LOWER").toURI()).toRealPath();
            } else {
                FileSystem jarFs = FileSystems.newFileSystem(url, Map.of("accessMode", "readOnly"));
                Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                    try {
                        jarFs.close();
                    } catch (Exception e) {
                        System.err.print("[NativeExtractor NATIVES_NAME_FRIENDLY] Failed to close JAR filesystem: ");
                        e.printStackTrace();
                    }
                }));
                NATIVES_ROOT = jarFs.getPath("/natives/NATIVES_NAME_LOWER");
            }
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @Override
    public void extractTo(Path dir) throws IOException {
        try (Stream<Path> libPaths = Files.list(NATIVES_ROOT)) {
            for (Path libPath : libPaths.toList()) {
                Files.copy(libPath, dir.resolve(libPath.getFileName().toString()));
            }
        }
    }
}
