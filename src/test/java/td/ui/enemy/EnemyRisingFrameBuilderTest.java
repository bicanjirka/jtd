package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.EnemyMob;
import td.fixtures.EnemyFixtures;
import td.ui.render.EnemyEmissionDraw;
import td.ui.render.EnemyOverlayDraw;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static td.ui.enemy.EnemyFrameBuilds.builtAt;
import static td.ui.enemy.EnemyFrameBuilds.contextWithStraightPath;
import static td.ui.enemy.EnemyFrameBuilds.overlaysOf;

class EnemyRisingFrameBuilderTest {

    @Test
    void emissionsRunOnTheWallClockAndKeepToOneSeedForTheirEnemy() {
        EnemyMob enemy = EnemyFixtures.plainMob(contextWithStraightPath(), 50000, 3);
        enemy.applyEffect(Effect.burn(Damage.magic(100), DamageSink.none()));

        EnemyEmissionDraw early = (EnemyEmissionDraw) builtAt(enemy, 0, 1.0).buildOverlays().getFirst();
        EnemyEmissionDraw later = (EnemyEmissionDraw) builtAt(enemy, 0, 2.5).buildOverlays().getFirst();

        assertThat(later.seconds()).isEqualTo(2.5f);
        assertThat(later.seed()).isEqualTo(early.seed());
    }

    @Test
    void aCloakedEnemysEmissionsGiveNothingAway() {
        EnemyMob enemy = EnemyFixtures.plainMob(contextWithStraightPath(), 50000, 3);
        enemy.applyEffect(Effect.invisible(100, DamageSink.none()));
        enemy.applyEffect(Effect.poison(Damage.magic(1), DamageSink.none()));
        enemy.doTick(0);

        List<EnemyOverlayDraw> overlays = overlaysOf(enemy, EnemyBadgeFrameBuilder.CLOAK_FADE_DURATION_TICKS);

        assertThat(overlays).filteredOn(EnemyEmissionDraw.class::isInstance).map(EnemyEmissionDraw.class::cast)
                .allSatisfy(emission -> assertThat(emission.alpha()).isZero());
    }

    @Test
    void aBurnStrongEnoughToRevealACloakedEnemyStillShows() {
        EnemyMob enemy = EnemyFixtures.plainMob(contextWithStraightPath(), 50000, 3);
        enemy.applyEffect(Effect.invisible(100, DamageSink.none()));
        enemy.applyEffect(Effect.burn(Damage.magic(10000), DamageSink.none()));
        enemy.doTick(0);

        List<EnemyOverlayDraw> overlays = overlaysOf(enemy, EnemyBadgeFrameBuilder.CLOAK_FADE_DURATION_TICKS);

        assertThat(overlays).filteredOn(EnemyEmissionDraw.class::isInstance).map(EnemyEmissionDraw.class::cast)
                .singleElement().satisfies(flames -> assertThat(flames.alpha()).isEqualTo(1f));
    }
}
