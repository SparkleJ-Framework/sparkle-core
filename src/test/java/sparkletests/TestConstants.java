package sparkletests;

import lombok.experimental.UtilityClass;

import java.net.URISyntaxException;
import java.nio.file.FileSystems;
import java.nio.file.Path;

@UtilityClass
public class TestConstants {

    public static final Path ROOT;

    static {
        try {
            //noinspection DataFlowIssue
            ROOT = Path.of(TestConstants.class.getResource("/").toURI());
        } catch (URISyntaxException | NullPointerException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * Get a file (relative to the test resources directory) as a {@link Path}.
     * @param path the relative location of the resource
     */
    public static Path resource(String path) {
        return ROOT.resolve(path.replace("/", FileSystems.getDefault().getSeparator()));
    }
}
