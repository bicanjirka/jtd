package td;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import td.economy.EconomyState;
import td.save.GameSave;
import td.save.RoundLog.Played;
import td.save.RoundLog.Sent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class RoundNotebookTest {

    private static final String LEVEL = "Test Level";
    private static final int ROUNDS = 3;
    private static final Sent SENT = new Sent("aa", 31);
    private static final Played PLAYED = new Played("bb", "cc", List.of(812), 0, 108, 90);

    @TempDir
    private Path folder;
    private RoundNotebook notebook;

    private static GameSave before(int round) {
        return GameSave.of(LEVEL, round, new EconomyState(31, 5, 20), List.of());
    }

    private RoundNotebook opened() {
        RoundNotebook opened = new RoundNotebook(this.folder);
        opened.open("test", LEVEL, ROUNDS);
        return opened;
    }

    private Path file(String name) {
        return this.folder.resolve("test").resolve(name);
    }

    @BeforeEach
    void aRoundSentAndPlayed() {
        this.notebook = this.opened();
        this.notebook.keep(2, before(2), SENT);
        this.notebook.played(2, PLAYED);
    }

    @Test
    void whatWasKeptIsThereInTheNextRun() {
        RoundNotebook next = this.opened();

        assertThat(next.state(2).save()).contains(before(2));
        assertThat(next.log()).isEqualTo(this.notebook.log());
        assertThat(next.log().sentOf(2)).contains(SENT);
        assertThat(next.log().playedOf(2)).contains(PLAYED);
        assertThat(next.state(1).save()).isEmpty();
        assertThat(next.state(1).problem()).isNotEmpty();
    }

    @Test
    void aStateOfAnotherFormatOrAnotherRoundIsRefusedWithAReason() throws IOException {
        String text = Files.readString(this.file("02.save"));
        Files.writeString(this.file("01.save"), text);
        Files.writeString(this.file("03.save"), text.replaceFirst("format \\d+", "format 1").replace("wave 2", "wave 3"));

        RoundNotebook next = this.opened();

        assertThat(next.state(1).save()).isEmpty();
        assertThat(next.state(1).problem()).isNotEmpty();
        assertThat(next.state(3).save()).isEmpty();
        assertThat(next.state(3).problem()).contains("version");
        assertThat(next.state(2).save()).isPresent();
    }

    @Test
    void aLogOfAnotherFormatShowsNothingAndSaysSo() throws IOException {
        Files.writeString(this.file("log.txt"), "format 7\nsent 2 basis aa unspent 31\n");
        RoundNotebook next = new RoundNotebook(this.folder);

        Optional<String> problem = next.open("test", LEVEL, ROUNDS);

        assertThat(problem.orElseThrow()).contains("format 7");
        assertThat(next.log().sentOf(2)).isEmpty();
        assertThat(next.state(2).save()).isPresent();
    }

    /** The state can't be put in place, as if the game had ended there: the old line must be gone by then. */
    @Test
    void aStateNeverStandsBesideTheLineOfAnother() throws IOException {
        Files.delete(this.file("02.save"));
        Files.createDirectories(this.file("02.save").resolve("in the way"));

        Optional<String> problem = this.notebook.keep(2, before(2), new Sent("dd", 4));

        assertThat(problem).isPresent();
        assertThat(this.notebook.state(2).save()).isPresent();
        assertThat(Files.readString(this.file("log.txt"))).doesNotContain("sent 2").contains("played 2");
        assertThat(this.opened().state(2).problem()).isNotEmpty();
    }
}
