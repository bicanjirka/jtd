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
 * status is, swelling for a moment as the status lands and fading as it runs out. Each returns {@code null} when there
 * is nothing to draw.
 */
final class EnemyRisingFrameBuilder {

    /** How long plus signs keep rising after health is turned back at once. */
    static final int REWIND_HEAL_DURATION_TICKS = MomentLength.SLOW.ticks();
    /** The share of full health a second at which plus signs reach their most. */
    private static final float MOST_HEALING_PER_SECOND = 0.06f;

    /** From this many Bleeds on, the drops fall at their densest. */
    private static final float MOST_BLEEDS_SHOWN = 4f;
    /** How far aside a fire's mark stands when both fires burn, as a share of the enemy's size. */
    private static final float BESIDE = 0.42f;

    private EnemyRisingFrameBuilder() {
    }

    /** Drops falling while it walks, more of them the more it bleeds, drawn behind the body. */
    static EnemyEmissionDraw bleeding(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at, int gameTime, double interpolationAlpha) {
        if (active.contains(EffectKind.BLEEDING)
                && (mob.getX() != mob.appearance().prevX() || mob.getY() != mob.appearance().prevY())) {
            return emission(EnemyEmissionLook.BLEED, mob, EffectKind.BLEEDING, at,
                    Math.min(1f, mob.effectStacks(EffectKind.BLEEDING) / MOST_BLEEDS_SHOWN), at.signAlpha(), gameTime, interpolationAlpha);
        }
        return null;
    }

    static EnemyEmissionDraw poison(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at, int gameTime, double interpolationAlpha) {
        return active.contains(EffectKind.POISON)
                ? emission(EnemyEmissionLook.POISON, mob, EffectKind.POISON, at, fullness(mob, EffectKind.POISON),
                        at.signAlpha(), gameTime, interpolationAlpha)
                : null;
    }

    /** A burn reveals, so its flames never fade with the cloak. */
    static EnemyEmissionDraw burn(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at, int gameTime, double interpolationAlpha) {
        return active.contains(EffectKind.BURN)
                ? emission(EnemyEmissionLook.BURN, mob, EffectKind.BURN, at, fullness(mob, EffectKind.BURN), 1f,
                        gameTime, interpolationAlpha, -aside(mob, active, EffectKind.SOULFIRE, at, gameTime, interpolationAlpha))
                : null;
    }

    static EnemyEmissionDraw soulfire(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at, int gameTime, double interpolationAlpha) {
        return active.contains(EffectKind.SOULFIRE)
                ? emission(EnemyEmissionLook.SOULFIRE, mob, EffectKind.SOULFIRE, at, fullness(mob, EffectKind.SOULFIRE), 1f,
                        gameTime, interpolationAlpha, aside(mob, active, EffectKind.BURN, at, gameTime, interpolationAlpha))
                : null;
    }

    /** Hazard motes rising, as strong as the dose left. */
    static EnemyEmissionDraw irradiated(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at, int gameTime, double interpolationAlpha) {
        return active.contains(EffectKind.IRRADIATED)
                ? emission(EnemyEmissionLook.IRRADIATED, mob, EffectKind.IRRADIATED, at,
                        fullness(mob, EffectKind.IRRADIATED), at.signAlpha(), gameTime, interpolationAlpha)
                : null;
    }

    static EnemyEmissionDraw healing(DefinedEnemyMob mob, EnemyStatusSpot at, int gameTime, double interpolationAlpha) {
        float healing = healingAmount(mob, gameTime);
        return healing > 0f
                ? emission(EnemyEmissionLook.HEAL, mob, EffectKind.HEAL, at, healing, at.signAlpha(), gameTime, interpolationAlpha)
                : null;
    }

    /** The stars of a daze that has {@code come} so far over it, from 0 to 1. */
    static EnemyEmissionDraw daze(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at, float come, int gameTime, double interpolationAlpha) {
        return active.contains(EffectKind.DAZED) && come > 0f
                ? emission(EnemyEmissionLook.DAZE, mob, EffectKind.DAZED, at, 1f, come * at.signAlpha(), gameTime, interpolationAlpha)
                : null;
    }

    /** How far a fire's mark stands aside for {@code other}, gliding as that one lands and as it runs out. */
    private static float aside(DefinedEnemyMob mob, Set<EffectKind> active, EffectKind other, EnemyStatusSpot at, int gameTime, double interpolationAlpha) {
        return active.contains(other)
                ? BESIDE * at.hull() * (1f - SignNews.landing(mob, other, gameTime, interpolationAlpha)) * (1f - SignNews.ending(mob, other)) : 0f;
    }

    /** {@code kind}'s emission in its own place, {@link #emission} {@code aside} of it. */
    private static EnemyEmissionDraw emission(EnemyEmissionLook look, DefinedEnemyMob mob, EffectKind kind,
            EnemyStatusSpot at, float amount, float alpha, int gameTime, double interpolationAlpha) {
        return emission(look, mob, kind, at, amount, alpha, gameTime, interpolationAlpha, 0f);
    }

    /** {@code kind}'s emission, swollen while it lands and fading as it runs out. */
    private static EnemyEmissionDraw emission(EnemyEmissionLook look, DefinedEnemyMob mob, EffectKind kind,
            EnemyStatusSpot at, float amount, float alpha, int gameTime, double interpolationAlpha, float aside) {
        float scale = at.hull() * SignNews.swell(SignNews.landing(mob, kind, gameTime, interpolationAlpha));
        return new EnemyEmissionDraw(look, at.x() + aside, at.middle(), mob.appearance().headingRadians(), scale, amount, at.seed(), at.seconds(),
                alpha * (1f - SignNews.ending(mob, kind)));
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
