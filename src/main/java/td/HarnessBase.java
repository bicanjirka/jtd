package td;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * An earlier harness run of unchanged code, kept for later runs of the same kind to be read beside. One file a kind in
 * the checkout, so a worktree of another commit has its own. Owns that file's format: a name and a value a line.
 *
 * @param machineNanos how long the machine's speed loop took then
 * @param game         the proof of the game it played
 * @param figures      the best pass of each, by name
 */
record HarnessBase(Instant taken, double machineNanos, String game, Map<String, Double> figures) {

    private static final Path FOLDER = Path.of("perf");
    private static final String TAKEN = "taken";
    private static final String MACHINE = "machine";
    private static final String GAME = "game";
    private static final String TAB = "\t";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private static final Duration ONE_SITTING = Duration.ofHours(2);
    private static final double SAME_SPEED = 1.05;

    HarnessBase {
        figures = Map.copyOf(figures);
    }

    static HarnessBase of(double machineNanos, String game, List<HarnessFigure> figures) {
        Map<String, Double> values = new LinkedHashMap<>();
        figures.forEach(figure -> values.put(figure.name(), figure.bestPass()));
        return new HarnessBase(Instant.now(), machineNanos, game, values);
    }

    /** The one stored for runs of {@code kind}. */
    static Optional<HarnessBase> stored(String kind) {
        if (!Files.exists(fileOf(kind))) {
            return Optional.empty();
        }
        try {
            Map<String, String> lines = new LinkedHashMap<>();
            Files.readAllLines(fileOf(kind)).forEach(line -> lines.put(line.substring(0, line.indexOf(TAB)),
                    line.substring(line.indexOf(TAB) + 1)));
            Instant taken = Instant.parse(lines.remove(TAKEN));
            double machine = Double.parseDouble(lines.remove(MACHINE));
            String game = lines.remove(GAME);
            Map<String, Double> figures = new LinkedHashMap<>();
            lines.forEach((name, value) -> figures.put(name, Double.valueOf(value)));
            return Optional.of(new HarnessBase(taken, machine, game, figures));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Keeps it for later runs of {@code kind}, in place of the one before; where. */
    Path storeFor(String kind) {
        List<String> lines = new ArrayList<>(List.of(TAKEN + TAB + this.taken, MACHINE + TAB + this.machineNanos, GAME + TAB + this.game));
        this.figures.forEach((name, value) -> lines.add(name + TAB + value));
        try {
            Files.createDirectories(FOLDER);
            return Files.write(fileOf(kind), lines);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Path fileOf(String kind) {
        return FOLDER.resolve(kind.replaceAll("[^A-Za-z0-9._-]+", "-") + ".tsv");
    }

    /** How many times its best pass of then the best pass of {@code figure} is now; none if it was not measured then. */
    OptionalDouble timesOf(HarnessFigure figure) {
        return this.figures.containsKey(figure.name()) && this.figures.get(figure.name()) > 0
                ? OptionalDouble.of(figure.bestPass() / this.figures.get(figure.name())) : OptionalDouble.empty();
    }

    /** Whether a run with the machine at {@code nanos} is of the same sitting: soon after, at the same speed. */
    boolean isOfOneSittingWith(double nanos) {
        double times = nanos / this.machineNanos;
        return Duration.between(this.taken, Instant.now()).compareTo(ONE_SITTING) < 0 && times < SAME_SPEED && times > 1 / SAME_SPEED;
    }

    String when() {
        return TIME.format(this.taken);
    }
}
