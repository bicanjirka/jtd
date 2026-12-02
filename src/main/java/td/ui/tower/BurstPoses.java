package td.ui.tower;

import td.effect.EffectKind;
import td.term.Term;
import td.tower.TowerTerm;
import td.tower.burst.BurstTower;
import td.tower.burst.StoneKind;
import td.ui.paint.MomentLength;
import td.ui.render.EffectLook;
import td.ui.render.TowerCue;
import td.ui.render.TowerPose;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/** What a Burst's work and its stones show of it: its pose, the anchors its spells and stones leave from, its stone. */
final class BurstPoses {

    private static final int BURST_CUES = 7;
    /** A fork's hex or storm shows on its work for this long. */
    private static final int CAST_TICKS = MomentLength.SHORT.ticks();
    /** The onager's arm creaks against its rope once in this many seconds, for this long. */
    private static final double CREAK_SECONDS = 3.1;
    private static final double CREAKS_FOR = 0.35;

    private BurstPoses() {
    }

    /**
     * The pose a Burst is in: its arm or its ball reloading, or for a beat after a fork's hex or storm the act of its
     * cast, its beat naming the hex; charged while an ability is full and waits; its next stone primed with an Arc; the
     * stone its stone nodes make it throw, its longer arm and its picks; and as its stacks the Sparks or Souls it holds.
     * The onager's beat is its arm creaking, now and then on its own wall clock at {@code lifeSeconds}.
     */
    static TowerPose poseOf(BurstTower tower, int gameTime, float lifeSeconds) {
        BurstTower.Fork fork = tower.fork();
        // Its cues gathered first and the pose made once: a chain of copies per cue, per Burst, per frame adds up.
        List<TowerCue> held = new ArrayList<>(BURST_CUES);
        TowerSpriteFrameBuilder.hold(held, TowerCue.CHARGED, tower.holdsAFullAbility());
        TowerSpriteFrameBuilder.hold(held, TowerCue.ARC_PRIMED, tower.arcPrimed());
        TowerSpriteFrameBuilder.hold(held, TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        stoneCueOf(tower.stoneKind()).ifPresent(held::add);
        int beat = 0;
        int holds = 0;
        switch (fork) {
            case NONE -> {
            }
            case STORMCALLER -> {
                TowerSpriteFrameBuilder.hold(held, TowerCue.SHOCKWAVE, tower.casts(TowerTerm.SHOCKWAVE));
                TowerSpriteFrameBuilder.hold(held, TowerCue.THUNDERSTRIKE, tower.casts(TowerTerm.THUNDERSTRIKE));
                holds = tower.sparksHeld();
                beat = tower.lastCast().filter(cast -> cast == TowerTerm.SHOCKWAVE || cast == TowerTerm.THUNDERSTRIKE)
                        .map(_ -> 1).orElse(0);
            }
            case HEXER -> {
                TowerSpriteFrameBuilder.hold(held, TowerCue.HEX_DOOM, tower.casts(EffectKind.DOOM));
                TowerSpriteFrameBuilder.hold(held, TowerCue.HEX_BLIGHT, tower.casts(EffectKind.BLIGHT));
                TowerSpriteFrameBuilder.hold(held, TowerCue.HEX_BACKLASH, tower.casts(EffectKind.BACKLASH));
                holds = tower.soulsHeld();
                beat = tower.lastCast().map(BurstPoses::hexCastOf).orElse(0);
            }
        }
        TowerPose reload = TowerSpriteFrameBuilder.poseOfReload(tower.getCoolDownFraction());
        OptionalInt cast = tower.ticksSinceCast(gameTime, CAST_TICKS);
        if (beat > 0 && cast.isPresent()) {
            reload = TowerPose.idle().reloading(cast.getAsInt() / (float) CAST_TICKS);
        } else {
            beat = fork == BurstTower.Fork.NONE && lifeSeconds % CREAK_SECONDS < CREAKS_FOR ? OnagerDesign.CREAK : 0;
        }
        return new TowerPose(Set.copyOf(held), holds, beat, List.of(), List.of(), List.of(), reload.recoil(),
                reload.flash(), reload.reload(), 0);
    }

    /** The cue of the stone a Burst throws; none for a plain stone. */
    private static Optional<TowerCue> stoneCueOf(StoneKind kind) {
        return switch (kind) {
            case PLAIN -> Optional.empty();
            case FLINT -> Optional.of(TowerCue.FLINT_STONES);
            case SHARP -> Optional.of(TowerCue.SHARP_STONES);
            case HARD -> Optional.of(TowerCue.HARD_STONES);
        };
    }

    /** The beat a Hexer's cast of {@code ability} flares its glass in; 0 for what is no hex. */
    private static int hexCastOf(Term ability) {
        if (ability == EffectKind.DOOM) {
            return HexerDesign.DOOM_CAST;
        }
        if (ability == EffectKind.BLIGHT) {
            return HexerDesign.BLIGHT_CAST;
        }
        return ability == EffectKind.BACKLASH ? HexerDesign.BACKLASH_CAST : 0;
    }

    /**
     * The anchors of a Burst's work, which move only with its look, its tier and the length of its arm: its stones
     * leave its cup, a fork's spells its ball.
     */
    static TowerAnchors anchorsOf(BurstTower tower, int tier) {
        return TowerAnchors.of(TowerSpriteFrameBuilder.kindLookOf(tower), tier, tower.reachesPastItsBase()
                ? TowerPose.idle().with(TowerCue.LONG_BARREL) : TowerPose.idle());
    }

    /** How the stone a Burst throws looks in flight. */
    static EffectLook stoneLookOf(BurstTower tower) {
        return switch (tower.stoneKind()) {
            case PLAIN -> EffectLook.STONE;
            case FLINT -> EffectLook.FLINT_STONE;
            case SHARP -> EffectLook.SHARP_STONE;
            case HARD -> EffectLook.HARD_STONE;
        };
    }
}
