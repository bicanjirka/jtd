package td.level;

import td.util.GameStartupException;
import td.wave.RoundDefinition;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * The levels' wave files where they lie: found, read anew each time they are asked for, and written.
 * <p>
 * Classes that run from a checkout's {@code target/classes} read and write that checkout's sources, whatever folder the
 * program was started in, so nothing plays the copy a build left behind. Anywhere else, as from a jar, the class path's own
 * files are read and none can be written.
 * <p>
 * A write changes one round, or the starting credits, and only if the file still says of it what the edit began from: what
 * an editor changed meanwhile, there or elsewhere, stays.
 */
public final class LevelWaveFiles {

    private static final Path CLASSES = Path.of("target", "classes");
    private static final Path SOURCES = Path.of("src", "main", "resources", "td", "level");

    /** The folder whose files may be written; empty where the class path's own are read. */
    private final Optional<Path> folder;
    private final List<LevelSource> levels;

    private LevelWaveFiles(Optional<Path> folder, List<LevelSource> levels) {
        this.folder = folder;
        this.levels = List.copyOf(levels);
    }

    /**
     * What a level's file says, or what is wrong. Both are there after a write that was refused: the level as the file says,
     * and why nothing was written, which is for the caller to say of what: it knows what it wrote.
     *
     * @param problem empty where there is none
     */
    public record Written(Optional<LevelDefinition> level, String problem) {

        private static Written faulty(String problem) {
            return new Written(Optional.empty(), problem);
        }

        /** This, left as it is for the reason {@code why}; a file that can't be read keeps its own problem. */
        private Written refused(String why) {
            return this.level.isEmpty() ? this : new Written(this.level, why);
        }
    }

    /** Where a file's bytes are read from. */
    private interface Bytes {
        byte[] read() throws IOException;
    }

    /**
     * A change of one thing of a level.
     *
     * @param from   whether a level still has it as the edit began from
     * @param to     whether a level has it as the edit leaves it
     * @param change makes the change in a file's text
     */
    private record Edit(Predicate<LevelDefinition> from, Predicate<LevelDefinition> to, UnaryOperator<String> change) {
    }

    /**
     * The built-in levels, in the order of the level-select screen: the card colours run round the hue wheel, and difficulty
     * is tuned to fit it, not the reverse.
     */
    public static LevelWaveFiles builtIn() {
        List<LevelSource> levels = List.of(
                new LevelSource(AmberHiveLevel.WAVES, AmberHiveLevel::of),
                new LevelSource(LabyrinthLevel.WAVES, LabyrinthLevel::of),
                new LevelSource(LastHourLevel.WAVES, LastHourLevel::of),
                new LevelSource(StormRidgeLevel.WAVES, StormRidgeLevel::of),
                new LevelSource(RiftLevel.WAVES, RiftLevel::of),
                new LevelSource(IronCrossingLevel.WAVES, IronCrossingLevel::of));
        return shipped(levels);
    }

    /** The level the tools measure on, which is none of the built-in ones. */
    static LevelWaveFiles bench() {
        return shipped(List.of(new LevelSource(CoilLevel.WAVES, CoilLevel::of)));
    }

    private static LevelWaveFiles shipped(List<LevelSource> levels) {
        return new LevelWaveFiles(sourcesBehind(levels.getFirst().file()), levels);
    }

    /** {@code levels}, with their wave files in {@code folder}. */
    static LevelWaveFiles in(Path folder, LevelSource... levels) {
        return new LevelWaveFiles(Optional.of(folder), List.of(levels));
    }

    /** Whether the files read are the sources, which can be written. */
    public boolean editable() {
        return this.folder.isPresent();
    }

    /** The levels' names, in their order. */
    List<String> names() {
        return this.levels.stream().map(LevelSource::name).toList();
    }

    /** What the level's wave file is called without its ending, and what else is kept of the level by that name. */
    public String id(String levelName) {
        return this.named(levelName).id();
    }

    /** The level as its file says now. */
    public Written read(String levelName) {
        return this.read(this.named(levelName));
    }

    /**
     * Writes that the round {@code round}, counted from 1, is {@code to}, if the file still has it as {@code was}.
     *
     * @return the level as the file says then
     */
    public Written writeRound(String levelName, int round, RoundDefinition was, RoundDefinition to) {
        RoundDefinition edited = new RoundDefinition(to.lanes().stream().map(String::strip).toList(), to.pays());
        return this.write(this.named(levelName), new Edit(level -> isRound(level, round, was),
                level -> isRound(level, round, edited), text -> WaveFileText.withRound(text, round, edited)));
    }

    private static boolean isRound(LevelDefinition level, int round, RoundDefinition said) {
        return round <= level.rounds().size() && level.rounds().get(round - 1).equals(said);
    }

    /**
     * Writes that the level starts with {@code to} credits, if the file still says {@code was}.
     *
     * @return the level as the file says then
     */
    public Written writeStartingCredits(String levelName, int was, int to) {
        return this.write(this.named(levelName), new Edit(level -> level.startingCredits() == was,
                level -> level.startingCredits() == to, text -> WaveFileText.withStartingCredits(text, to)));
    }

    private LevelSource named(String levelName) {
        return this.levels.stream().filter(level -> level.name().equals(levelName)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No level is named " + levelName));
    }

    private Written read(LevelSource level) {
        Bytes bytes = this.folder.<Bytes>map(sources -> () -> Files.readAllBytes(sources.resolve(level.file())))
                .orElse(() -> copyOf(level.file()));
        try {
            return says(level, textOf(bytes.read()));
        } catch (CharacterCodingException e) {
            return Written.faulty(level.file() + " is not UTF-8 text: save it as UTF-8");
        } catch (IOException e) {
            return Written.faulty(level.file() + " can't be read: " + e);
        }
    }

    /** The class path's own copy of {@code file}. */
    private static byte[] copyOf(String file) throws IOException {
        try (InputStream copy = LevelWaveFiles.class.getResourceAsStream(file)) {
            if (copy == null) {
                throw new IOException("it is not on the class path");
            }
            return copy.readAllBytes();
        }
    }

    /** What {@code level} is if its file holds {@code text}. */
    private static Written says(LevelSource level, String text) {
        WaveFileText.Read read = WaveFileText.read(text, level.lanes());
        return read.waves().map(waves -> new Written(Optional.of(level.level().apply(waves)), ""))
                .orElseGet(() -> Written.faulty(level.file() + ", " + read.problem()));
    }

    private Written write(LevelSource level, Edit edit) {
        return this.folder.map(sources -> this.write(level, sources.resolve(level.file()), edit))
                .orElseGet(() -> this.read(level).refused(level.file() + " can't be edited: this game was not started from its sources"));
    }

    private Written write(LevelSource level, Path file, Edit edit) {
        String overtaken = "it was changed in the file meanwhile";
        try {
            String text = textOf(Files.readAllBytes(file));
            Written now = says(level, text);
            if (now.level().filter(edit.from()).isEmpty()) {
                return now.refused(overtaken);
            }
            String changed = edit.change().apply(text);
            Written then = says(level, changed);
            if (then.level().filter(edit.to()).isEmpty()) {
                return now.refused(then.problem().isEmpty() ? "a script is one line that is no comment" : then.problem());
            }
            return changed.equals(text) || replace(file, text, changed) ? then : this.read(level).refused(overtaken);
        } catch (IOException e) {
            return this.read(level).refused(level.file() + " can't be written: " + e);
        }
    }

    /** Puts {@code changed} in the place of {@code text} at one stroke; false, and nothing done, if the file holds another text by now. */
    private static boolean replace(Path file, String text, String changed) throws IOException {
        Path beside = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.writeString(beside, changed);
            if (!textOf(Files.readAllBytes(file)).equals(text)) {
                return false;
            }
            Files.move(beside, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } finally {
            Files.deleteIfExists(beside);
        }
    }

    /** {@code bytes} as text, refused rather than mended where they are no UTF-8: a write would lose what was mended. */
    private static String textOf(byte[] bytes) throws CharacterCodingException {
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
    }

    /** The source folder of the checkout whose build put {@code file} on the class path; empty where no build did. */
    private static Optional<Path> sourcesBehind(String file) {
        URL copy = LevelWaveFiles.class.getResource(file);
        if (copy == null || !copy.getProtocol().equals("file")) {
            return Optional.empty();
        }
        try {
            // Up through the package's folders.
            Path classes = Path.of(copy.toURI()).getParent().getParent().getParent();
            return Optional.of(classes).filter(folder -> folder.endsWith(CLASSES))
                    .map(folder -> folder.getParent().getParent().resolve(SOURCES)).filter(Files::isDirectory);
        } catch (URISyntaxException e) {
            throw new GameStartupException("The wave files' place on the class path can't be read: " + copy, e);
        }
    }
}
