package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.EnemyMob;
import td.fixtures.EnemyFixtures;
import td.ui.render.EnemyEggDraw;

import static org.assertj.core.api.Assertions.assertThat;
import static td.ui.enemy.EnemyFrameBuilds.contextWithStraightPath;
import static td.ui.enemy.EnemyFrameBuilds.overlaysOf;

class EnemyStateFrameBuilderTest {

    @Test
    void aCloakedEnemysEggGivesNothingAway() {
        EnemyMob enemy = EnemyFixtures.plainMob(contextWithStraightPath(), 50000, 3);
        enemy.applyEffect(Effect.invisible(100, DamageSink.none()));
        enemy.applyEffect(Effect.shield(DamageUnits.ofPoints(1), 100, DamageSink.none()));
        enemy.doTick(0);

        EnemyEggDraw egg = overlaysOf(enemy, EnemyBadgeFrameBuilder.CLOAK_FADE_DURATION_TICKS).stream()
                .filter(EnemyEggDraw.class::isInstance).map(EnemyEggDraw.class::cast).findFirst().orElseThrow();

        assertThat(egg.alpha()).isZero();
    }
}
