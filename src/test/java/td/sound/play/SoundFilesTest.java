package td.sound.play;

import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import td.fixtures.CapturedLog;
import td.sound.scene.Cue;
import td.util.GameStartupException;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SoundFilesTest {

    private static final Function<String, Optional<URL>> NONE = _ -> Optional.empty();
    private static final String NAME = Cue.values()[0].id();
    private static final Pattern TAKE = Pattern.compile("(?<name>.+)\\.\\d+\\.(wav|ogg)");

    @TempDir
    private Path folder;

    @Test
    void everySoundHasItsFirstTake() {
        // It refuses to be made otherwise.
        assertThat(SoundFiles.inGame()).isNotNull();
    }

    @Test
    void soundsWithoutAFirstTakeStopTheStartAndAreAllNamed() {
        Cue lacking = Cue.values()[1];
        Function<String, Optional<URL>> files = name -> name.startsWith(NAME + ".") || name.startsWith(lacking.id() + ".")
                ? Optional.empty() : Optional.of(this.anyUrl());

        assertThatThrownBy(() -> new SoundFiles(files, NONE)).isInstanceOf(GameStartupException.class)
                .hasMessageContaining(NAME).hasMessageContaining(lacking.id()).hasMessageNotContaining(Cue.values()[2].id());
    }

    @Test
    void noNumberIsSkippedAmongTheTakesOfASound() throws IOException, URISyntaxException {
        SoundFiles files = SoundFiles.inGame();

        Map<String, Long> takes = namesOfFiles().stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        assertThat(takes).isNotEmpty()
                .allSatisfy((name, count) -> assertThat(files.builtIn(name)).as(name).hasSize(count.intValue()));
    }

    /** Which is an error where a file holds fewer frames than it states. */
    @Test
    void everyFileCanBeRead() throws IOException, URISyntaxException {
        SoundFiles files = SoundFiles.inGame();

        List<String> broken = namesOfFiles().stream().distinct().flatMap(name -> files.builtIn(name).stream()).toList()
                .parallelStream().flatMap(take -> faultOf(take).stream()).toList();

        assertThat(broken).isEmpty();
    }

    @Test
    void aFileThatCannotBeReadIsLoggedOnceAndItsSoundIsSilent() throws IOException {
        Files.write(this.folder.resolve(NAME + ".1.ogg"), new byte[]{1, 2, 3});
        SampleLoader loader = new SampleLoader(new SoundFiles(this.completedBy(this.folder), NONE), Runnable::run);

        try (CapturedLog log = new CapturedLog(SampleLoader.class)) {
            loader.want(NAME);
            loader.want(NAME);

            assertThat(log.atLevel(Level.ERROR)).hasSize(1);
        }
        assertThat(loader.bank().takes(NAME)).isEmpty();
    }

    private static Optional<String> faultOf(SoundFiles.Take take) {
        try {
            take.read();
            return Optional.empty();
        } catch (IOException | RuntimeException e) {
            return Optional.of(take.file() + ": " + e);
        }
    }

    /** The files of {@code folder}, and for every first take that it lacks one that is never opened. */
    private Function<String, Optional<URL>> completedBy(Path files) {
        return name -> SoundFiles.in(files).apply(name)
                .or(() -> Optional.of(name).filter(asked -> asked.endsWith(".1.wav") && !asked.startsWith(NAME + ".")).map(_ -> this.anyUrl()));
    }

    private URL anyUrl() {
        try {
            return this.folder.toUri().toURL();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The names of the sounds the game has files for, each as often as it has takes. */
    private static List<String> namesOfFiles() throws IOException, URISyntaxException {
        try (Stream<Path> files = Files.list(Path.of(SoundFiles.class.getResource("/sound").toURI()))) {
            return files.map(file -> TAKE.matcher(file.getFileName().toString())).filter(Matcher::matches)
                    .map(take -> take.group("name")).toList();
        }
    }
}
