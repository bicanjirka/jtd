package td.sound.listen;

import org.junit.jupiter.api.Test;
import td.board.BoardGeometry;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SoundingListTest {

    private static final Cue CUE = Cue.values()[0];
    private static final Cue OTHER_CUE = Cue.values()[1];
    private static final SoundSource SOURCE = new SoundSource.TowerCell(1, 2);
    private static final SoundSource OTHER_SOURCE = new SoundSource.TowerCell(2, 1);
    private static final Sounding NEXT = Sounding.happened(OTHER_CUE, SOURCE, 1);

    @Test
    void aHigherNumberTakesThePlaceOfTheOneHeld() {
        Sounding newer = Sounding.happened(CUE, SOURCE, 6).at(0.5);

        assertThat(kept(Sounding.happened(CUE, SOURCE, 5).at(0.2), NEXT, newer)).containsExactly(newer, NEXT);
    }

    @Test
    void aLowerOrEqualNumberIsDropped() {
        Sounding held = Sounding.happened(CUE, SOURCE, 5).at(0.2);

        assertThat(kept(held, NEXT, Sounding.happened(CUE, SOURCE, 4), Sounding.happened(CUE, SOURCE, 5).at(0.5)))
                .containsExactly(held, NEXT);
    }

    @Test
    void twoThatOnlyStandAreOne() {
        Sounding held = Sounding.stands(CUE, SOURCE).at(0.2);

        assertThat(kept(held, NEXT, Sounding.stands(CUE, SOURCE).at(0.5))).containsExactly(held, NEXT);
    }

    @Test
    void aHappeningIsKeptOverWhatOnlyStandsWhicheverComesFirst() {
        Sounding happened = Sounding.happened(CUE, SOURCE, 5);
        Sounding stands = Sounding.stands(CUE, SOURCE);

        assertThat(kept(stands, NEXT, happened)).containsExactly(happened, NEXT);
        assertThat(kept(happened, NEXT, stands)).containsExactly(happened, NEXT);
    }

    @Test
    void anotherCueOrAnotherSourceIsAnotherEntry() {
        Sounding held = Sounding.happened(CUE, SOURCE, 5);
        Sounding ofAnotherSource = Sounding.happened(CUE, OTHER_SOURCE, 6);
        Sounding ofAnotherCue = Sounding.happened(OTHER_CUE, SOURCE, 7);

        assertThat(kept(held, ofAnotherSource, ofAnotherCue)).containsExactly(held, ofAnotherSource, ofAnotherCue);
    }

    @Test
    void oneOfManyAlikeIsListedFromItsTickUntilItsWindowIsOver() {
        int tick = 100;

        assertThat(recentAt(tick - 1, tick)).isEmpty();
        assertThat(recentAt(tick, tick)).containsExactly(Sounding.happened(CUE, SOURCE, tick).at(0.5));
        assertThat(recentAt(tick + SoundingList.CROWD_TICKS, tick)).hasSize(1);
        assertThat(recentAt(tick + SoundingList.CROWD_TICKS + 1, tick)).isEmpty();
    }

    /** What the pulse at {@code time} lists of what happened at {@code tick} in the middle of a board. */
    private static List<Sounding> recentAt(int time, int tick) {
        SoundingList heard = new SoundingList(time, BoardGeometry.of(10, 4, 4));
        heard.addRecent(CUE, SOURCE, tick, 20);
        return heard.all();
    }

    private static List<Sounding> kept(Sounding... added) {
        SoundingList heard = new SoundingList(0, BoardGeometry.empty());
        for (Sounding sounding : added) {
            heard.add(sounding);
        }
        return heard.all();
    }
}
