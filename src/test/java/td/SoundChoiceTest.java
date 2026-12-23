package td;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class SoundChoiceTest {

    @TempDir
    Path folder;
    private PlayerSettings settings;

    @BeforeEach
    void keepNothingYet() {
        this.settings = this.reopened();
    }

    private PlayerSettings reopened() {
        return new PlayerSettings(this.folder.resolve("settings.properties"));
    }

    @Test
    void whatThePlayerChoseIsReadBackByTheNextRunButNotThatTheyWereAway() {
        SoundChoice chosen = new SoundChoice(true, false, 0, 100);

        chosen.withAway(true).keepIn(this.settings);

        assertThat(SoundChoice.keptIn(this.reopened())).isEqualTo(chosen);
    }

    @Test
    void theSoundTurnedOnAgainIsOnInTheNextRun() {
        SoundChoice first = SoundChoice.keptIn(this.settings);

        first.withMuted(true).keepIn(this.settings);
        first.withMuted(false).keepIn(this.settings);

        assertThat(SoundChoice.keptIn(this.reopened()).isSilent()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "loud", "-1", "101", "50.5", "99999999999"})
    void aValueThatCannotBeReadCountsAsTheFirstStartsAndSpoilsNoOther(String unreadable) {
        SoundChoice first = SoundChoice.keptIn(this.settings);

        this.settings.keep(PlayerSettings.SOUND, unreadable);
        this.settings.keep(PlayerSettings.MUSIC_VOLUME, unreadable);
        this.settings.keep(PlayerSettings.EFFECTS_VOLUME, "12");

        assertThat(first.isSilent()).isFalse();
        assertThat(SoundChoice.keptIn(this.reopened())).isEqualTo(first.withEffects(12));
    }

    @Test
    void aVolumeBeyondItsRangeIsTheNearestOneInIt() {
        SoundChoice first = SoundChoice.keptIn(this.settings);

        assertThat(first.withMusic(-1).withEffects(101)).isEqualTo(first.withMusic(0).withEffects(100));
        assertThat(first.withMusic(101).withEffects(-1)).isEqualTo(first.withMusic(100).withEffects(0));
    }

    @Test
    void mutedAndAwayAreTwoCausesOfSilenceAndEndingOneNeverEndsTheOther() {
        SoundChoice both = SoundChoice.keptIn(this.settings).withMuted(true).withAway(true);

        assertThat(both.withMuted(false).isSilent()).isTrue();
        assertThat(both.withAway(false).isSilent()).isTrue();
        assertThat(both.withAway(false).withMuted(false).isSilent()).isFalse();
    }
}
