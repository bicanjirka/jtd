package td.level;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import td.wave.RoundDefinition;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WaveFileTextTest {

    private static final int LANES = 2;

    /** Two rounds of two lanes, with all that may stand between their lines, blanks round them included. */
    private static final String TEXT = """
            # The test's level
            credits 80

            # 1 - round pays 5 is no head in a comment
              round\s\s
            \tbug 2 e\s
              # between the lanes

            e
            # 2
            round
            soldier (bug)
            2 bug
            # the end""";

    private static LevelWaves read(String text) {
        WaveFileText.Read read = WaveFileText.read(text, _ -> LANES);
        assertThat(read.problem()).isEmpty();
        return read.waves().orElseThrow();
    }

    /** {@link #TEXT} as different editors save it. */
    private static String saved(String as) {
        return switch (as) {
            case "windows" -> TEXT.replace("\n", "\r\n");
            case "windows, marked, ended" -> "\uFEFF" + TEXT.replace("\n", "\r\n") + "\r\n";
            case "mixed" -> TEXT.replaceFirst("\n", "\r\n");
            default -> TEXT;
        };
    }

    @ParameterizedTest
    @ValueSource(strings = {"unix", "windows", "windows, marked, ended", "mixed"})
    void aTextReadsAsItsCreditsAndRoundsHoweverAnEditorSavedIt(String as) {
        LevelWaves waves = read(saved(as));

        assertThat(waves).isEqualTo(new LevelWaves(80,
                List.of(RoundDefinition.of("bug 2 e", "e"), RoundDefinition.of("soldier (bug)", "2 bug"))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"unix", "windows", "windows, marked, ended", "mixed"})
    void aChangedRoundKeepsEveryOtherCharacter(String as) {
        RoundDefinition to = RoundDefinition.of("3 bug", "e").paying(40);

        String changed = WaveFileText.withRound(saved(as), 1, to);

        assertThat(changed).isEqualTo(saved(as).replace("  round  ", "  round pays 40  ").replace("bug 2 e", "3 bug"));
        assertThat(read(changed)).isEqualTo(new LevelWaves(80, List.of(to, RoundDefinition.of("soldier (bug)", "2 bug"))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"unix", "windows", "windows, marked, ended", "mixed"})
    void changedCreditsKeepEveryOtherCharacter(String as) {
        String changed = WaveFileText.withStartingCredits(saved(as), 95);

        assertThat(changed).isEqualTo(saved(as).replace("credits 80", "credits 95"));
    }

    @Test
    void aRoundThatPaysNothingInAllIsNotOneWithNoNumber() {
        String nothing = WaveFileText.withRound(TEXT, 1, RoundDefinition.of("bug 2 e", "e").paying(0));
        String unset = WaveFileText.withRound(nothing, 1, RoundDefinition.of("bug 2 e", "e"));

        assertThat(read(nothing).rounds().getFirst().pays()).contains(0);
        assertThat(unset).isEqualTo(TEXT);
    }

    @Test
    void whatIsSaidAlreadyIsLeftAsItIsWritten() {
        String spaced = TEXT.replace("credits 80", "credits   080").replace("  round  ", "round  pays\t07");

        String changed = WaveFileText.withStartingCredits(
                WaveFileText.withRound(spaced, 1, RoundDefinition.of("bug 2 e", "e").paying(7)), 80);

        assertThat(changed).isEqualTo(spaced);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            # nothing                              | it holds no line but comments
            round;a;b                              | line 1: the first line is to be 'credits <n>
            #;credits many;round;a;b               | line 2: the first line is to be 'credits <n>
            credits 1000001;round;a;b              | line 1: the first line is to be 'credits <n>
            credits 5 6;round;a;b                  | line 1: the first line is to be 'credits <n>
            credits 5                              | it holds no round
            credits 5;;a;round;a;b                 | line 3: the first round is to begin with 'round'
            credits 5;round;a;round;a;b            | round 1: 1 lane line for 2 lanes
            credits 5;round;a;b;round;a;b;c        | round 2: 3 lane lines for 2 lanes
            credits 5;round;a;b;round              | round 2: 0 lane lines for 2 lanes
            credits 5;round pays;a;b;round;a;b     | round 1: 'round pays' is neither
            credits 5;round pays -1;a;b;round;a;b  | round 1: 'round pays -1' is neither
            credits 5;round pays 9999999;a;b;round;a;b | round 1: 'round pays 9999999' is neither
            credits 5;round pays 99999999999;a;b;round;a;b | round 1: 'round pays 99999999999' is neither
            credits 5;round;a;b;round 7;a;b;round;a;b | round 2: 'round 7' is neither
            credits 5;round;a;b;round pays 7;a;b   | round 2: the last round pays nothing
            """)
    void aFaultyTextNamesWhereItIsAndWhy(String text, String problem) {
        WaveFileText.Read read = WaveFileText.read(text.replace(';', '\n'), _ -> LANES);

        assertThat(read.waves()).isEmpty();
        assertThat(read.problem()).startsWith(problem);
    }

    /** A level whose second lane opens with round 2. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            credits 5;round;a;b;round;a;b  | round 1: 2 lane lines for 1 lane
            credits 5;round;a;round;a      | round 2: 1 lane line for 2 lanes
            """)
    void aLineForALaneThatIsClosedInItsRoundOrNoneForAnOpenOneIsAFaultThatNamesTheRound(String text, String problem) {
        WaveFileText.Read read = WaveFileText.read(text.replace(';', '\n'), round -> round < 2 ? 1 : 2);

        assertThat(read.waves()).isEmpty();
        assertThat(read.problem()).startsWith(problem);
    }

    @Test
    void aRoundHoldsOneLineForEachLaneOpenInIt() {
        WaveFileText.Read read = WaveFileText.read("credits 5\nround\na\nround\na\nb", round -> round < 2 ? 1 : 2);

        assertThat(read.problem()).isEmpty();
        assertThat(read.waves().orElseThrow().rounds()).containsExactly(RoundDefinition.of("a"), RoundDefinition.of("a", "b"));
    }
}
