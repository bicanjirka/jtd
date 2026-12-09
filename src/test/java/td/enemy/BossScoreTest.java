package td.enemy;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BossScoreTest {

    @Test
    void aBossScoresMoreTheLessOfItsPathItWalked() {
        BossScore score = new BossScore(100);

        assertThat(score.at(0f)).isEqualTo(200);
        assertThat(score.at(0.5f)).isEqualTo(150);
        assertThat(score.at(1f)).isEqualTo(100);
    }
}
