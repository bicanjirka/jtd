package td.dev;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import td.wave.RoundDefinition;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RoundBasisTest {

    private static final int CREDITS = 100;
    private static final List<RoundDefinition> ROUNDS = List.of(RoundDefinition.of("a", "e"), RoundDefinition.of("b", "e"),
            RoundDefinition.of("c", "e"), RoundDefinition.of("d", "e"));

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4})
    void anEditedRoundMovesWhatComesAfterItAndNothingBefore(int edited) {
        List<RoundDefinition> after = new ArrayList<>(ROUNDS);
        after.set(edited - 1, ROUNDS.get(edited - 1).paying(5));

        for (int round = 1; round <= ROUNDS.size(); round++) {
            assertThat(RoundBasis.before(CREDITS, after, round).equals(RoundBasis.before(CREDITS, ROUNDS, round)))
                    .as("before round %s", round).isEqualTo(round <= edited);
            assertThat(RoundBasis.through(CREDITS, after, round).equals(RoundBasis.through(CREDITS, ROUNDS, round)))
                    .as("through round %s", round).isEqualTo(round < edited);
        }
    }

    @Test
    void otherStartingCreditsMoveEveryRound() {
        assertThat(RoundBasis.before(CREDITS + 1, ROUNDS, 1)).isNotEqualTo(RoundBasis.before(CREDITS, ROUNDS, 1));
    }

    @Test
    void aScriptMovedToAnotherLaneIsAnotherRound() {
        assertThat(RoundBasis.of(RoundDefinition.of("a", "e"))).isNotEqualTo(RoundBasis.of(RoundDefinition.of("e", "a")));
    }
}
