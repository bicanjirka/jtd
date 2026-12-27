package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.AbilityCast;
import td.enemy.CastFamily;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPhase;
import td.ui.paint.MomentLength;
import td.ui.render.ArrivalDraw;
import td.ui.render.AuraBreathDraw;
import td.ui.render.CastGatherDraw;
import td.ui.render.CastLook;
import td.ui.render.CastReleaseDraw;
import td.ui.render.CritSparkDraw;
import td.ui.render.MarkerLook;
import td.ui.render.MissMarkDraw;
import td.ui.render.ShovedDraw;

import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what just happened to an enemy, each for a moment: an ability it gathers and releases, its aura breathing,
 * its arrival by a spawn, a crit on it and a hit it dodged. Each returns {@code null} when there is nothing to draw.
 */
final class EnemyMomentFrameBuilder {

    static final int CRIT_SPARK_DURATION_TICKS = MomentLength.SHORT.ticks();
    static final int MISS_MARK_DURATION_TICKS = MomentLength.BEAT.ticks();
    static final int CAST_RELEASE_DURATION_TICKS = MomentLength.BEAT.ticks();
    static final int SHOVED_DURATION_TICKS = MomentLength.LONG.ticks();
    static final int ARRIVAL_DURATION_TICKS = MomentLength.SHORT.ticks();
    /** The way a crit bursts off the body and how far to either side of it that varies, in radians. */
    private static final float CRIT_TOWARD = -0.38f;
    private static final float CRIT_VARIES = 0.2f;
    /** How far a release with no reach of its own rings out, relative to the body: round it, not out among its allies. */
    private static final float SELF_RELEASE_RADIUS_FRACTION = 2.4f;
    /** How often an aura breathes, and how long one breath takes, on the wall clock. */
    private static final float BREATH_PERIOD_SECONDS = 6f;
    private static final float BREATH_SECONDS = 1.6f;
    /** Spreads neighbouring ids' breaths over the period, so a lane of auras never breathes in step. */
    private static final double BREATH_PHASE_SPREAD = 0.618034;
    /** How far a body that dodged turns away, at the most. */
    private static final double MISS_LEAN_RADIANS = 0.25;

    private EnemyMomentFrameBuilder() {
    }

    /**
     * An ability it just released, in the colour of what it gave and told by its family's pieces; drawn where it
     * stood when it released it, a corpse or the enemy that replaced it included, as strongly as {@code alpha}: a hidden
     * caster's as faint as its other signs.
     */
    static CastReleaseDraw release(DefinedEnemyMob mob, float x, float y, float scale, int gameTime, double interpolationAlpha,
            float alpha, float seed) {
        Optional<AbilityCast> last = mob.moments().lastAbilityCast();
        // The turn a cast came with shows it; held still there, its ring would only hang, or come long after the fall.
        MobPhase phase = mob.appearance().phase();
        if (last.isEmpty() || phase.turnShare() < 1f || phase.fellStill()) {
            return null;
        }
        AbilityCast cast = last.get();
        int since = gameTime - cast.tick();
        if (since < 0 || since > CAST_RELEASE_DURATION_TICKS) {
            return null;
        }
        // One that answers its own walk is told by what is seen of that: it closes over, opens, or its lamp lights all it blinds.
        if (isAt(mob, Moment.CAME_BACK, gameTime, since) || isAt(mob, Moment.HALF_WAY, gameTime, since)) {
            return null;
        }
        float radius = cast.radius() > 0 ? cast.radius() : scale * SELF_RELEASE_RADIUS_FRACTION;
        CastLook look = lookFor(cast.family());
        return new CastReleaseDraw(look, x, y, radius, (float) (since + interpolationAlpha) / CAST_RELEASE_DURATION_TICKS,
                colorOf(cast.gives(), look), alpha, seed);
    }

    private static boolean isAt(DefinedEnemyMob mob, Moment moment, int gameTime, int since) {
        OptionalInt ago = mob.moments().ticksSince(moment, gameTime);
        return ago.isPresent() && ago.getAsInt() == since;
    }

    /** The gathering on a caster winding up an ability, faint while it hides. */
    static CastGatherDraw gather(DefinedEnemyMob mob, EnemyStatusSpot at, int gameTime, double interpolationAlpha) {
        Optional<CastWindUp> now = mob.moments().casting().windUp();
        if (now.isEmpty()) {
            return null;
        }
        CastWindUp windUp = now.get();
        CastLook look = lookFor(windUp.family());
        return new CastGatherDraw(look, colorOf(windUp.gives(), look), at.x(), at.middle(),
                mob.moments().casting().woundUpAt(gameTime, interpolationAlpha), at.signAlpha(), at.seed());
    }

    /**
     * A breath of an aura {@code radius} pixels round {@code x, y} in {@code look}, if one is breathing at
     * {@code seconds}, as strongly as {@code alpha}; each caster, by its {@code id}, keeps its own phase.
     */
    static AuraBreathDraw breath(MarkerLook look, float x, float y, float radius, long id, float seconds, float alpha) {
        float progress = breathProgress(id, seconds);
        return progress < 0f ? null : new AuraBreathDraw(look, x, y, radius, progress, alpha);
    }

    /** How far through a breath the aura of the caster {@code id} is at {@code seconds}, 0 to 1; negative between. */
    static float breathProgress(long id, double seconds) {
        double phase = id * BREATH_PHASE_SPREAD % 1.0 * BREATH_PERIOD_SECONDS;
        float into = (float) ((seconds + phase) % BREATH_PERIOD_SECONDS);
        return into < 0f || into >= BREATH_SECONDS ? -1f : into / BREATH_SECONDS;
    }

    /** Streaks of wind behind it where an ally's gust just carried it, its art's centre at {@code x, middle}. */
    static ShovedDraw shoved(DefinedEnemyMob mob, float x, float middle, float scale, double heading, int gameTime,
            double interpolationAlpha) {
        OptionalInt shoved = mob.moments().ticksSince(Moment.SHOVED, gameTime);
        if (!within(shoved, SHOVED_DURATION_TICKS)) {
            return null;
        }
        return new ShovedDraw(x, middle, scale, heading, (float) (shoved.getAsInt() + interpolationAlpha) / SHOVED_DURATION_TICKS);
    }

    /** The mark of an enemy that arrived by an ability, its art's middle at {@code x, y}. */
    static ArrivalDraw arrival(DefinedEnemyMob mob, float x, float y, float scale, int gameTime, double interpolationAlpha) {
        OptionalInt spawned = mob.moments().ticksSince(Moment.ABILITY_SPAWN, gameTime);
        if (!within(spawned, ARRIVAL_DURATION_TICKS)) {
            return null;
        }
        return new ArrivalDraw(x, y, scale, (float) (spawned.getAsInt() + interpolationAlpha) / ARRIVAL_DURATION_TICKS);
    }

    /** A crit's burst off what reaches {@code wide} to either side of {@code x, y} and {@code high} above it, up and toward its right, where no sign of the enemy's stands. */
    static CritSparkDraw critSpark(DefinedEnemyMob mob, float x, float y, float wide, float high, int gameTime,
            double interpolationAlpha) {
        OptionalInt crit = mob.moments().ticksSince(Moment.CRITICAL_HIT, gameTime);
        if (!within(crit, CRIT_SPARK_DURATION_TICKS)) {
            return null;
        }
        return new CritSparkDraw(x, y, wide, high, mob.cellSize(), critToward(mob.id(), gameTime - crit.getAsInt()),
                (float) (crit.getAsInt() + interpolationAlpha) / CRIT_SPARK_DURATION_TICKS);
    }

    /** Beside the body, since the badge and whatever an effect draws fill the space above it. */
    static MissMarkDraw missMark(DefinedEnemyMob mob, float x, float y, float radius, int gameTime,
            double interpolationAlpha) {
        OptionalInt dodged = mob.moments().ticksSince(Moment.DODGE, gameTime);
        if (!within(dodged, MISS_MARK_DURATION_TICKS)) {
            return null;
        }
        return new MissMarkDraw(x, y, radius, mob.cellSize(),
                (float) (dodged.getAsInt() + interpolationAlpha) / MISS_MARK_DURATION_TICKS);
    }

    /** How far its body turns away from a hit it dodged: out and back within the first half of the miss's moment. */
    static double missLean(DefinedEnemyMob mob, int gameTime) {
        OptionalInt dodged = mob.moments().ticksSince(Moment.DODGE, gameTime);
        if (!within(dodged, MISS_MARK_DURATION_TICKS)) {
            return 0.0;
        }
        double progress = (double) dodged.getAsInt() / MISS_MARK_DURATION_TICKS;
        return Math.sin(Math.min(1.0, progress * 2) * Math.PI) * MISS_LEAN_RADIANS;
    }

    /** Which way a crit bursts, from the enemy and the moment alone, so no draw of it can touch a game's results. */
    private static float critToward(long id, int tick) {
        long mixed = (id * 0x9E3779B97F4A7C15L) ^ (tick * 0xC2B2AE3D27D4EB4FL);
        float share = ((mixed ^ (mixed >>> 29)) & Long.MAX_VALUE) % 1000 / 1000f;
        return CRIT_TOWARD + CRIT_VARIES * (share * 2 - 1);
    }

    /**
     * Whether {@code since} happened no more than {@code ticks} ago. Plain branches, not a lambda per query: a
     * capturing lambda is built even when nothing happened, for every enemy every frame.
     */
    static boolean within(OptionalInt since, int ticks) {
        return since.isPresent() && since.getAsInt() <= ticks;
    }

    /**
     * The status a cast gives, whose colour it takes; for one that gives none, a stand-in that only a family that gives
     * a status would read, the others having a colour of their own.
     */
    private static MarkerLook colorOf(Optional<EffectKind> gives, CastLook look) {
        if (gives.isPresent()) {
            return EffectMarkerLooks.of(gives.get());
        }
        return switch (look) {
            case HEAL -> MarkerLook.HEAL;
            case WARD -> MarkerLook.SHIELD;
            case BOON -> MarkerLook.SPRINTING;
            case SUMMON, SHOVE, REWIND -> MarkerLook.SPAWN_BURST;
            case HEX -> MarkerLook.DISRUPTION;
            case FROST -> MarkerLook.FREEZE;
        };
    }

    private static CastLook lookFor(CastFamily family) {
        return switch (family) {
            case HEAL -> CastLook.HEAL;
            case WARD -> CastLook.WARD;
            case BOON -> CastLook.BOON;
            case SUMMON -> CastLook.SUMMON;
            case SHOVE -> CastLook.SHOVE;
            case REWIND -> CastLook.REWIND;
            case HEX -> CastLook.HEX;
            case FROST -> CastLook.FROST;
        };
    }
}
