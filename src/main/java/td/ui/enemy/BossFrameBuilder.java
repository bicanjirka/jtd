package td.ui.enemy;

import td.effect.EffectKind;
import td.effect.ShieldGauge;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection;
import td.enemy.MobMoments.Moment;
import td.enemy.PhaseTurn;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.BossLightDraw;
import td.ui.render.BossSlabsDraw;
import td.ui.render.BossWaveDraw;
import td.ui.render.EnemyLook;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what a boss's fight shows round it, which an enemy that fights in no phases has none of: its light on the
 * ground, stronger the darker its board; the light it draws in and bursts with as it turns into a later phase; a wave
 * of it as it enters, as it turns, as its shield breaks and as it falls; and the stone
 * a boss of stone wears for a shield.
 */
final class BossFrameBuilder {

    private static final int WAVE_TICKS = MomentLength.SLOW.ticks();
    private static final int BREAK_TICKS = MomentLength.LONG.ticks();
    /** A moment's second wave leaves this much later. */
    private static final int SECOND_WAVE_TICKS = MomentLength.BLINK.ticks();
    /** How far each wave runs, in cells: a first phase's is a footfall, a later one's crosses the board. */
    private static final float ENTERS_CELLS = 3.5f;
    private static final float PHASE_CELLS = 13f;
    private static final float BREAK_CELLS = 3f;
    private static final float LIGHT_CELLS = 2.4f;
    private static final float LIGHT_LEAST = 0.14f;
    private static final float LIGHT_IN_DARK = 0.4f;
    /** The light breathes: how fast, on the wall clock, and by how much. */
    private static final float BREATH_RATE = 1.4f;
    private static final float BREATH_SHARE = 0.16f;
    private static final float FALL_LIGHT_CELLS = 6f;
    /** Turning into a phase: the light it draws in, its rings, its shaking and the flare it breaks out with. */
    private static final int GATHER_RINGS = 4;
    private static final float GATHER_CELLS = 4.5f;
    private static final float GATHER_LIGHT = 0.5f;
    private static final float SHAKE_RATE = 52f;
    private static final float SHAKE_SHARE = 0.14f;
    /** How far up its stone is by the end of a turn, and how long after it a cast still counts as begun in it. */
    private static final float STONE_RISEN = 0.6f;
    private static final int TURNED_TICKS = 15;
    private static final float SLABS_TURN_RATE = 0.5f;
    private static final float SLABS_RADIUS = 1.2f;
    private static final float SLAB_SIZE = 0.72f;
    private static final float GATHER_REACH = 1.6f;
    private static final float BREAK_REACH = 1.9f;

    private final DefinedEnemyMob mob;
    private final EnemyLook look;
    /** The tick and how far into it the frame is. */
    private final int gameTime;
    private final float into;

    BossFrameBuilder(DefinedEnemyMob mob, EnemyLook look, int gameTime, double interpolationAlpha) {
        this.mob = mob;
        this.look = look;
        this.gameTime = gameTime;
        this.into = (float) interpolationAlpha;
    }

    /** How far aside a boss {@code scale} big shakes at {@code seconds}, harder and harder until it breaks into its phase. */
    static float shake(DefinedEnemyMob mob, float scale, float seconds) {
        float gathered = gathered(mob);
        return gathered >= 1f ? 0f : scale * SHAKE_SHARE * gathered * gathered * (float) Math.sin(seconds * SHAKE_RATE);
    }

    /** How far through drawing itself together for its next phase a boss is, 0 to 1; 1 for one that is not. */
    private static float gathered(DefinedEnemyMob mob) {
        return Math.min(1f, mob.appearance().phase().turnShare() / PhaseTurn.BREAK_SHARE);
    }

    /** How long ago it broke into its phase, as a share of what of the turn is left then; 1 once the turn is over. */
    private float broken() {
        return Math.max(0f, (this.mob.appearance().phase().turnShare() - PhaseTurn.BREAK_SHARE) / (1f - PhaseTurn.BREAK_SHARE));
    }

    /** What lies under the boss: its light, its waves, and the far half of its stone. */
    List<BossDraw> under(EnemyStatusSpot at, float footY) {
        if (!this.mob.appearance().phase().isFight()) {
            return List.of();
        }
        List<BossDraw> draws = new ArrayList<>();
        float dark = this.mob.appearance().phase().mood().darkness().share();
        float breath = 1f - BREATH_SHARE * (0.5f + 0.5f * (float) Math.sin(at.seconds() * BREATH_RATE));
        draws.add(new BossLightDraw(this.look, at.x(), footY, LIGHT_CELLS * this.mob.cellSize(), this.isLast(),
                (LIGHT_LEAST + LIGHT_IN_DARK * dark) * breath * at.signAlpha()));
        this.addTurn(draws, at, footY);
        if (this.mob.appearance().phase().shown() == 0) {
            this.addWaves(draws, at.x(), footY, Moment.PHASE_BEGAN, ENTERS_CELLS);
        }
        this.addWave(draws, at.x(), footY, this.since(Moment.SHIELD_BROKEN, BREAK_TICKS) / BREAK_TICKS, BREAK_CELLS);
        this.addSlabs(draws, at, footY, BossSlabsDraw.Half.BEHIND);
        return draws;
    }

    /** Its turn into a later phase: rings of light drawn in to it, then a flare and waves out over the board. */
    private void addTurn(List<BossDraw> draws, EnemyStatusSpot at, float footY) {
        float gathered = gathered(this.mob);
        float broken = this.broken();
        float cell = this.mob.cellSize();
        if (gathered < 1f) {
            draws.add(new BossLightDraw(this.look, at.x(), footY, LIGHT_CELLS * cell * (1f + gathered), this.isLast(),
                    GATHER_LIGHT * gathered * gathered));
            for (int i = 0; i < GATHER_RINGS; i++) {
                float in = gathered * GATHER_RINGS - i;
                if (in > 0f && in < 1f) {
                    draws.add(new BossWaveDraw(this.look, at.x(), footY, GATHER_CELLS * cell * (1f - (float) Easing.inOut(in)),
                            this.isLast(), in * (0.4f + 0.6f * gathered)));
                }
            }
        } else if (broken < 1f) {
            draws.add(new BossLightDraw(this.look, at.x(), footY, FALL_LIGHT_CELLS * cell * (0.4f + 0.6f * (float) Easing.out(broken)),
                    this.isLast(), (1f - broken) * (1f - broken)));
            this.addWave(draws, at.x(), footY, broken, PHASE_CELLS);
            this.addWave(draws, at.x(), footY, broken * 1.2f - 0.2f, PHASE_CELLS * 0.8f);
        }
    }

    /** What stands before the boss: the near half of its stone. */
    List<BossDraw> before(EnemyStatusSpot at, float footY) {
        if (!this.mob.appearance().phase().isFight()) {
            return List.of();
        }
        List<BossDraw> draws = new ArrayList<>();
        this.addSlabs(draws, at, footY, BossSlabsDraw.Half.BEFORE);
        return draws;
    }

    /** What a boss that was killed leaves where it fell: its light flaring up and out over the whole board. */
    List<BossDraw> fallen() {
        if (!this.mob.appearance().phase().isFight() || this.mob.fate() != EnemyInspection.Fate.KILLED) {
            return List.of();
        }
        List<BossDraw> draws = new ArrayList<>();
        float x = (float) this.mob.getX();
        float y = (float) this.mob.getY();
        float gone = this.since(Moment.DEATH, WAVE_TICKS) / WAVE_TICKS;
        if (gone >= 0f) {
            draws.add(new BossLightDraw(this.look, x, y, FALL_LIGHT_CELLS * this.mob.cellSize()
                    * (0.4f + 0.6f * (float) Easing.out(gone)), true, (1f - gone) * (1f - gone)));
        }
        this.addWaves(draws, x, y, Moment.DEATH, PHASE_CELLS);
        return draws;
    }

    private boolean isLast() {
        return this.mob.appearance().phase().marksAhead().isEmpty();
    }

    /** The ticks since {@code moment}, or a negative number if it was not within {@code ticks}. */
    private float since(Moment moment, int ticks) {
        OptionalInt since = this.mob.moments().ticksSince(moment, this.gameTime);
        return EnemyMomentFrameBuilder.within(since, ticks) ? since.getAsInt() + this.into : -1f;
    }

    private void addWaves(List<BossDraw> draws, float x, float y, Moment moment, float cells) {
        float since = this.since(moment, WAVE_TICKS + SECOND_WAVE_TICKS);
        this.addWave(draws, x, y, since / WAVE_TICKS, cells);
        this.addWave(draws, x, y, (since - SECOND_WAVE_TICKS) / WAVE_TICKS, cells * 0.8f);
    }

    /** A wave {@code progress} of the way out; none before it leaves or once it is gone. */
    private void addWave(List<BossDraw> draws, float x, float y, float progress, float cells) {
        if (progress >= 0f && progress < 1f) {
            draws.add(new BossWaveDraw(this.look, x, y, cells * this.mob.cellSize() * (0.04f + 0.96f * (float) Easing.out(progress)),
                    this.isLast(), 1f - progress));
        }
    }

    private void addSlabs(List<BossDraw> draws, EnemyStatusSpot at, float footY, BossSlabsDraw.Half half) {
        if (!wearsStone(this.look)) {
            return;
        }
        ShieldGauge shield = this.mob.appearance().shield();
        Optional<CastWindUp> cast = this.mob.moments().casting().windUp();
        float broken = this.since(Moment.SHIELD_BROKEN, BREAK_TICKS) / BREAK_TICKS;
        Ring ring = new Ring(at, footY, half);
        if (this.mob.hasEffect(EffectKind.SHIELD) && shield.max() > 0f) {
            int count = Math.clamp((int) Math.ceil(shield.remaining() / shield.max() * BossSlabsDraw.MOST), 1, BossSlabsDraw.MOST);
            draws.add(this.slabs(ring, count, 0f, 1f, 1f));
        } else if (cast.isPresent() && cast.get().gives().equals(Optional.of(EffectKind.SHIELD))) {
            float fill = (float) Easing.inOut(this.stoneUp(cast.get().fill()));
            draws.add(this.slabs(ring, BossSlabsDraw.MOST, 1f - fill, 1f + (GATHER_REACH - 1f) * (1f - fill), Math.min(1f, fill * 3f)));
        } else if (broken >= 0f && broken < 1f) {
            draws.add(this.slabs(ring, BossSlabsDraw.MOST, broken * broken,
                    1f + (BREAK_REACH - 1f) * (float) Easing.out(broken), 1f - broken * broken));
        }
    }

    /** How far up the stone of a cast wound up by {@code fill} is: the turn into a phase already lifts it some of the way. */
    private float stoneUp(float fill) {
        float broken = this.broken();
        if (broken < 1f) {
            return STONE_RISEN * broken;
        }
        boolean turned = this.mob.appearance().phase().shown() > 0 && this.since(Moment.PHASE_BEGAN, TURNED_TICKS) >= 0f;
        return turned ? STONE_RISEN + (1f - STONE_RISEN) * fill : fill;
    }

    /** Where the ring of slabs is, and the half of it described. */
    private record Ring(EnemyStatusSpot at, float footY, BossSlabsDraw.Half half) {
    }

    private BossSlabsDraw slabs(Ring ring, int count, float fallen, float reach, float alpha) {
        EnemyStatusSpot at = ring.at();
        float y = at.middle() + (ring.footY() - at.middle()) * fallen;
        return new BossSlabsDraw(this.look, at.x(), y, EnemyStateFrameBuilder.eggWidth(at.hull()) * SLABS_RADIUS * reach,
                at.hull() * SLAB_SIZE, at.seconds() * SLABS_TURN_RATE, count, fallen, this.isLast(), alpha * at.signAlpha(),
                ring.half());
    }

    /** Whether a shield on a boss of this look is stone. */
    private static boolean wearsStone(EnemyLook look) {
        return look == EnemyLook.MONOLITH;
    }
}
