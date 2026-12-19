package td.ui.hud;

import org.junit.jupiter.api.Test;
import td.economy.EconomyState;
import td.result.BossRow;
import td.result.Headline;
import td.result.LevelResult;
import td.world.LoadedLevel;

import java.util.List;
import java.util.OptionalInt;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class ResultsSheetTextTest {

    /** Of a level on which {@code count} Bosses were met, none of them one its catalogue knows. */
    private static ResultsSheetText withBosses(int count) {
        List<BossRow> bosses = IntStream.range(0, count)
                .mapToObj(i -> new BossRow("boss" + i, BossRow.End.KILLED, 1, 1)).toList();
        LevelResult result = LevelResult.of(true, Headline.of(EconomyState.startingWith(0, 1), 1, 1)).withBosses(bosses);
        return ResultsSheetText.of(result, "level", LoadedLevel.none(), OptionalInt.empty());
    }

    @Test
    void bossesThatFitTheirRoomAreAllShown() {
        ResultsSheetText.FoldedBosses bosses = withBosses(3).bossesIn(3);

        assertThat(bosses.shown()).extracting(ResultsSheetText.BossLine::name).containsExactly("boss0", "boss1", "boss2");
        assertThat(bosses.more()).isZero();
    }

    @Test
    void bossesBeyondTheirRoomAreCountedInItsLastLine() {
        ResultsSheetText.FoldedBosses bosses = withBosses(5).bossesIn(3);

        assertThat(bosses.shown()).extracting(ResultsSheetText.BossLine::name).containsExactly("boss0", "boss1");
        assertThat(bosses.more()).isEqualTo(5 - 2);
    }
}
