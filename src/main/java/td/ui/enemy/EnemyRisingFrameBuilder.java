package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.ui.paint.MomentLength;
import td.ui.render.EnemyEmissionDraw;
import td.ui.render.EnemyEmissionLook;

import java.util.Set;

/**
 * Describes what rises off a live enemy, or falls from it, while a status runs: one emission each, as strong as the
 * status is. Each returns {@code null} when there is nothing to draw.
 */
final class EnemyRisingFrameBuilder {

    /** How long plus signs keep rising after health is turned back at once. */
    static final int REWIND_HEAL_DURATION_TICKS = MomentLength.SLOW.ticks();
    /** The share of full health a second at which plus signs reach their most. */
    private static final float MOST_HEALING_PER_SECOND = 0.06f;

    private EnemyRisingFrameBuilder() {
    }

    /** Drops falling while it walks, drawn behind the body. */
    static EnemyEmissionDraw bleeding(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at) {
        if (active.contains(EffectKind.BLEEDING)
                && (mob.getX() != mob.appearance().prevX() || mob.getY() != mob.appearance().prevY())) {
            return emission(EnemyEmissionLook.BLEED, at, 1f, at.signAlpha());
        }
        return null;
    }

    static EnemyEmissionDraw poison(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at) {
        return active.contains(EffectKind.POISON)
                ? emission(EnemyEmissionLook.POISON, at, fullness(mob, EffectKind.POISON), at.signAlpha())
                : null;
    }

    static EnemyEmissionDraw chill(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at) {
        return active.contains(EffectKind.CHILL)
                ? emission(EnemyEmissionLook.CHILL, at, fullness(mob, EffectKind.CHILL), at.signAlpha())
                : null;
    }

    /** A burn reveals, so its flames never fade with the cloak. */
    static EnemyEmissionDraw burn(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at) {
        return active.contains(EffectKind.BURN)
                ? emission(EnemyEmissionLook.BURN, at, fullness(mob, EffectKind.BURN), 1f)
                : null;
    }

    static EnemyEmissionDraw soulfire(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at) {
        return active.contains(EffectKind.SOULFIRE)
                ? emission(EnemyEmissionLook.SOULFIRE, at, fullness(mob, EffectKind.SOULFIRE), 1f)
                : null;
    }

    /** Hazard motes rising, as strong as the dose left. */
    static EnemyEmissionDraw irradiated(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at) {
        return active.contains(EffectKind.IRRADIATED)
                ? emission(EnemyEmissionLook.IRRADIATED, at, fullness(mob, EffectKind.IRRADIATED), at.signAlpha())
                : null;
    }

    static EnemyEmissionDraw healing(DefinedEnemyMob mob, EnemyStatusSpot at, int gameTime) {
        float healing = healingAmount(mob, gameTime);
        return healing > 0f ? emission(EnemyEmissionLook.HEAL, at, healing, at.signAlpha()) : null;
    }

    static EnemyEmissionDraw daze(Set<EffectKind> active, EnemyStatusSpot at) {
        return active.contains(EffectKind.DAZED) ? emission(EnemyEmissionLook.DAZE, at, 1f, at.signAlpha()) : null;
    }

    private static EnemyEmissionDraw emission(EnemyEmissionLook look, EnemyStatusSpot at, float amount, float alpha) {
        return new EnemyEmissionDraw(look, at.x(), at.middle(), at.hull(), amount, at.seed(), at.seconds(), alpha);
    }

    /** How full {@code kind}'s pool on {@code mob} is, from {@code 0} for none. */
    static float fullness(DefinedEnemyMob mob, EffectKind kind) {
        return (float) mob.appearance().fullness(kind).orElse(0.0);
    }

    /** How strongly plus signs rise, from {@code 0} for none: at the most for a while after health is turned back. */
    private static float healingAmount(DefinedEnemyMob mob, int gameTime) {
        if (EnemyMomentFrameBuilder.within(mob.moments().ticksSince(Moment.REWIND, gameTime), REWIND_HEAL_DURATION_TICKS)) {
            return 1f;
        }
        return Math.min(1f, mob.appearance().healingPerSecond() / MOST_HEALING_PER_SECOND);
    }
}
