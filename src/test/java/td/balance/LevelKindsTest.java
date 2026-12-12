package td.balance;

import org.junit.jupiter.api.Test;
import td.enemy.EnemyDefinition;
import td.fixtures.EnemyFixtures;
import td.level.LevelDefinition;
import td.path.Point;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LevelKindsTest {

    @Test
    void theLevelsOwnKindsAreProbedEvenThoseNoRoundSends() {
        EnemyDefinition sent = EnemyFixtures.simpleDefinition("sent");
        EnemyDefinition unsent = EnemyFixtures.simpleDefinition("unsent");
        LevelDefinition level = LevelDefinition.of("Kinds Test", 7, 5, List.of(PathDefinition.of(
                        List.of(new Point(-1, 2), new Point(7, 2)))), List.of(RoundDefinition.of("sent")))
                .withCustomEnemies(List.of(sent, unsent));

        List<String> probed = LevelKinds.probedKinds(level);

        assertThat(probed).contains("sent", "unsent");
    }
}
