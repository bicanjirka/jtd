package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobWallCharge;
import td.path.ArcLengthPath;
import td.path.Shortcut;
import td.path.Vec2;
import td.ui.paint.MomentLength;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.EnemyLook;
import td.ui.render.MinotaurHornDraw;
import td.ui.render.MinotaurThreadDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what the Minotaur brings with it: the red thread pulled taut ahead of a charge, through the wall it runs
 * at; the thread snapping and a horn's tip left lying where a charge is stopped; the wall bursting where one goes
 * through; and, once it is killed, the thread drawn from its body back the way it walked, through the holes it made.
 */
final class MinotaurFrameBuilder implements BossBody {

    private static final int SNAP_TICKS = MomentLength.SLOW.ticks();
    private static final int BURST_TICKS = MomentLength.LONG.ticks();
    private static final int DRAWN_TICKS = MomentLength.LONG.ticks();
    /** A burst's stones land in this share of it, and lie till its end. */
    private static final float LANDS = 0.4f;
    private static final float BURST_CELLS = 2.2f;
    private static final float HORN_CELLS = 0.3f;
    /** How finely the thread follows the way it walked, in cells. */
    private static final double STEP_CELLS = 0.5;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return MinotaurPoses.of(mob).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        Optional<MobWallCharge> charge = mob.appearance().mechanic(MobWallCharge.class);
        if (charge.isEmpty()) {
            return draws;
        }
        charge.get().run().ifPresent(run -> mob.appearance().course().ifPresent(course -> draws.add(new MinotaurThreadDraw(
                List.of(new Vec2(at.x(), footY), course.poseAt(run.wall()).position(), run.shortcut().far()),
                0.55f + 0.45f * charge.get().share(), 0f, 1f))));
        draws.addAll(lying(fight, charge.get()));
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        return fight.shed(at.x(), footY);
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        OptionalInt since = mob.moments().ticksSince(Moment.DEATH, fight.gameTime());
        Optional<ArcLengthPath> course = mob.appearance().course();
        if (since.isPresent() && course.isPresent()) {
            float drawn = Math.min(1f, (since.getAsInt() + fight.into()) / DRAWN_TICKS);
            draws.add(new MinotaurThreadDraw(walkedBack(course.get(), x, footY, mob), 1f, 0f, drawn));
        }
        mob.appearance().mechanic(MobWallCharge.class).ifPresent(charge -> draws.addAll(lying(fight, charge)));
        return draws;
    }

    /** The way it walked from where it fell back to where it came in, the nearest first. */
    private static List<Vec2> walkedBack(ArcLengthPath course, float x, float footY, DefinedEnemyMob mob) {
        double step = STEP_CELLS * mob.cellSize();
        List<Vec2> line = new ArrayList<>();
        line.add(new Vec2(x, footY));
        for (double along = course.totalLength() - mob.distanceToExit(); along > 0; along -= step) {
            line.add(course.poseAt(along).position());
        }
        line.add(course.poseAt(0).position());
        return line;
    }

    /** What each charge left: a horn's tip where it was stopped and the thread snapping there, a wall bursting where it went through. */
    private static List<BossDraw> lying(BossFight fight, MobWallCharge charge) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        float cell = mob.cellSize();
        for (MobWallCharge.Ended ended : charge.ended()) {
            float since = fight.gameTime() - ended.tick() + fight.into();
            Shortcut wall = mob.appearance().lane().shortcuts().get(ended.wall());
            if (ended.through()) {
                if (since < BURST_TICKS) {
                    float share = since / BURST_TICKS;
                    draws.add(new BossDebrisDraw(EnemyLook.MINOTAUR, (float) wall.middle().x(), (float) wall.middle().y(),
                            BURST_CELLS * cell, Math.min(1f, share / LANDS), 1f - share * share));
                }
                continue;
            }
            Vec2 at = ended.at();
            float turn = (float) Math.atan2(wall.near().y() - at.y(), wall.near().x() - at.x());
            draws.add(new MinotaurHornDraw((float) at.x(), (float) at.y(), turn + (ended.wall() % 2 == 0 ? 2.4f : -2.1f), HORN_CELLS * cell));
            if (since < SNAP_TICKS) {
                draws.add(new MinotaurThreadDraw(List.of(at, wall.near(), wall.far()), 1f, since / SNAP_TICKS, 1f));
            }
        }
        return draws;
    }
}
