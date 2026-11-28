package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** The game's version, as Maven filters it into {@code version.properties}, so it always matches the pom. */
final class AppVersion {

    private static final Logger LOG = LoggerFactory.getLogger(AppVersion.class);

    static final String VERSION = load();

    private AppVersion() {
    }

    private static String load() {
        try (InputStream in = AppVersion.class.getResourceAsStream("/version.properties")) {
            Properties props = new Properties();
            props.load(in);
            return props.getProperty("version");
        } catch (IOException e) {
            LOG.error("Failed to load version.properties", e);
            return "unknown";
        }
    }
}
