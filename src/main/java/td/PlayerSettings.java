package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.util.ThreadConfined;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

/**
 * What the player chose that outlives a run, kept in a properties file beside the saves. A file that
 * cannot be read or written is logged and play goes on: a setting decides nothing in the game.
 * <p>
 * Every setting goes here, and a settings menu shows these values. Not the home folder: a Driver pass would share and
 * overwrite the player's real choice. Not {@code java.util.prefs}: on Windows that is the registry, which no test or
 * Driver pass can isolate. Not a save: a setting belongs to the player, not to a game. A choice is applied on the EDT,
 * not as a request the next tick consumes, since it changes no game state.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class PlayerSettings {

    /** How many damage numbers the board shows. */
    static final String DAMAGE_NUMBERS = "damageNumbers";
    /** Which belts and gauges the board shows. */
    static final String BOARD_READOUTS = "boardReadouts";
    /** Whether the game is heard. */
    static final String SOUND = "sound";
    /** How loud the music is. */
    static final String MUSIC_VOLUME = "musicVolume";
    /** How loud everything but the music is. */
    static final String EFFECTS_VOLUME = "effectsVolume";
    /** Whether the developer's panels are there: {@link #isOn on} or not. */
    static final String DEV = "dev";

    /** Where the game keeps what outlives a run, from the folder it is started in. */
    static final String SAVE_FOLDER = "saves";
    private static final String ON = "on";
    private static final String FILE_NAME = "settings.properties";
    private static final Logger LOG = LoggerFactory.getLogger(PlayerSettings.class);

    private final Path file;
    private final Properties kept = new Properties();

    /** The settings kept in the folder the game keeps its saves in. */
    static PlayerSettings inSaveFolder() {
        return new PlayerSettings(Path.of(SAVE_FOLDER, FILE_NAME));
    }

    /** Reads {@code file} once; a missing file keeps nothing. */
    PlayerSettings(Path file) {
        this.file = file;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            this.kept.load(reader);
        } catch (NoSuchFileException missing) {
            LOG.debug("No settings kept yet at {}", file);
        } catch (IOException | IllegalArgumentException unreadable) {
            LOG.warn("Could not read the settings {}; playing on without them", file, unreadable);
            this.kept.clear();
        }
    }

    /** The value kept under {@code name}, if any. */
    Optional<String> kept(String name) {
        return Optional.ofNullable(this.kept.getProperty(name));
    }

    /** Whether the switch {@code name} is kept as on; one never touched is off. */
    boolean isOn(String name) {
        return this.kept(name).filter(ON::equals).isPresent();
    }

    /** Keeps {@code value} under {@code name} and writes the file; a value already kept writes nothing. */
    void keep(String name, String value) {
        if (Objects.equals(this.kept.getProperty(name), value)) {
            return;
        }
        this.kept.setProperty(name, value);
        try {
            Files.createDirectories(this.file.toAbsolutePath().getParent());
            try (Writer writer = Files.newBufferedWriter(this.file, StandardCharsets.UTF_8)) {
                this.kept.store(writer, "jTD player settings");
            }
        } catch (IOException unwritable) {
            LOG.warn("Could not keep the settings in {}; the choice lasts this run only", this.file, unwritable);
        }
    }
}
