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
import td.ui.render.MinotaurChargeDraw;
import td.ui.render.MinotaurHornDraw;
import td.ui.render.MinotaurImpactDraw;
import td.ui.render.MinotaurThreadDraw;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what the Minotaur brings with it: the crack of the wall it charges glowing brighter as it runs faster, dust
 * falling from it and a faint trace along the straight; its hide flying off as it breaks; the crack going dark and a
 * horn's tip left lying where a charge is stopped; the wall bursting where one goes through, while the game stands
 * still; and, once it is killed, the thread left glowing along its whole lane.
 */
final class MinotaurFrameBuilder implements BossBody {

    private static final int DIMS_TICKS = MomentLength.SLOW.ticks();
    private static final int BURST_TICKS = MomentLength.LONG.ticks();
    private static final int DRAWN_TICKS = MomentLength.LONG.ticks();
    private static final int HIDE_TICKS = MomentLength.SLOW.ticks();
    /** A burst's stones land in this share of it, and lie till its end; three bursts as wide as these. */
    private static final float[] BURST_CELLS = {2.6f, 1.9f, 3.3f};
    private static final float HIDE_CELLS = 1.3f;
    private static final float HORN_CELLS = 0.3f;
    /** How strong the trace along the straight is. */
    private static final float TRACE = 1f;
    /** How bright the thread it leaves along its lane stays. */
    private static final float THREAD_LEFT = 0.5f;
    /** How many motes each step of glow sheds. */
    private static final int MOTES_A_STEP = 3;
    /** How finely the thread follows the lane, in cells. */
    private static final double STEP_CELLS = 0.5;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return MinotaurPoses.of(mob).number();
    }

    /** Its hide is its mantle, never an egg round it. */
    @Override
    public boolean showsShield(DefinedEnemyMob mob) {
        return MinotaurPoses.of(mob).hide();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        Optional<MobWallCharge> charge = mob.appearance().mechanic(MobWallCharge.class);
        if (charge.isEmpty()) {
            return draws;
        }
        Optional<MobWallCharge.Run> run = charge.get().run();
        Optional<ArcLengthPath> course = mob.appearance().course();
        if (run.isPresent() && course.isPresent()) {
            int glow = Math.min(MinotaurChargeDraw.GLOW_STEPS, 1 + (int) (charge.get().ran() / TickRate.TICKS_PER_SECOND));
            Vec2 from = course.get().poseAt(run.get().from()).position();
            float fallen = (float) ((mob.appearance().walked(fight.into()) / mob.cellSize()) % 1.0);
            draws.add(crack(run.get().shortcut(), glow, Math.min(MinotaurChargeDraw.MOST_MOTES, glow * MOTES_A_STEP), fallen, from, TRACE));
        }
        OptionalInt broke = charge.get().hideBroke();
        if (broke.isPresent()) {
            BossDebrisDraw flaps = fight.burst(EnemyLook.MINOTAUR, at.x(), footY, HIDE_CELLS,
                    (fight.gameTime() - broke.getAsInt() + fight.into()) / HIDE_TICKS);
            if (flaps != null) {
                draws.add(flaps);
            }
        }
        draws.addAll(lying(fight, charge.get()));
        return draws;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        OptionalInt since = mob.moments().ticksSince(Moment.DEATH, fight.gameTime());
        Optional<ArcLengthPath> course = mob.appearance().course();
        if (since.isPresent() && course.isPresent()) {
            float drawn = Math.max(mob.appearance().phase().turnShare(), Math.min(1f, (since.getAsInt() + fight.into()) / DRAWN_TICKS));
            double fell = course.get().totalLength() - mob.distanceToExit();
            draws.add(new MinotaurThreadDraw(along(course.get(), x, footY, fell, 0, mob), THREAD_LEFT, 0f, drawn));
            draws.add(new MinotaurThreadDraw(along(course.get(), x, footY, fell, course.get().totalLength(), mob), THREAD_LEFT, 0f, drawn));
        }
        Optional<MobWallCharge> charge = mob.appearance().mechanic(MobWallCharge.class);
        if (charge.isPresent()) {
            draws.addAll(lying(fight, charge.get()));
        }
        return draws;
    }

    /** The lane from where it fell, at {@code fell} along it, out to {@code to}, the nearest first. */
    private static List<Vec2> along(ArcLengthPath course, float x, float footY, double fell, double to, DefinedEnemyMob mob) {
        double step = Math.copySign(STEP_CELLS * mob.cellSize(), to - fell);
        List<Vec2> line = new ArrayList<>();
        line.add(new Vec2(x, footY));
        for (double along = fell + step; step < 0 ? along > to : along < to; along += step) {
            line.add(course.poseAt(along).position());
        }
        line.add(course.poseAt(to).position());
        return line;
    }

    private static MinotaurChargeDraw crack(Shortcut wall, int glow, int motes, float fallen, Vec2 from, float trace) {
        Vec2 middle = wall.middle();
        return new MinotaurChargeDraw((float) middle.x(), (float) middle.y(), (int) Math.signum(wall.near().x() - wall.far().x()),
                (int) Math.signum(wall.near().y() - wall.far().y()), glow, motes, fallen, (float) from.x(), (float) from.y(), trace);
    }

    /**
     * What each charge left: the crack going dark and a horn's tip where it was stopped; where it went through, the wall
     * bursting through the standstill and its stones flying on after.
     */
    private static List<BossDraw> lying(BossFight fight, MobWallCharge charge) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        float cell = mob.cellSize();
        for (MobWallCharge.Ended ended : charge.ended()) {
            float since = fight.gameTime() - ended.tick() + fight.into();
            Shortcut wall = mob.appearance().lane().shortcuts().get(ended.wall());
            Vec2 middle = wall.middle();
            if (ended.through()) {
                Optional<Float> still = ended.tick() == fight.gameTime() ? mob.appearance().phase().stillFor(fight.gameTime()) : Optional.empty();
                float share = still.isPresent() ? 0.5f * still.get() : 0.5f + 0.5f * since / BURST_TICKS;
                if (still.isPresent()) {
                    draws.add(new MinotaurImpactDraw((float) middle.x(), (float) middle.y(), (int) Math.signum(wall.far().x() - wall.near().x()),
                            (int) Math.signum(wall.far().y() - wall.near().y()), still.get()));
                }
                for (int i = 0; i < BURST_CELLS.length; i++) {
                    BossDebrisDraw burst = fight.burst(EnemyLook.MINOTAUR, middle.x() + (i - 1) * 0.3 * cell * Math.signum(wall.far().y() - wall.near().y()),
                            middle.y() + (i - 1) * 0.3 * cell * Math.signum(wall.far().x() - wall.near().x()), BURST_CELLS[i], share);
                    if (burst != null) {
                        draws.add(burst);
                    }
                }
                continue;
            }
            Vec2 at = ended.at();
            float turn = (float) Math.atan2(wall.near().y() - at.y(), wall.near().x() - at.x());
            draws.add(new MinotaurHornDraw((float) at.x(), (float) at.y(), turn + (ended.wall() % 2 == 0 ? 2.4f : -2.1f), HORN_CELLS * cell));
            if (since < DIMS_TICKS) {
                int glow = MinotaurChargeDraw.GLOW_STEPS - (int) (since / DIMS_TICKS * (MinotaurChargeDraw.GLOW_STEPS + 1));
                draws.add(crack(wall, Math.max(0, glow), 0, 0f, at, 0f));
            }
        }
        return draws;
    }
}
