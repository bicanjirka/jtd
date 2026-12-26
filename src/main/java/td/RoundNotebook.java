package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.save.GameSave;
import td.save.GameSaveText;
import td.save.RoundLog;
import td.save.RoundLog.Played;
import td.save.RoundLog.Sent;
import td.save.RoundLogText;
import td.util.ThreadConfined;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * What is kept of one level's rounds over closing the game: the state each was last sent with, a save of its own, and a log
 * of what was measured. Both are held in memory and written as they change.
 * <p>
 * A state and its line in the log belong together. The line goes before another state takes the old one's place and comes
 * back after it, so a crash between leaves a state without a line, never one with another's. What can't be read is told as
 * the round's reason, and the next play of the round writes over it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RoundNotebook {

    private static final Logger LOG = LoggerFactory.getLogger(RoundNotebook.class);
    private static final String LOG_FILE = "log.txt";
    private static final GameSaveText.Read NEVER_SENT = new GameSaveText.Read(Optional.empty(), "It has not been sent yet");

    /** Holds a folder for each level. */
    private final Path folder;

    private Path level;
    private int rounds;
    private RoundLog log = RoundLog.none();
    private Map<Integer, GameSaveText.Read> states = Map.of();

    RoundNotebook(Path folder) {
        this.folder = folder;
        this.level = folder;
    }

    /**
     * Turns to the level {@code name}, which has {@code rounds} rounds and keeps them in the folder {@code id}. The level it
     * is turned to already is not read again, so what could not be written outlives the level's restart. Nothing is written
     * before a round is.
     *
     * @return why the log can't be read, if it can't
     */
    Optional<String> open(String id, String name, int rounds) {
        Path next = this.folder.resolve(id);
        if (next.equals(this.level) && rounds == this.rounds) {
            return Optional.empty();
        }
        this.level = next;
        this.rounds = rounds;
        Map<Integer, GameSaveText.Read> found = new HashMap<>();
        for (int round = 1; round <= rounds; round++) {
            int number = round;
            this.readState(name, round).ifPresent(state -> found.put(number, state));
        }
        this.states = Map.copyOf(found);
        RoundLogText.Read read = this.readLog();
        this.log = read.log().orElseGet(RoundLog::none);
        return Optional.of(read.problem()).filter(problem -> !problem.isEmpty())
                .map(problem -> "What was measured of the rounds is not shown, for " + this.level.resolve(LOG_FILE) + " is unreadable: " + problem);
    }

    /** The state {@code round} was last sent with, or the break last left before it; else why there is none. */
    GameSaveText.Read state(int round) {
        return this.states.getOrDefault(round, NEVER_SENT);
    }

    RoundLog log() {
        return this.log;
    }

    /**
     * Keeps {@code state} for {@code round} in place of the one before. A result the round has is of the one before.
     *
     * @return why it is not on disk, if it is not; it is kept for this run all the same
     */
    Optional<String> keep(int round, GameSave state, Sent how) {
        RoundLog before = this.log;
        Map<Integer, GameSaveText.Read> all = new HashMap<>(this.states);
        all.put(round, new GameSaveText.Read(Optional.of(state), ""));
        this.states = Map.copyOf(all);
        this.log = before.withSentAnew(round, how);
        return this.write(round, () -> {
            if (before.sentOf(round).isPresent()) {
                this.put(LOG_FILE, RoundLogText.write(this.log.withoutSent(round)));
            }
            this.put(stateFile(round), GameSaveText.write(state));
            this.put(LOG_FILE, RoundLogText.write(this.log));
        });
    }

    /**
     * Notes how {@code round} went.
     *
     * @return why it is not on disk, if it is not; it is known in this run all the same
     */
    Optional<String> played(int round, Played how) {
        this.log = this.log.withPlayed(round, how);
        return this.write(round, () -> this.put(LOG_FILE, RoundLogText.write(this.log)));
    }

    /** Work on the level's files. */
    private interface Writing {
        void run() throws IOException;
    }

    private Optional<String> write(int round, Writing writing) {
        try {
            Files.createDirectories(this.level);
            writing.run();
            return Optional.empty();
        } catch (IOException e) {
            LOG.warn("Could not keep round {} in {}", round, this.level, e);
            return Optional.of("Round " + round + " is kept for this run only: " + this.level + " can't be written: " + e);
        }
    }

    /** Puts a whole file in place at one stroke, so that no crash leaves half of one. */
    private void put(String file, String text) throws IOException {
        Path beside = this.level.resolve(file + ".tmp");
        Files.writeString(beside, text);
        Files.move(beside, this.level.resolve(file), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }

    private static String stateFile(int round) {
        return String.format(Locale.ROOT, "%02d.save", round);
    }

    private RoundLogText.Read readLog() {
        Path file = this.level.resolve(LOG_FILE);
        if (Files.notExists(file)) {
            return new RoundLogText.Read(Optional.empty(), "");
        }
        try {
            return RoundLogText.read(Files.readString(file));
        } catch (IOException e) {
            LOG.warn("Could not read {}", file, e);
            return new RoundLogText.Read(Optional.empty(), e.toString());
        }
    }

    /** What is kept for {@code round} of the level {@code name}; empty if nothing is. */
    private Optional<GameSaveText.Read> readState(String name, int round) {
        Path file = this.level.resolve(stateFile(round));
        if (Files.notExists(file)) {
            return Optional.empty();
        }
        try {
            GameSaveText.Read read = GameSaveText.read(Files.readString(file));
            boolean ofAnother = read.save().filter(save -> !save.level().equals(name) || save.nextWave() != round).isPresent();
            return Optional.of(ofAnother ? unread(file + " holds another round's state") : read);
        } catch (IOException e) {
            LOG.warn("Could not read {}", file, e);
            return Optional.of(unread(file + " can't be read: " + e));
        }
    }

    private static GameSaveText.Read unread(String problem) {
        return new GameSaveText.Read(Optional.empty(), problem);
    }
}
