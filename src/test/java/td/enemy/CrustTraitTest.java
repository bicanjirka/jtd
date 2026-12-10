package td.enemy;

import org.junit.jupiter.api.Test;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CrustTraitTest {

    private static final float WARM = 100f;
    private static final float CHILLED = 40f;
    private static final int COLD_TICKS = 5;

    private final DefinedEnemyMob mob = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(),
            EnemyFixtures.simpleDefinition("crusted").withTraits(List.of(
                    new CrustTrait(CrustTrait.Layer.of(WARM, 0f), CrustTrait.Layer.of(CHILLED, 0f)))));

    @Test
    void coldOpensTheCrustAsItLandsAndAFreezeOpensItWholly() {
        float warm = this.armor();

        this.mob.applyEffect(Effect.chill(0.3f, COLD_TICKS, DamageSink.none()));
        float chilled = this.armor();
        this.mob.applyEffect(Effect.freeze(COLD_TICKS, DamageSink.none()));
        float frozen = this.armor();

        assertThat(warm).isEqualTo(WARM);
        assertThat(chilled).isEqualTo(CHILLED);
        assertThat(frozen).isZero();
    }

    @Test
    void theCrustIsWholeAgainOnceTheColdEnds() {
        this.mob.applyEffect(Effect.freeze(COLD_TICKS, DamageSink.none()));
        boolean opened = this.armor() == 0f;

        for (int tick = 1; tick <= COLD_TICKS + 1; tick++) {
            this.mob.doTick(tick);
        }

        assertThat(opened).isTrue();
        assertThat(this.armor()).isEqualTo(WARM);
    }

    private float armor() {
        return this.mob.stats().value(EnemyStat.ARMOR);
    }
}
