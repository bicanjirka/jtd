package td.level;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import td.level.LevelWaveFiles.Written;
import td.path.Point;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class LevelWaveFilesTest {

    private static final String LEVEL = "Test";
    private static final String TEXT = "# Žluťoučký\r\ncredits 80\r\n\r\n# 1\r\nround\r\nbug\r\ne\r\n\r\n# 2\r\nround\r\n2 bug\r\ne\r\n";
    private static final RoundDefinition FIRST = RoundDefinition.of("bug", "e");
    private static final RoundDefinition EDITED = RoundDefinition.of("3 bug", "e").paying(40);

    @TempDir
    private Path folder;
    private Path file;
    private LevelWaveFiles files;

    private static LevelDefinition level(LevelWaves written) {
        PathDefinition lane = PathDefinition.of(List.of(new Point(0, 0), new Point(1, 0)));
        return LevelDefinition.of(LEVEL, 5, 5, List.of(lane, lane), written.rounds()).withStartingCredits(written.startingCredits());
    }

    @BeforeEach
    void aFileOfTwoRounds() throws IOException {
        this.file = this.folder.resolve("test.waves");
        this.files = LevelWaveFiles.in(this.folder, new LevelSource("test", LevelWaveFilesTest::level));
        Files.writeString(this.file, TEXT);
    }

    @Test
    void aWrittenRoundIsInTheFileAndNothingElseIsChanged() throws IOException {
        Written written = this.files.writeRound(LEVEL, 1, FIRST, EDITED);

        assertThat(written.problem()).isEmpty();
        assertThat(written.level().orElseThrow().rounds().getFirst()).isEqualTo(EDITED);
        assertThat(this.files.read(LEVEL).level().orElseThrow().rounds().getFirst()).isEqualTo(EDITED);
        assertThat(Files.readString(this.file)).isEqualTo(TEXT.replace("# 1\r\nround\r\nbug", "# 1\r\nround pays 40\r\n3 bug"));
        try (Stream<Path> left = Files.list(this.folder)) {
            assertThat(left).containsExactly(this.file);
        }
    }

    @Test
    void aRoundChangedInTheFileMeanwhileIsNotWrittenOver() throws IOException {
        String elsewhere = TEXT.replace("\r\nbug", "\r\n5 bug");
        Files.writeString(this.file, elsewhere);

        Written written = this.files.writeRound(LEVEL, 1, FIRST, EDITED);

        assertThat(written.problem()).startsWith("test.waves, round 1:");
        assertThat(written.level().orElseThrow().rounds().getFirst()).isEqualTo(RoundDefinition.of("5 bug", "e"));
        assertThat(Files.readString(this.file)).isEqualTo(elsewhere);
    }

    @Test
    void aChangeElsewhereInTheFileMeanwhileOutlivesTheWrite() throws IOException {
        String elsewhere = TEXT.replace("# 1", "# 1 - a new note").replace("2 bug", "7 bug").replace("credits 80", "credits 90");
        Files.writeString(this.file, elsewhere);

        Written written = this.files.writeRound(LEVEL, 1, FIRST, EDITED);

        assertThat(written.problem()).isEmpty();
        assertThat(written.level().orElseThrow().startingCredits()).isEqualTo(90);
        assertThat(Files.readString(this.file)).isEqualTo(elsewhere.replace("round\r\nbug", "round pays 40\r\n3 bug"));
    }

    @Test
    void startingCreditsAreWrittenOnlyOverTheOnesTheEditBeganFrom() throws IOException {
        Written written = this.files.writeStartingCredits(LEVEL, 80, 95);
        Written overtaken = this.files.writeStartingCredits(LEVEL, 80, 70);

        assertThat(written.level().orElseThrow().startingCredits()).isEqualTo(95);
        assertThat(overtaken.problem()).startsWith("test.waves, the starting credits:");
        assertThat(overtaken.level().orElseThrow().startingCredits()).isEqualTo(95);
        assertThat(Files.readString(this.file)).isEqualTo(TEXT.replace("credits 80", "credits 95"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "# bug", "bug\nbug", "round"})
    void aScriptThatIsNoLineOfItsOwnIsRefused(String script) throws IOException {
        Written written = this.files.writeRound(LEVEL, 1, FIRST, RoundDefinition.of(script, "e"));

        assertThat(written.problem()).startsWith("test.waves, round 1:");
        assertThat(written.level().orElseThrow().rounds().getFirst()).isEqualTo(FIRST);
        assertThat(Files.readString(this.file)).isEqualTo(TEXT);
    }

    /** One line break too many and one line too few leave the count of a round's lines right and its lanes wrong. */
    @Test
    void scriptsThatWouldLandInAnotherLaneAreRefused() throws IOException {
        Written written = this.files.writeRound(LEVEL, 1, FIRST, RoundDefinition.of("bug\nbug", ""));

        assertThat(written.problem()).startsWith("test.waves, round 1:");
        assertThat(Files.readString(this.file)).isEqualTo(TEXT);
    }

    @Test
    void theLastRoundIsNotWrittenANumber() throws IOException {
        Written written = this.files.writeRound(LEVEL, 2, RoundDefinition.of("2 bug", "e"), RoundDefinition.of("2 bug", "e").paying(5));

        assertThat(written.problem()).startsWith("test.waves, round 2:");
        assertThat(Files.readString(this.file)).isEqualTo(TEXT);
    }

    @Test
    void aFaultyFileIsNamedAndNeverWritten() throws IOException {
        String faulty = TEXT.replace("2 bug\r\n", "");
        Files.writeString(this.file, faulty);

        Written written = this.files.writeRound(LEVEL, 1, FIRST, EDITED);

        assertThat(written).isEqualTo(this.files.read(LEVEL));
        assertThat(written.level()).isEmpty();
        assertThat(written.problem()).isEqualTo("test.waves, round 2: 1 lane line for 2 lanes");
        assertThat(Files.readString(this.file)).isEqualTo(faulty);
    }

    /** Read with its odd bytes mended, it would lose them with the next write. */
    @Test
    void aFileOfAnotherEncodingIsRefusedAndKeepsItsBytes() throws IOException {
        byte[] foreign = TEXT.getBytes(StandardCharsets.ISO_8859_1);
        foreign[2] = (byte) 0x8E;
        Files.write(this.file, foreign);

        Written written = this.files.writeRound(LEVEL, 1, FIRST, EDITED);

        assertThat(written.level()).isEmpty();
        assertThat(written.problem()).startsWith("test.waves").contains("UTF-8");
        assertThat(Files.readAllBytes(this.file)).isEqualTo(foreign);
    }

    @Test
    void aMissingFileIsNamed() throws IOException {
        Files.delete(this.file);

        Written read = this.files.read(LEVEL);

        assertThat(read.level()).isEmpty();
        assertThat(read.problem()).startsWith("test.waves");
    }
}
