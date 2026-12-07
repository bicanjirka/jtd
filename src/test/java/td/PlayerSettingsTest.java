package td;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerSettingsTest {

    @TempDir
    Path folder;

    @Test
    void aKeptValueIsReadBackByTheNextRun() {
        Path file = this.folder.resolve("kept").resolve("settings.properties");
        new PlayerSettings(file).keep("choice", "all");

        PlayerSettings nextRun = new PlayerSettings(file);

        assertThat(nextRun.kept("choice")).contains("all");
    }

    @Test
    void withNoFileNothingIsKeptAndNothingIsWrittenUntilSomethingIs() {
        Path file = this.folder.resolve("settings.properties");

        PlayerSettings settings = new PlayerSettings(file);

        assertThat(settings.kept("choice")).isEmpty();
        assertThat(file).doesNotExist();
    }

    @Test
    void aFileThatCannotBeReadKeepsNothingAndPlayGoesOn() throws Exception {
        Path notAFile = Files.createDirectory(this.folder.resolve("settings.properties"));

        PlayerSettings settings = new PlayerSettings(notAFile);
        settings.keep("choice", "off");

        assertThat(settings.kept("choice")).contains("off");
        assertThat(new PlayerSettings(notAFile).kept("choice")).isEmpty();
    }
}
