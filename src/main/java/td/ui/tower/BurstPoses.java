package td.ui.tower;

import td.effect.EffectKind;
import td.term.Term;
import td.tower.TowerTerm;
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
    /** The onager's arm creaks against its rope once in this many seconds, for this long. */
    private static final double CREAK_SECONDS = 3.1;
    private static final double CREAKS_FOR = 0.35;
    /** The beat the onager's pose holds while the cocked arm creaks against its rope. */
    static final int CREAK = 1;
    /** A Hexer's cast's beat names the hex the glass flares in. */
    static final int DOOM_CAST = 1;
    static final int BLIGHT_CAST = 2;
    static final int BACKLASH_CAST = 3;

    private BurstPoses() {
    }

    /**
     * The pose a Burst is in: its arm or its ball reloading, or for a beat after a fork's hex or storm the act of its
     * cast, its beat naming the hex; charged while an ability is full and waits; its next stone primed with an Arc; its
     * picks; and as its stacks the Sparks or Souls it holds.
     * The onager's beat is its arm creaking, now and then on its own wall clock at {@code lifeSeconds}.
     */
    static TowerPose poseOf(BurstTower tower, int gameTime, float lifeSeconds) {
        BurstTower.Fork fork = tower.fork();
        List<TowerCue> held = new ArrayList<>(BURST_CUES);
        TowerPoses.hold(held, TowerCue.CHARGED, tower.holdsAFullAbility());
        TowerPoses.hold(held, TowerCue.ARC_PRIMED, tower.arcPrimed());
        Optional<Term> last = tower.lastCast();
        int beat = 0;
        int holds = 0;
        switch (fork) {
            case NONE -> {
            }
            case STORMCALLER -> {
                TowerPoses.hold(held, TowerCue.SHOCKWAVE, tower.casts(TowerTerm.SHOCKWAVE));
                TowerPoses.hold(held, TowerCue.THUNDERSTRIKE, tower.casts(TowerTerm.THUNDERSTRIKE));
                holds = tower.sparksHeld();
                beat = last.isPresent() && (last.get() == TowerTerm.SHOCKWAVE || last.get() == TowerTerm.THUNDERSTRIKE) ? 1 : 0;
            }
            case HEXER -> {
                TowerPoses.hold(held, TowerCue.HEX_DOOM, tower.casts(EffectKind.DOOM));
                TowerPoses.hold(held, TowerCue.HEX_BLIGHT, tower.casts(EffectKind.BLIGHT));
                TowerPoses.hold(held, TowerCue.HEX_BACKLASH, tower.casts(EffectKind.BACKLASH));
                holds = tower.soulsHeld();
                beat = last.isPresent() ? hexCastOf(last.get()) : 0;
            }
        }
        OptionalInt cast = tower.ticksSinceCast(gameTime, CAST_TICKS);
        if (beat > 0 && cast.isPresent()) {
            return TowerPose.holding(held).withStacks(holds).withBeat(beat)
                    .reloading(cast.getAsInt() / (float) CAST_TICKS);
        }
        beat = fork == BurstTower.Fork.NONE && lifeSeconds % CREAK_SECONDS < CREAKS_FOR ? CREAK : 0;
        return TowerPoses.afterShot(TowerPose.holding(held).withStacks(holds).withBeat(beat),
                tower.getCoolDownFraction());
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
