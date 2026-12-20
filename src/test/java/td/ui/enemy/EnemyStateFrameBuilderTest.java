package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.EnemyMob;
import td.fixtures.EnemyFixtures;
import td.ui.paint.MomentLength;
import td.ui.render.EnemyEggDraw;
import td.ui.render.EnemyEmissionDraw;
import td.ui.render.EnemyHoldDraw;
import td.ui.render.EnemyIceDraw;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.EnemyShieldBreakDraw;
import td.ui.render.EnemyTintDraw;
import td.ui.render.ShieldLook;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static td.ui.enemy.EnemyFrameBuilds.contextWithStraightPath;
import static td.ui.enemy.EnemyFrameBuilds.overlaysOf;

class EnemyStateFrameBuilderTest {

    private static final int SHIELD_POINTS = 100;

    /** The egg the tick after a hit of {@code points} on a shield that has settled since it landed. */
    private static EnemyEggDraw eggAfterHitOf(float points) {
        EnemyMob enemy = EnemyFixtures.plainMob(contextWithStraightPath(), 50000, 3);
        enemy.applyEffect(Effect.shield(DamageUnits.ofPoints(SHIELD_POINTS), 100, DamageSink.none()));
        int settled = MomentLength.QUICK.ticks();
        for (int t = 0; t <= settled; t++) {
            enemy.doTick(t);
        }
        enemy.takeHit(Damage.physical(DamageUnits.ofPoints(points)), AttackProfile.none());
        enemy.doTick(settled + 1);

        return overlaysOf(enemy, settled + 1).stream().filter(EnemyEggDraw.class::isInstance).map(EnemyEggDraw.class::cast)
                .findFirst().orElseThrow();
    }

    @Test
    void theShieldFlaresOnlyOnALargeHit() {
        float large = SHIELD_POINTS * EnemyStateFrameBuilder.LARGE_SHIELD_HIT;

        EnemyEggDraw afterSmallHit = eggAfterHitOf(large - 1);
        EnemyEggDraw afterLargeHit = eggAfterHitOf(large);

        assertThat(afterSmallHit.flash()).isZero();
        assertThat(afterLargeHit.flash()).isPositive();
    }

    @Test
    void aShieldAgainstOneDamageTypeSaysWhichWhileItHoldsAndAsItBreaks() {
        EnemyMob enemy = EnemyFixtures.plainMob(contextWithStraightPath(), 50000, 3);
        enemy.applyEffect(Effect.shield(DamageUnits.ofPoints(SHIELD_POINTS), 100, DamageSink.none())
                .withShieldRestrictedTo(DamageType.MAGIC));
        enemy.doTick(0);

        List<EnemyOverlayDraw> holding = overlaysOf(enemy, 0);
        enemy.takeHit(Damage.magic(DamageUnits.ofPoints(SHIELD_POINTS + 1)), AttackProfile.none());
        enemy.doTick(1);
        List<EnemyOverlayDraw> breaking = overlaysOf(enemy, 1);

        assertThat(holding).filteredOn(EnemyEggDraw.class::isInstance)
                .extracting(draw -> ((EnemyEggDraw) draw).look()).containsExactly(ShieldLook.MAGIC);
        assertThat(breaking).filteredOn(EnemyShieldBreakDraw.class::isInstance)
                .extracting(draw -> ((EnemyShieldBreakDraw) draw).look()).containsExactly(ShieldLook.MAGIC);
    }

    @Test
    void aHiddenEnemysSignsAreFaint() {
        EnemyMob enemy = EnemyFixtures.plainMob(contextWithStraightPath(), 50000, 3);
        enemy.applyEffect(Effect.invisible(100, DamageSink.none()));
        enemy.applyEffect(Effect.shield(DamageUnits.ofPoints(1), 100, DamageSink.none()));
        enemy.applyEffect(Effect.freeze(100, DamageSink.none()));
        enemy.applyEffect(Effect.chill(0.5f, 100, DamageSink.none()));
        enemy.applyEffect(Effect.poison(Damage.magic(1), DamageSink.none()));
        enemy.applyEffect(Effect.tarred(0.4f, 100, DamageSink.none()));
        enemy.applyEffect(Effect.anchored(100, DamageSink.none()));
        enemy.applyEffect(Effect.dazed(100, DamageSink.none()));
        enemy.doTick(0);

        List<EnemyOverlayDraw> overlays = overlaysOf(enemy, EnemyBadgeFrameBuilder.CLOAK_FADE_DURATION_TICKS);

        List<Float> egg = alphasOf(overlays, EnemyEggDraw.class);
        List<Float> ice = alphasOf(overlays, EnemyIceDraw.class);
        List<Float> washes = alphasOf(overlays, EnemyTintDraw.class);
        List<Float> rising = alphasOf(overlays, EnemyEmissionDraw.class);
        List<Float> holds = alphasOf(overlays, EnemyHoldDraw.class);
        assertThat(List.of(egg, ice, washes, rising, holds)).allSatisfy(signs -> assertThat(signs).isNotEmpty()
                .allSatisfy(alpha -> assertThat(alpha).isStrictlyBetween(0f, 1f)));
    }

    private static List<Float> alphasOf(List<EnemyOverlayDraw> overlays, Class<? extends EnemyOverlayDraw> place) {
        return overlays.stream().filter(place::isInstance).map(draw -> switch (draw) {
            case EnemyEggDraw egg -> egg.alpha();
            case EnemyIceDraw ice -> ice.alpha();
            case EnemyTintDraw tint -> tint.alpha();
            case EnemyEmissionDraw emission -> emission.alpha();
            case EnemyHoldDraw hold -> hold.alpha();
            default -> throw new IllegalArgumentException("No sign: " + draw);
        }).toList();
    }
}
