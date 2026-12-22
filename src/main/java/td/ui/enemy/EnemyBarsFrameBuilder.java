package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.CastEnd;
import td.enemy.CastFamily;
import td.enemy.CastStance;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobCrossingStops;
import td.enemy.MobMoments;
import td.enemy.MobPhase;
import td.enemy.MobShedding;
import td.enemy.PhaseTurn;
import td.ui.paint.MomentLength;
import td.ui.render.EnemyBarLook;
import td.ui.render.EnemyBarsDraw;
import td.ui.render.MarkerLook;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Describes the bars under an enemy: what its shields hold, its health once hurt, shielded or in a fight, and what it is casting,
 * with the moment a cast was released or broken; and beside a boss's health, the phases of its fight.
 */
final class EnemyBarsFrameBuilder {

    static final int CAST_FLASH_TICKS = MomentLength.BLINK.ticks();
    static final int CAST_DRAIN_TICKS = MomentLength.BEAT.ticks();
    private static final int SEAL_TICKS = MomentLength.BEAT.ticks();
    private static final float SEAL_TURN_SHARE = 0.15f;
    /** How near a lock health counts as up against it. */
    private static final float SEAL_NEAR = 0.005f;
    private static final float SHIELD_BAR_MIN_FILL = 0.08f;
    /**
     * A bar's width against the body's scale, narrower than the body so neighbours' bars stay apart, and the least it may
     * be: a bar under a tiny body must still read.
     */
    private static final float BAR_WIDTH_SCALE_FRACTION = 1.5f;
    private static final float BOSS_BAR_WIDTH_SCALE_FRACTION = 3.2f;
    private static final float BAR_MIN_WIDTH = 7f;

    private EnemyBarsFrameBuilder() {
    }

    /**
     * The one place that decides which bars an enemy shows, at its still scale so they ignore a pulse, its health with
     * the part {@code doomed}, a share of its full health, is to take; {@code null} when it shows none.
     */
    static EnemyBarsDraw bars(DefinedEnemyMob mob, float x, float top, float scale, float visibility, int gameTime,
                              double interpolationAlpha, float doomed) {
        float health = mob.getHealthFraction();
        // A boss shows its bar from the first, with the phases it has ahead.
        boolean showsHealth = health < 1f || doomed > 0f || mob.appearance().phase().isFight();
        boolean shielded = mob.hasEffect(EffectKind.SHIELD);
        EnemyBarsDraw.Bar cast = castBar(mob, gameTime, interpolationAlpha);
        if (!showsHealth && !shielded && cast == null) {
            return null;
        }
        List<EnemyBarsDraw.Bar> bars = new ArrayList<>(3);
        if (showsHealth || shielded) {
            // a shield shows under the health it guards, both on one scale
            EnemyBarsDraw.Bar bar = healthBar(mob, health, gameTime, interpolationAlpha);
            bars.add(doomed > 0f ? bar.withDoom(new EnemyBarsDraw.Doom(Math.min(doomed, health), doomed >= health)) : bar);
        }
        if (shielded) {
            bars.add(shieldBar(mob));
        }
        EnemyBarsDraw.Bar heir = heirBar(mob);
        if (heir != null) {
            bars.add(heir);
        }
        if (cast != null) {
            bars.add(cast);
        }
        MobPhase phase = mob.appearance().phase();
        float width = scale * (phase.isFight() ? BOSS_BAR_WIDTH_SCALE_FRACTION : BAR_WIDTH_SCALE_FRACTION);
        // A body whose fight has one phase has nothing to count: a single dot says nothing.
        EnemyBarsDraw.PhaseDots dots = phase.isFight() && phase.count() > 1
                ? new EnemyBarsDraw.PhaseDots(phase.count(), phase.shown() + 1)
                : EnemyBarsDraw.PhaseDots.none();
        return new EnemyBarsDraw(x, top, Math.max(BAR_MIN_WIDTH, width), visibility, bars, dots);
    }

    private static EnemyBarsDraw.Bar healthBar(DefinedEnemyMob mob, float health, int gameTime, double interpolationAlpha) {
        OptionalDouble backTo = mob.appearance().turnsBackTo();
        EnemyBarsDraw.Bar plain = new EnemyBarsDraw.Bar(EnemyBarLook.HEALTH, health);
        EnemyBarsDraw.Bar bar = backTo.isPresent() ? plain.withBackTo(backTo) : plain;
        List<Float> ahead = withSheddingAhead(mob, mob.appearance().phase().marksAhead());
        EnemyBarsDraw.Bar notched = ahead.isEmpty() ? bar : bar.withNotches(ahead);
        OptionalDouble sealed = mob.appearance().phase().sealedAt();
        if (sealed.isEmpty()) {
            return notched;
        }
        float at = (float) sealed.getAsDouble();
        return notched.withSeal(new EnemyBarsDraw.Seal(at, sealPressed(mob, gameTime, interpolationAlpha), health >= at - SEAL_NEAR));
    }

    /** {@code marks}, and for a body that sheds by parts of its health, the mark of each part it has yet to shed for. */
    private static List<Float> withSheddingAhead(DefinedEnemyMob mob, List<Float> marks) {
        Optional<MobShedding> shedding = mob.appearance().mechanic(MobShedding.class);
        if (shedding.isEmpty()) {
            return marks;
        }
        int parts = shedding.get().parts();
        List<Float> ahead = new ArrayList<>(marks);
        for (int part = parts - 1 - shedding.get().shed(); part >= 1; part--) {
            ahead.add((float) part / parts);
        }
        return ahead;
    }

    /** How far the lock of the phase it shows has come down, in play or while the game stands still. */
    private static float sealPressed(DefinedEnemyMob mob, int gameTime, double interpolationAlpha) {
        MobPhase phase = mob.appearance().phase();
        if (phase.turnShare() < PhaseTurn.BREAK_SHARE) {
            return 1f;
        }
        if (phase.turnShare() < 1f) {
            return Math.min(1f, (phase.turnShare() - PhaseTurn.BREAK_SHARE) / SEAL_TURN_SHARE);
        }
        OptionalInt since = mob.moments().ticksSince(MobMoments.Moment.PHASE_BEGAN, gameTime);
        return phase.brokeInPlay() && since.isPresent() ? (float) Math.min(1, (since.getAsInt() + interpolationAlpha) / SEAL_TICKS) : 1f;
    }

    /** What it holds, while it still holds it: the health that would come out of it now, the least of that notched. */
    private static EnemyBarsDraw.Bar heirBar(DefinedEnemyMob mob) {
        Optional<MobCrossingStops> stops = mob.appearance().mechanic(MobCrossingStops.class);
        if (stops.isEmpty() || mob.isDead()) {
            return null;
        }
        return new EnemyBarsDraw.Bar(EnemyBarLook.HEIR, stops.get().heirShare()).withNotches(List.of(stops.get().floorShare()));
    }

    /** All its shields on the health bar's scale, so the two compare directly. */
    private static EnemyBarsDraw.Bar shieldBar(DefinedEnemyMob mob) {
        float share = mob.appearance().shield().remaining() / mob.getMaxHealthPoints();
        return new EnemyBarsDraw.Bar(EnemyBarLook.SHIELD, Math.clamp(share, SHIELD_BAR_MIN_FILL, 1f));
    }

    /** What it is winding up; else, for a moment, its last cast flashing as it lets go or draining as it breaks. */
    private static EnemyBarsDraw.Bar castBar(DefinedEnemyMob mob, int gameTime, double interpolationAlpha) {
        Optional<CastWindUp> now = mob.moments().casting().windUp();
        if (now.isPresent()) {
            CastWindUp windUp = now.get();
            // Read without a lambda: the frame build allocates nothing it can help.
            Optional<MarkerLook> gives = windUp.gives().isPresent()
                    ? Optional.of(EffectMarkerLooks.of(windUp.gives().get()))
                    : Optional.empty();
            return new EnemyBarsDraw.Bar(lookFor(windUp.family()), windUp.fill(), markFor(windUp.stance()), gives);
        }
        Optional<CastEnd> ended = mob.moments().casting().endedWithin(gameTime, CAST_DRAIN_TICKS);
        if (ended.isEmpty()) {
            return null;
        }
        CastEnd end = ended.get();
        int since = gameTime - end.tick();
        EnemyBarsDraw.BarMark mark = markFor(end.windUp().stance());
        return switch (end.outcome()) {
            case RELEASED -> since <= CAST_FLASH_TICKS ? new EnemyBarsDraw.Bar(EnemyBarLook.CAST_RELEASED, 1f, mark) : null;
            case BROKEN -> new EnemyBarsDraw.Bar(EnemyBarLook.CAST_BROKEN,
                    end.windUp().fill() * (float) Math.max(0, 1 - (since + interpolationAlpha) / CAST_DRAIN_TICKS), mark);
        };
    }

    private static EnemyBarsDraw.BarMark markFor(CastStance stance) {
        return switch (stance) {
            case WALKING -> EnemyBarsDraw.BarMark.HOLLOW;
            case FOCUSED -> EnemyBarsDraw.BarMark.FILLED;
        };
    }

    private static EnemyBarLook lookFor(CastFamily family) {
        return switch (family) {
            case HEAL -> EnemyBarLook.CAST_HEAL;
            case WARD -> EnemyBarLook.CAST_WARD;
            case BOON -> EnemyBarLook.CAST_BOON;
            case SUMMON -> EnemyBarLook.CAST_SUMMON;
            case SHOVE -> EnemyBarLook.CAST_SHOVE;
            case REWIND -> EnemyBarLook.CAST_REWIND;
            case HEX -> EnemyBarLook.CAST_HEX;
            case FROST -> EnemyBarLook.CAST_FROST;
        };
    }
}
