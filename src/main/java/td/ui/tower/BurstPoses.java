package td.ui.tower;

import td.effect.EffectKind;
import td.term.Term;
import td.tower.Tower;
import td.tower.TowerTerm;
import td.tower.ability.AbilityState;
import td.tower.burst.BurstTower;
import td.ui.paint.MomentLength;
import td.ui.render.EffectLook;
import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** What a Burst's work and its stones show of it: its pose, the anchors its spells and stones leave from, its stone. */
final class BurstPoses {

    private static final int BURST_CUES = 5;
    /** A fork's hex or storm shows on its work for this long. */
    private static final int CAST_TICKS = MomentLength.SHORT.ticks();
    /** Between waves the onager's arm creaks against its rope once in this many seconds, for this long. */
    private static final double CREAK_SECONDS = 3.1;
    private static final double CREAKS_FOR = 0.35;
    /** The beat the onager's pose holds while the cocked arm creaks against its rope. */
    static final int CREAK = 1;
    /** A Hexer's cast's beat names the hex the glass flares in. */
    static final int DOOM_CAST = 1;
    static final int BLIGHT_CAST = 2;
    static final int BACKLASH_CAST = 3;
    /** A fork's beat from this on is a step of its movement between waves, counted from it. */
    static final int IDLE = 4;
    /** Between waves the Stormcaller's ball floats up and down once in this many seconds, kept at this many heights. */
    private static final double FLOATS_IN = 4.5;
    static final int FLOAT_STEPS = 5;
    /** Between waves a mote circles in the Hexer's glass once in this many seconds, kept in this many places. */
    private static final double CIRCLES_IN = 4.5;
    static final int CIRCLE_STEPS = 16;

    private BurstPoses() {
    }

    /**
     * The pose a Burst is in: its arm or its ball reloading, or for a beat after a fork's hex or storm the act of its
     * cast, its beat naming the hex; lit for a spell that is full and waits; its next stone primed with an Arc; its
     * picks.
     * Between waves, once {@code calm} is whole, its beat is its movement on its own wall clock at {@code lifeSeconds}:
     * the onager's arm creaks, a fork's own; awake it shows a spell full and waiting.
     */
    static TowerPose poseOf(Tower whole, BurstTower tower, int gameTime, float lifeSeconds, float calm) {
        BurstTower.Fork fork = tower.fork();
        List<TowerCue> held = new ArrayList<>(BURST_CUES);
        TowerPoses.hold(held, TowerCue.ARC_PRIMED, tower.arcPrimed());
        Optional<Term> last = tower.lastCast();
        int beat = 0;
        switch (fork) {
            case NONE -> {
            }
            case STORMCALLER -> {
                TowerPoses.hold(held, TowerCue.SHOCKWAVE, tower.casts(TowerTerm.SHOCKWAVE));
                TowerPoses.hold(held, TowerCue.THUNDERSTRIKE, tower.casts(TowerTerm.THUNDERSTRIKE));
                beat = last.isPresent() && (last.get() == TowerTerm.SHOCKWAVE || last.get() == TowerTerm.THUNDERSTRIKE) ? 1 : 0;
            }
            case HEXER -> {
                TowerPoses.hold(held, TowerCue.HEX_DOOM, tower.casts(EffectKind.DOOM));
                TowerPoses.hold(held, TowerCue.HEX_BLIGHT, tower.casts(EffectKind.BLIGHT));
                TowerPoses.hold(held, TowerCue.HEX_BACKLASH, tower.casts(EffectKind.BACKLASH));
                TowerPoses.hold(held, TowerCue.CHOKING_HEXES, tower.chokes());
                beat = last.isPresent() ? hexCastOf(last.get()) : 0;
            }
        }
        TowerPose holding = calm > 0f ? TowerPose.holding(held) : readyOf(whole.abilities(), TowerPose.holding(held));
        OptionalInt cast = tower.ticksSinceCast(gameTime, CAST_TICKS);
        if (beat > 0 && cast.isPresent()) {
            return holding.withBeat(beat).reloading(cast.getAsInt() / (float) CAST_TICKS);
        }
        return TowerPoses.afterShot(holding.withBeat(calm < 1f ? 0 : idleOf(fork, lifeSeconds)),
                tower.getCoolDownFraction());
    }

    /** The beat of {@code fork}'s movement between waves at {@code seconds}; 0 while it rests. */
    private static int idleOf(BurstTower.Fork fork, float seconds) {
        return switch (fork) {
            case NONE -> seconds % CREAK_SECONDS < CREAKS_FOR ? CREAK : 0;
            case STORMCALLER -> {
                double up = 0.5 - 0.5 * Math.cos(2 * Math.PI * seconds / FLOATS_IN);
                yield IDLE + (int) Math.round(up * (FLOAT_STEPS - 1));
            }
            case HEXER -> IDLE + (int) (seconds / CIRCLES_IN * CIRCLE_STEPS) % CIRCLE_STEPS;
        };
    }



    /**
     * {@code pose} lit for the spell of {@code abilities} bought last that is full and waits; not for the Arc, which
     * is full nearly all the time and shows on its stone.
     */
    private static TowerPose readyOf(List<AbilityState> abilities, TowerPose pose) {
        for (int i = abilities.size() - 1; i >= 0; i--) {
            AbilityState state = abilities.get(i);
            if (state.bar().isReady() && state.ability().term() != TowerTerm.ARC) {
                return pose.withReady(TowerGaugeFrameBuilder.spellOf(state.ability().term()));
            }
        }
        return pose;
    }

    /** The beat a Hexer's cast of {@code ability} flares its glass in; 0 for what is no hex. */
    private static int hexCastOf(Term ability) {
        if (ability == EffectKind.DOOM) {
            return DOOM_CAST;
        }
        if (ability == EffectKind.BLIGHT) {
            return BLIGHT_CAST;
        }
        return ability == EffectKind.BACKLASH ? BACKLASH_CAST : 0;
    }

    /**
     * The anchors of a Burst's work, which move only with its look and its tier: its stones leave its cup, a fork's
     * spells its ball.
     */
    static TowerAnchors anchorsOf(BurstTower tower, int tier) {
        return TowerAnchors.of(TowerBodyLooks.kindLookOf(tower), tier, TowerPose.idle());
    }

    /** How the stone a Burst throws looks in flight. */
    static EffectLook stoneLookOf(BurstTower tower) {
        return switch (tower.stoneKind()) {
            case PLAIN -> EffectLook.STONE;
            case FLINT -> EffectLook.FLINT_STONE;
            case HARD -> EffectLook.HARD_STONE;
        };
    }
}
