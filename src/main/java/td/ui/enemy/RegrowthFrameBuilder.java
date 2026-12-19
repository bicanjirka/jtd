package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.RegrowthDraw;
import td.ui.render.RegrowthDraw.Piece;
import td.ui.render.RegrowthTailsDraw;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes what the Regrowth has round it: a tail for every wound, the cords of the tails it shed, what it grows along
 * its lane, and great tails out of the ground as it breaks into a phase. All of it withers as the boss falls, but for a
 * bud.
 */
final class RegrowthFrameBuilder implements BossBody {

    /** By phase: how long its tails grow. */
    private static final float[] TAIL_CELLS = {1.6f, 1.9f, 2.25f, 2.7f};
    private static final float TENTHS = 10f;
    private static final float MOST_TAILS = 9f;
    private static final float STUMP = 0.2f;
    private static final float HIDE_CELLS = 1.5f;
    private static final int HIDE_TICKS = MomentLength.SHORT.ticks();
    private static final float[] OUTBREAK_CELLS = {2.2f, 2.8f, 3.4f, 4.2f};
    private static final float FALL_CELLS = 5f;
    /** As it falls they come up elsewhere than in any outbreak, which its phase scatters. */
    private static final int THROES_SEED = 9;
    private static final float FED_CELLS = 1.1f;
    private static final float SNAP_CELLS = 1.8f;
    private static final float BUD_CELLS = 0.42f;
    private static final int FALL_TICKS = 2 * MomentLength.LINGER.ticks();
    /** The share of its fall its throes last. */
    private static final float THROES_SHARE = 0.4545f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return BossPoses.of(mob).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<RegrowthCord> cords = RegrowthCord.allOf(fight);
        List<BossDraw> draws = new ArrayList<>();
        draws.add(RegrowthLaneFrameBuilder.lane(fight, cords, at.seconds(), 0f));
        for (RegrowthCord cord : cords) {
            draws.add(cord.drawn(at.seconds(), at.signAlpha()));
        }
        float gathered = BossFight.gathered(mob);
        float left = 1f - fight.broken();
        float lash = gathered < 1f ? gathered : mob.appearance().phase().brokeInPlay() ? (float) Math.sin(Math.PI * left) : left;
        draws.add(tails(fight, at.x(), footY, lash, 0f, at.seconds(), at.signAlpha()));
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        float cell = fight.mob().cellSize();
        List<BossDraw> draws = new ArrayList<>(fight.shed(at.x(), footY));
        float broken = fight.turned();
        if (broken < 1f) {
            draws.add(new RegrowthDraw(Piece.OUTBREAK, at.x(), footY, OUTBREAK_CELLS[phase(fight)] * cell, broken, phase(fight)));
        }
        if (fight.since(Moment.DAMAGE_TAKEN, HIDE_TICKS) >= 0f) {
            draws.add(new RegrowthDraw(Piece.HIDE, at.x(), at.middle(), HIDE_CELLS * cell,
                    (fight.gameTime() % HIDE_TICKS + fight.into()) / HIDE_TICKS, fight.gameTime() / HIDE_TICKS));
        }
        for (RegrowthCord cord : RegrowthCord.endsOf(fight)) {
            float fed = cord.fed();
            if (cord.left() < 1f) {
                Vec2 tail = cord.course().getFirst();
                draws.add(new RegrowthDraw(Piece.SNAP, (float) tail.x(), (float) tail.y(), SNAP_CELLS * cell, 1f - cord.left(), 0));
            }
            if (fed >= 0f && fed < 1f) {
                draws.add(new RegrowthDraw(Piece.FED, at.x(), at.middle(), FED_CELLS * cell, fed, 0));
            }
        }
        return draws;
    }

    @Override
    public int collapseTicks() {
        return Math.round(THROES_SHARE * FALL_TICKS);
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        float cell = fight.mob().cellSize();
        float gone = fight.fallen(FALL_TICKS);
        List<BossDraw> draws = new ArrayList<>();
        if (gone >= 0f) {
            List<RegrowthCord> cords = RegrowthCord.allOf(fight);
            draws.add(RegrowthLaneFrameBuilder.lane(fight, cords, seconds, gone));
            for (RegrowthCord cord : cords) {
                draws.add(cord.drawn(seconds, 1f));
            }
            draws.add(tails(fight, x, footY, Math.max(0f, 1f - gone * 3f), gone, seconds, 1f));
            draws.add(new RegrowthDraw(Piece.THROES, x, footY, FALL_CELLS * cell, Math.min(1f, gone / THROES_SHARE), THROES_SEED));
        }
        float bud = gone < 0f ? 1f : (gone - 0.7f) / 0.3f;
        if (bud > 0f) {
            draws.add(new RegrowthDraw(Piece.BUD, x, footY, BUD_CELLS * cell, bud, 0));
        }
        return draws;
    }

    private static RegrowthTailsDraw tails(BossFight fight, float x, float footY, float lash, float gone, float seconds, float alpha) {
        DefinedEnemyMob mob = fight.mob();
        int phase = phase(fight);
        float own = phase == 0 ? 1f : STUMP + (1f - STUMP) * (1f - mob.appearance().phase().left());
        float grown = Math.min(MOST_TAILS, (1f - mob.getHealthFraction()) * TENTHS);
        boolean held = mob.hasEffect(EffectKind.FREEZE) || mob.hasEffect(EffectKind.WITHERED);
        return new RegrowthTailsDraw(x, footY, mob.appearance().headingRadians(), own, grown, TAIL_CELLS[phase] * mob.cellSize(),
                held, lash, gone, seconds, alpha);
    }

    private static int phase(BossFight fight) {
        return Math.min(TAIL_CELLS.length - 1, fight.mob().appearance().phase().shown());
    }
}
