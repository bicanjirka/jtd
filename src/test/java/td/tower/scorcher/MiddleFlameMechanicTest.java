package td.tower.scorcher;

import org.junit.jupiter.api.Test;
import td.tower.targeting.Viewpoint;

import static org.assertj.core.api.Assertions.assertThat;

class MiddleFlameMechanicTest {

    private static final double HALF = 0.5;

    @Test
    void aSecondNodeBringingItAddsItsShareToTheSameBand() {
        ScorcherSpec bare = ScorcherSpec.from(new Viewpoint(0, 0, 100, 32));
        ScorcherSpec once = new MiddleFlameMechanic("gold").refineSpec(bare);

        ScorcherSpec twice = new MiddleFlameMechanic("gold").refineSpec(once);

        float moreOnce = once.flameAt(0, HALF) - bare.flameAt(0, HALF);
        assertThat(moreOnce).isPositive();
        assertThat(twice.flameAt(0, HALF) - bare.flameAt(0, HALF)).isEqualTo(2 * moreOnce);
    }
}
