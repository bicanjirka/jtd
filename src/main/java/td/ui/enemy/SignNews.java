package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.ui.paint.MomentLength;

import java.util.OptionalInt;

/**
 * Whether a status on an enemy is news, for every sign of it: it pops for a moment as it lands and fades as it runs
 * out, so what is new is seen and what is old stays calm.
 */
final class SignNews {

    /** How much larger a sign is the moment its status lands. */
    static final float POP_SWELL = 0.5f;
    /** The share of its clock left at which a sign starts fading out. */
    private static final float FADING_SHARE = 0.25f;

    private SignNews() {
    }

    /** How far {@code kind}'s landing on {@code mob} has run: 1 the moment it lands, 0 once it has settled. */
    static float landing(DefinedEnemyMob mob, EffectKind kind, int gameTime) {
        return 1f - settled(mob.moments().ticksSinceEffectGained(kind, gameTime));
    }

    /** How far a landing {@code sinceGained} ticks ago has run: it pops for a moment, then settles at 1. */
    static float settled(OptionalInt sinceGained) {
        return settled(sinceGained, 0);
    }

    /** {@link #settled(OptionalInt)} at {@code interpolationAlpha} of the way through the tick, for what moves as it lands. */
    static float settled(OptionalInt sinceGained, double interpolationAlpha) {
        float quick = MomentLength.QUICK.ticks();
        return sinceGained.isPresent() ? (float) Math.clamp((sinceGained.getAsInt() + interpolationAlpha) / quick, 0, 1) : 1f;
    }

    /** How far {@code kind}'s going on {@code mob} has run: 0 while it stays, 1 as it ends. */
    static float ending(DefinedEnemyMob mob, EffectKind kind) {
        return ending(kind, mob.effectStacks(kind), mob.appearance().timeLeftShare(kind));
    }

    /**
     * How far a status's going has run with {@code timeLeftShare} of its clock left: one about to end fades out; a stack
     * about to drop off a count that goes on does not.
     */
    static float ending(EffectKind kind, int stacks, float timeLeftShare) {
        if (kind.maxStacks() > 0 && stacks > 1) {
            return 0f;
        }
        return timeLeftShare >= FADING_SHARE ? 0f : 1f - Math.max(0f, timeLeftShare) / FADING_SHARE;
    }

    /** How large a sign shows while its status lands, {@code landing} of the way from the moment it did. */
    static float swell(float landing) {
        return 1f + POP_SWELL * landing;
    }
}
