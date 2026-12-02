package td.ui.enemy;

import td.enemy.AbilityCast;
import td.enemy.CastFamily;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.ui.paint.MomentLength;
import td.ui.render.CastLook;
import td.ui.render.CastReleaseDraw;
import td.ui.render.CritSparkDraw;
import td.ui.render.EffectPulseDraw;
import td.ui.render.MarkerLook;
import td.ui.render.MissMarkDraw;

import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what just happened to an enemy, each for a moment: an ability it released, its arrival by a spawn, a crit
 * on it and a hit it dodged. Each returns {@code null} when there is nothing to draw.
 */
final class EnemyMomentFrameBuilder {

    static final int CRIT_SPARK_DURATION_TICKS = MomentLength.SHORT.ticks();
    static final int MISS_MARK_DURATION_TICKS = MomentLength.BEAT.ticks();
    static final int CAST_RELEASE_DURATION_TICKS = MomentLength.BEAT.ticks();
    static final int SPAWN_BURST_DURATION_TICKS = MomentLength.SHORT.ticks();
    /** A share of a cell, the same on every enemy, so a crit grows and shrinks with the board. */
    private static final float CRIT_SPARK_CELLS = 0.25f;
    /** How far a release with no reach of its own rings out, relative to the body. */
    private static final float SELF_RELEASE_RADIUS_FRACTION = 1.6f;
    /** Larger than a release's: it marks a new mob, not a change on an existing one. */
    private static final float SPAWN_BURST_RADIUS_FRACTION = 2.2f;

    private EnemyMomentFrameBuilder() {
    }

    /** The ring of an ability it just released, shaped by what it does. */
    static CastReleaseDraw release(DefinedEnemyMob mob, float x, float y, float scale, int gameTime) {
        Optional<AbilityCast> last = mob.moments().lastAbilityCast();
        if (last.isEmpty()) {
            return null;
        }
        AbilityCast cast = last.get();
        int since = gameTime - cast.tick();
        if (since < 0 || since > CAST_RELEASE_DURATION_TICKS) {
            return null;
        }
        // A zero radius would draw an invisible ring.
        float radius = cast.radius() > 0 ? cast.radius() : scale * SELF_RELEASE_RADIUS_FRACTION;
        CastLook look = lookFor(cast.family());
        return new CastReleaseDraw(look, x, y, radius, scale, (float) since / CAST_RELEASE_DURATION_TICKS,
                colorOf(look), cast.radius() > 0);
    }

    /** A burst where it arrived by an ability spawn. */
    static EffectPulseDraw spawnBurst(DefinedEnemyMob mob, float x, float y, float scale, int gameTime) {
        OptionalInt spawned = mob.moments().ticksSince(Moment.ABILITY_SPAWN, gameTime);
        if (!within(spawned, SPAWN_BURST_DURATION_TICKS)) {
            return null;
        }
        return new EffectPulseDraw(MarkerLook.SPAWN_BURST, x, y, scale * SPAWN_BURST_RADIUS_FRACTION,
                (float) spawned.getAsInt() / SPAWN_BURST_DURATION_TICKS);
    }

    static CritSparkDraw critSpark(DefinedEnemyMob mob, float x, float y, int gameTime) {
        OptionalInt crit = mob.moments().ticksSince(Moment.CRITICAL_HIT, gameTime);
        if (!within(crit, CRIT_SPARK_DURATION_TICKS)) {
            return null;
        }
        return new CritSparkDraw(MarkerLook.CRIT_SPARK, x, y, mob.cellSize() * CRIT_SPARK_CELLS,
                sparkRotation(mob.id(), gameTime - crit.getAsInt()), (float) crit.getAsInt() / CRIT_SPARK_DURATION_TICKS);
    }

    /** Beside the body, since the badge and whatever an effect draws fill the space above it. */
    static MissMarkDraw missMark(DefinedEnemyMob mob, float rightOfBody, float y, int gameTime) {
        OptionalInt dodged = mob.moments().ticksSince(Moment.DODGE, gameTime);
        if (!within(dodged, MISS_MARK_DURATION_TICKS)) {
            return null;
        }
        return new MissMarkDraw(rightOfBody, y, (float) dodged.getAsInt() / MISS_MARK_DURATION_TICKS);
    }

    /** How a crit's star is turned, from the enemy and the moment alone, so no draw of it can touch a game's results. */
    private static float sparkRotation(long id, int tick) {
        long mixed = (id * 0x9E3779B97F4A7C15L) ^ (tick * 0xC2B2AE3D27D4EB4FL);
        return ((mixed ^ (mixed >>> 29)) & Long.MAX_VALUE) % 628 / 100f;
    }

    /**
     * Whether {@code since} happened no more than {@code ticks} ago. Plain branches, not a lambda per query: a
     * capturing lambda is built even when nothing happened, for every enemy every frame.
     */
    static boolean within(OptionalInt since, int ticks) {
        return since.isPresent() && since.getAsInt() <= ticks;
    }

    /** The colour a cast's release carries: the status colour nearest its own. */
    private static MarkerLook colorOf(CastLook look) {
        return switch (look) {
            case HEAL, REWIND -> MarkerLook.HEAL;
            case WARD -> MarkerLook.SHIELD;
            case BOON, SHOVE -> MarkerLook.SPRINTING;
            case SUMMON -> MarkerLook.SPAWN_BURST;
            case HEX -> MarkerLook.DISRUPTION;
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
        };
    }
}
