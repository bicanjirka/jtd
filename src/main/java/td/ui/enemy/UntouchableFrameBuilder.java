package td.ui.enemy;

import td.effect.EffectKind;
import td.effect.ShieldGauge;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.paint.Noise;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.UntouchableDraw;
import td.ui.render.UntouchableDraw.Piece;
import td.ui.render.UntouchableFallDraw;
import td.ui.render.UntouchableScoresDraw;
import td.ui.render.UntouchableScoresDraw.Score;
import td.ui.render.UntouchableSecondsDraw;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes what the Untouchable has round it: the doubles that tell its agility, the strokes of its blade, the cuts it
 * leaves in the ground, the blades it guards itself with, and its fall.
 */
final class UntouchableFrameBuilder implements BossBody {

    private static final float LANE_REACH = 30f;
    /** A stroke lasts this long, follows a hit it dodged, and otherwise comes once in so many. */
    private static final int STROKE_TICKS = MomentLength.SHORT.ticks();
    private static final int STROKES_IDLE = 5;
    private static final float STROKE_CELLS = 1.25f;
    private static final float STROKE_EACH_CELLS = 0.16f;
    /** By phase: how many cuts lie behind it, and how long one is. */
    private static final int[] SCORES = {6, 8, 10};
    private static final float[] SCORE_CELLS = {0.8f, 1.1f, 1.5f};
    private static final double SCORES_APART = 0.6;
    private static final double SCORES_ASIDE = 0.2;
    private static final float GUARD_CELLS = 1.45f;
    private static final int SALUTE_TICKS = MomentLength.SLOW.ticks();
    private static final int SCATTER_TICKS = MomentLength.LONG.ticks();
    private static final float SCATTER_CELLS = 2.4f;
    private static final int FALL_TICKS = 2 * MomentLength.LINGER.ticks();
    private static final float FALL_CELLS = 1.25f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return BossPoses.of(mob).number();
    }

    @Override
    public boolean showsShield(DefinedEnemyMob mob) {
        return true;
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        int phase = mob.appearance().phase().shown();
        double heading = mob.appearance().headingRadians();
        List<BossDraw> draws = new ArrayList<>();
        draws.add(new UntouchableScoresDraw(scores(fight), fight.isLast(), at.signAlpha()));
        float saluted = fight.since(Moment.PHASE_BEGAN, SALUTE_TICKS) / SALUTE_TICKS;
        if (phase == 0 && saluted >= 0f && saluted < 1f && mob.appearance().phase().turnShare() >= 1f) {
            draws.add(board(Piece.CLEAVE, fight, at.x(), footY, heading, saluted));
        }
        float broken = fight.broken();
        if (phase > 0) {
            draws.add(board(Piece.LINE, fight, at.x(), footY, heading, 1f));
            // Its last turn cuts the towers instead.
            if (phase == 1 && BossFight.gathered(mob) >= 1f && broken < 1f) {
                draws.add(board(Piece.CLEAVE, fight, at.x(), footY, heading + UntouchableFallDraw.CUT_ANGLE, broken));
                draws.add(board(Piece.CLEAVE, fight, at.x(), footY, heading - UntouchableFallDraw.CUT_ANGLE, broken));
            }
        }
        EnemyBodyDraw itself = EnemyBodyFrameBuilder.drawn(EnemyLook.UNTOUCHABLE, mob, at.x(), footY, heading,
                mob.getBodyScale(), 0f, fight.into());
        draws.add(new UntouchableSecondsDraw(new UntouchableSeconds(fight, itself).round(fight), fight.isLast(), at.signAlpha()));
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        float cell = mob.cellSize();
        List<BossDraw> draws = new ArrayList<>(fight.shed(at.x(), footY));
        boolean isHeld = mob.hasEffect(EffectKind.FREEZE) || mob.hasEffect(EffectKind.DAZED);
        int number = fight.gameTime() / STROKE_TICKS;
        boolean answers = EnemyMomentFrameBuilder.within(mob.moments().ticksSince(Moment.DODGE, fight.gameTime()), STROKE_TICKS);
        if (!isHeld && (answers || number % STROKES_IDLE == 0)) {
            draws.add(piece(Piece.STROKE, fight, at, STROKE_CELLS + STROKE_EACH_CELLS * UntouchableSeconds.agile(mob),
                    (fight.gameTime() % STROKE_TICKS + fight.into()) / STROKE_TICKS, number));
        }
        ShieldGauge shield = mob.appearance().shield();
        if (shield.remaining() > 0f && mob.hasEffect(EffectKind.SHIELD)) {
            draws.add(piece(Piece.GUARD, fight, at, GUARD_CELLS * (fight.isLast() ? 1f : (float) Easing.out(fight.turned())),
                    shield.remaining() / shield.max(), 0));
        }
        float shieldBroken = fight.shieldBroken();
        if (shieldBroken >= 0f && shieldBroken < 1f) {
            draws.add(piece(Piece.GUARD_BROKEN, fight, at, GUARD_CELLS, shieldBroken, 0));
        }
        float scattered = isHeld ? heldFor(fight) / SCATTER_TICKS : 1f;
        if (scattered < 1f) {
            draws.add(new BossDebrisDraw(EnemyLook.UNTOUCHABLE, at.x(), footY, SCATTER_CELLS * cell, scattered, 1f - scattered, 0f));
        }
        return draws;
    }

    @Override
    public int collapseTicks() {
        return Math.round(UntouchableFallDraw.SLID * FALL_TICKS);
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        float share = fight.fallen(FALL_TICKS);
        if (share < 0f) {
            return List.of();
        }
        DefinedEnemyMob mob = fight.mob();
        float cell = mob.cellSize();
        EnemyBodyDraw stood = EnemyBodyFrameBuilder.drawn(EnemyLook.UNTOUCHABLE, mob, x, footY, mob.appearance().headingRadians(),
                mob.getBodyScale(), 0f, 1.0);
        List<BossDraw> draws = new ArrayList<>();
        draws.add(new UntouchableFallDraw(stood, FALL_CELLS * cell, share));
        if (share < UntouchableFallDraw.JOINED) {
            draws.add(new UntouchableSecondsDraw(new UntouchableSeconds(fight, stood).joining(share / UntouchableFallDraw.JOINED), true, 1f));
        } else if (share < UntouchableFallDraw.CLEFT) {
            float middle = footY - stood.scale() * EnemyExtents.of(stood.look(), stood.rank()).centre();
            draws.add(board(Piece.CLEAVE, fight, x, middle, UntouchableFallDraw.CUT_ANGLE, (share - UntouchableFallDraw.JOINED) / (UntouchableFallDraw.CLEFT - UntouchableFallDraw.JOINED)));
        }
        return draws;
    }

    private static UntouchableDraw piece(Piece piece, BossFight fight, EnemyStatusSpot at, float cells, float share, int seed) {
        return new UntouchableDraw(piece, at.x(), at.middle(), cells * fight.mob().cellSize(),
                fight.mob().appearance().headingRadians(), share, seed, fight.isLast(), at.signAlpha());
    }

    /** A piece that crosses the board through ({@code x, footY}). */
    private static UntouchableDraw board(Piece piece, BossFight fight, float x, float footY, double heading, float share) {
        return new UntouchableDraw(piece, x, footY, LANE_REACH * fight.mob().cellSize(), heading, share, 0, fight.isLast(), 1f);
    }

    /** The ticks since what holds it took hold. */
    private static float heldFor(BossFight fight) {
        EffectKind kind = fight.mob().hasEffect(EffectKind.FREEZE) ? EffectKind.FREEZE : EffectKind.DAZED;
        return fight.mob().moments().ticksSinceEffectGained(kind, fight.gameTime()).orElse(0) + fight.into();
    }

    /** The cuts in the ground along the path behind it, the farthest first, each where it was made. */
    private static List<Score> scores(BossFight fight) {
        int phase = Math.min(fight.mob().appearance().phase().shown(), SCORES.length - 1);
        double cell = fight.mob().cellSize();
        int steps = SCORES[phase];
        List<Score> scores = new ArrayList<>();
        for (BossWake mark : BossWake.of(fight, steps, SCORES_APART * cell, SCORES_ASIDE * cell)) {
            // One side of its path at each step, the other at the next.
            if (Math.floorMod(mark.seed(), 4) % 3 != 0) {
                continue;
            }
            Vec2 at = mark.at();
            double angle = Math.TAU * Noise.of(mark.seed());
            float reach = (float) (SCORE_CELLS[phase] * cell * (0.5 + 0.5 * Noise.of(mark.seed() + 9)));
            scores.add(new Score((float) at.x(), (float) at.y(), angle, reach, (float) Easing.out(mark.past() * 1.5), mark.gone(steps)));
        }
        return scores;
    }
}
