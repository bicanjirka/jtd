package td.ui.enemy;

import td.damage.DamageType;
import td.effect.EffectKind;
import td.effect.IceKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.ui.paint.MomentLength;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyBurstDraw;
import td.ui.render.EnemyBurstLook;
import td.ui.render.EnemyEggDraw;
import td.ui.render.EnemyIceDraw;
import td.ui.render.EnemyShieldBreakDraw;
import td.ui.render.EnemyShieldMouthDraw;
import td.ui.render.EnemyTintDraw;
import td.ui.render.EnemyTintLook;
import td.ui.render.IceLook;
import td.ui.render.ShieldLook;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Describes what a status makes of a live enemy's body: the washes over it, the ice round it, the shield's egg, either
 * breaking, and a daze's sway; and how far what wraps the body reaches, which moves what is stacked above and below
 * it. Each draw returns {@code null} when there is nothing to draw.
 */
final class EnemyStateFrameBuilder {

    static final int SHIELD_FLASH_DURATION_TICKS = MomentLength.BLINK.ticks();
    static final int SHIELD_BREAK_DURATION_TICKS = MomentLength.SHORT.ticks();
    static final int ICE_SHARDS_DURATION_TICKS = MomentLength.SHORT.ticks();
    static final int TOLL_RIPPLE_DURATION_TICKS = MomentLength.BEAT.ticks();
    /** A hit that takes at least this share of the shield's full amount flares its rim; the bar tells every smaller one. */
    static final float LARGE_SHIELD_HIT = 0.25f;
    private static final float DAZE_SWAY_RADIANS = 0.09f;
    private static final float DAZE_SWAY_RATE = 5.5f;
    /** What the egg adds to a body's radius across and up: a share of it, up to a limit so a boss's doesn't cover the lane. */
    private static final float EGG_WIDTH_SHARE = 0.12f;
    private static final float EGG_HEIGHT_SHARE = 0.3f;
    private static final float EGG_MOST_WIDTH = 6f;
    private static final float EGG_MOST_HEIGHT = 8.6f;
    private static final float EGG_MARGIN = 0.5f;
    /** Ice grows with a body up to this radius, then more slowly for the same reason. */
    private static final float ICE_FULL_GROWTH_RADIUS = 12f;
    private static final float ICE_LATER_GROWTH = 0.72f;
    /** How far the egg's bottom sits from the centre, against its top. */
    private static final float EGG_BOTTOM_SHARE = 0.92f;
    /** How close the selection ring keeps to what it snaps around. */
    private static final float SELECTION_RING_MARGIN = 2f;

    private EnemyStateFrameBuilder() {
    }

    /** How far a daze sways the body off its heading, in radians. */
    static double sway(Set<EffectKind> active, EnemyStatusSpot at) {
        return active.contains(EffectKind.DAZED)
                ? Math.sin(at.seconds() * DAZE_SWAY_RATE + at.seed()) * DAZE_SWAY_RADIANS
                : 0.0;
    }

    /** How far the egg reaches either side of the middle of a body of {@code hull}. */
    static float eggWidth(float hull) {
        return hull + Math.min(hull * EGG_WIDTH_SHARE, EGG_MOST_WIDTH) + EGG_MARGIN;
    }

    /** How far the egg reaches above the middle of a body of {@code hull}. */
    static float eggHeight(float hull) {
        return hull + Math.min(hull * EGG_HEIGHT_SHARE, EGG_MOST_HEIGHT) + EGG_MARGIN;
    }

    /** The scale of the ice round a body of {@code hull}. */
    static float iceScale(float hull) {
        return hull <= ICE_FULL_GROWTH_RADIUS ? hull
                : ICE_FULL_GROWTH_RADIUS + (hull - ICE_FULL_GROWTH_RADIUS) * ICE_LATER_GROWTH;
    }

    /** Which block of ice {@code mob} keeps. */
    static int iceVariant(DefinedEnemyMob mob) {
        return (int) Math.floorMod(mob.id(), IceShape.variants());
    }

    /** How far above its middle the crown of flame on a burning {@code mob} reaches, or {@code bare} if that is higher. */
    static float aboveFire(DefinedEnemyMob mob, Set<EffectKind> active, float bare, float hull) {
        float above = bare;
        if (active.contains(EffectKind.BURN)) {
            above = Math.max(above, MarkShape.crownAbove(hull, EnemyRisingFrameBuilder.fullness(mob, EffectKind.BURN)));
        }
        if (active.contains(EffectKind.SOULFIRE)) {
            above = Math.max(above, MarkShape.crownAbove(hull, EnemyRisingFrameBuilder.fullness(mob, EffectKind.SOULFIRE)));
        }
        return above;
    }

    /** How far above its middle what is on the body reaches, from {@code bare} without ice or egg. */
    static float above(Set<EffectKind> active, float bare, int iceVariant, float iceScale, float eggHeight) {
        float above = bare;
        if (active.contains(EffectKind.FREEZE)) {
            above = Math.max(above, IceShape.above(iceVariant, iceScale));
        }
        if (active.contains(EffectKind.SHIELD)) {
            above = Math.max(above, eggHeight);
        }
        return above;
    }

    /** How far below its point what is on the body reaches, from {@code bare} without ice or egg. */
    static float beneath(Set<EffectKind> active, float bare, int iceVariant, float iceScale, float eggHeight) {
        float beneath = bare;
        if (active.contains(EffectKind.FREEZE)) {
            beneath = Math.max(beneath, IceShape.beneath(iceVariant, iceScale));
        }
        if (active.contains(EffectKind.SHIELD)) {
            beneath = Math.max(beneath, eggHeight * EGG_BOTTOM_SHARE);
        }
        return beneath;
    }

    /** How wide a ring round the body must be to clear its ice and its egg, from {@code bare} without them. */
    static float ringRadius(Set<EffectKind> active, float bare, int iceVariant, float iceScale, float eggWidth,
                            float eggHeight) {
        float ringRadius = bare;
        if (active.contains(EffectKind.FREEZE)) {
            ringRadius = Math.max(ringRadius, IceShape.reach(iceVariant, iceScale) + SELECTION_RING_MARGIN);
        }
        if (active.contains(EffectKind.SHIELD)) {
            ringRadius = Math.max(ringRadius, Math.max(eggWidth, eggHeight) + SELECTION_RING_MARGIN);
        }
        return ringRadius;
    }

    /** How far the outermost thing round the body reaches one way: its {@code egg}, reaching {@code eggReach}, its ice, or the body, {@code bare}. */
    static float wrapEdge(Set<EffectKind> active, float bare, float iceScale, EnemyEggDraw egg, float eggReach) {
        float iced = active.contains(EffectKind.FREEZE) ? Math.max(bare, IceShape.radius(iceScale)) : bare;
        return egg == null ? iced : Math.max(iced, eggReach);
    }

    static EnemyTintDraw poisoned(DefinedEnemyMob mob, Set<EffectKind> active, EnemyBodyDraw body, EnemyStatusSpot at) {
        return active.contains(EffectKind.POISON)
                ? new EnemyTintDraw(body, EnemyTintLook.POISON, 1f,
                        at.signAlpha() * (1f - SignNews.ending(mob, EffectKind.POISON)))
                : null;
    }

    /**
     * The tint the ice lays on the body it holds, fading as the top of the ice melts while {@code thaw}, the ice's
     * breaking or {@code null}, runs.
     */
    static EnemyTintDraw frozen(DefinedEnemyMob mob, Set<EffectKind> active, EnemyBodyDraw body, EnemyStatusSpot at,
                                EnemyBurstDraw thaw) {
        float left = active.contains(EffectKind.FREEZE) ? 1f : thaw == null ? 0f : IceShape.topLeft(thaw.progress());
        return left > 0f ? new EnemyTintDraw(body, tintOf(mob.appearance().lastIce()), 1f, at.signAlpha() * left) : null;
    }

    static EnemyIceDraw ice(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at, int iceVariant,
                            float iceScale) {
        return active.contains(EffectKind.FREEZE)
                ? new EnemyIceDraw(iceLookOf(mob.appearance().lastIce()), at.x(), at.middle(), iceScale, iceVariant,
                        at.seed(), at.seconds(), at.signAlpha())
                : null;
    }

    static EnemyEggDraw egg(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at, float eggWidth,
                            float eggHeight, int gameTime, double interpolationAlpha, float covered) {
        return active.contains(EffectKind.SHIELD) && covered < 1f && !BossFrameBuilder.showsShield(mob)
                ? new EnemyEggDraw(shieldLook(mob.appearance().shield().only()), at.x(), at.middle(), eggWidth, eggHeight,
                        SignNews.settled(mob.moments().ticksSinceEffectGained(EffectKind.SHIELD, gameTime), interpolationAlpha),
                        shieldFlash(mob, gameTime, interpolationAlpha), at.seed(),
                        at.seconds(), at.signAlpha() * (1f - covered) * (1f - SignNews.ending(mob, EffectKind.SHIELD)))
                : null;
    }

    /** The far side of {@code egg} while it is open, none once it has closed. */
    static EnemyShieldMouthDraw mouth(EnemyEggDraw egg) {
        return egg == null || egg.closed() >= 1f ? null : new EnemyShieldMouthDraw(egg);
    }

    /** The egg flying apart, for a moment after the shield broke. */
    static EnemyShieldBreakDraw shieldBreak(DefinedEnemyMob mob, EnemyStatusSpot at, float eggWidth, float eggHeight,
                                            int gameTime, double interpolationAlpha) {
        OptionalInt broken = mob.moments().ticksSince(Moment.SHIELD_BROKEN, gameTime);
        if (EnemyMomentFrameBuilder.within(broken, SHIELD_BREAK_DURATION_TICKS) && !BossFrameBuilder.showsShield(mob)) {
            return new EnemyShieldBreakDraw(shieldLook(mob.appearance().lastShieldHit().only()), at.x(), at.middle(), eggWidth, eggHeight,
                    (float) (broken.getAsInt() + interpolationAlpha) / SHIELD_BREAK_DURATION_TICKS, at.seed(), at.signAlpha());
        }
        return null;
    }

    /** The ice breaking along its facets, for a moment after it thawed, its pieces falling to {@code mob}'s feet. */
    static EnemyBurstDraw thaw(DefinedEnemyMob mob, Set<EffectKind> active, EnemyStatusSpot at, float eggWidth,
                               float eggHeight, int gameTime, double interpolationAlpha) {
        OptionalInt thawed = mob.moments().effectLostWithin(EffectKind.FREEZE, gameTime, ICE_SHARDS_DURATION_TICKS);
        if (thawed.isPresent() && !active.contains(EffectKind.FREEZE)) {
            return new EnemyBurstDraw(shardsOf(mob.appearance().lastIce()), at.x(), at.middle(),
                    IceShape.radius(iceScale(at.hull())), (float) mob.getY() - at.middle(),
                    (float) (thawed.getAsInt() + interpolationAlpha) / ICE_SHARDS_DURATION_TICKS, iceVariant(mob),
                    at.signAlpha());
        }
        return null;
    }

    /** A ripple running out over the ground from {@code mob}'s feet {@code footY}, for a moment after it gained a stack of Toll. */
    static EnemyBurstDraw tollRipple(DefinedEnemyMob mob, EnemyStatusSpot at, float footY, int gameTime,
                                     double interpolationAlpha) {
        OptionalInt rang = mob.moments().ticksSinceStackGained(EffectKind.TOLL, gameTime);
        if (EnemyMomentFrameBuilder.within(rang, TOLL_RIPPLE_DURATION_TICKS)) {
            return new EnemyBurstDraw(EnemyBurstLook.TOLL_RIPPLE, at.x(), footY, at.hull(), at.hull(),
                    (float) (rang.getAsInt() + interpolationAlpha) / TOLL_RIPPLE_DURATION_TICKS, at.seed(),
                    at.signAlpha());
        }
        return null;
    }

    /** How bright the egg's rim flares: only after a large hit, the bar alone telling every smaller one. */
    private static float shieldFlash(DefinedEnemyMob mob, int gameTime, double interpolationAlpha) {
        OptionalInt hit = mob.moments().ticksSince(Moment.SHIELD_HIT, gameTime);
        return mob.appearance().lastShieldHit().share() >= LARGE_SHIELD_HIT
                && EnemyMomentFrameBuilder.within(hit, SHIELD_FLASH_DURATION_TICKS)
                ? Math.max(0f, 1f - (float) (hit.getAsInt() + interpolationAlpha) / SHIELD_FLASH_DURATION_TICKS)
                : 0f;
    }

    /** The look of a shield that takes {@code only} one type of damage, or both. */
    private static ShieldLook shieldLook(Optional<DamageType> only) {
        if (only.isEmpty()) {
            return ShieldLook.ANY;
        }
        return switch (only.get()) {
            case PHYSICAL -> ShieldLook.PHYSICAL;
            case MAGIC -> ShieldLook.MAGIC;
        };
    }

    private static IceLook iceLookOf(IceKind ice) {
        return switch (ice) {
            case FROST -> IceLook.FROST;
            case RUBY -> IceLook.RUBY;
            case SHADE -> IceLook.SHADE;
        };
    }

    private static EnemyTintLook tintOf(IceKind ice) {
        return switch (ice) {
            case FROST -> EnemyTintLook.FREEZE;
            case RUBY -> EnemyTintLook.RUBY_FREEZE;
            case SHADE -> EnemyTintLook.SHADE_FREEZE;
        };
    }

    private static EnemyBurstLook shardsOf(IceKind ice) {
        return switch (ice) {
            case FROST -> EnemyBurstLook.ICE_SHARDS;
            case RUBY -> EnemyBurstLook.RUBY_SHARDS;
            case SHADE -> EnemyBurstLook.SHADE_SHARDS;
        };
    }
}
