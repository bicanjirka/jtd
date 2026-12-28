package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobShedding;
import td.path.ArcLengthPath;
import td.path.PathPose;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.paint.Noise;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.BossLightDraw;
import td.ui.render.BossWaveDraw;
import td.ui.render.ColossusBossDraw;
import td.ui.render.ColossusDraw;
import td.ui.render.ColossusDraw.Piece;
import td.ui.render.ColossusSlagDraw;
import td.ui.render.EnemyLook;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what the Molten Core brings with it out of the shell it bursts from: the plates flying off, the flash, and
 * the lower shell left standing cold where it burst, for as long as the core lies listed; a trail of slag behind it,
 * cooling the further back it lies and lying where it spilled; a gout of fire torn off its back each time it bleeds;
 * and as the core is killed, its light drawing back into the lump it leaves and going out, and its trail going dark
 * from the far end. A core that came from no shell has none of the shell.
 */
final class MoltenCoreFrameBuilder implements BossBody {

    private static final int BURST_TICKS = MomentLength.SLOW.ticks();
    private static final int COOL_TICKS = MomentLength.SLOW.ticks() * 6;
    /** How long after the standstill its slag is gone, and how much of its cooling the slag does with the dying light. */
    private static final int OUT_TICKS = MomentLength.SLOW.ticks();
    private static final float COOLS_WITH_LIGHT = 0.5f;
    /** The share of its bursting over which its light still stands whole. */
    private static final double LIGHT_STAYS = 0.33;
    private static final float LANDS = 0.45f;
    private static final float BURST_CELLS = 3.4f;
    private static final float FLASH_CELLS = 5f;
    private static final float SHELL_CELLS = 1.3f;
    private static final float GLOW_CELLS = 3.2f;
    /** The most puddles of slag behind it, how far back the last lies and how far apart they fall. */
    private static final int PUDDLES = 11;
    private static final float SLAG_CELLS = 5.4f;
    private static final float PUDDLE_STEP_CELLS = 0.6f;
    /** By how much of a step a splash fell nearer the puddle before it. */
    private static final float SPLASH_NEARS = 0.4f;
    /** How much further aside of its way than it must a puddle falls at most, and how far on along it says which way it went. */
    private static final float ASIDE_CELLS = 0.16f;
    private static final float WAY_CELLS = 0.15f;
    /** How far along a lane from where it is nearest a puddle its bends are held against that. */
    private static final float NEAR_CELLS = 1.5f;
    /** The share of the slag's length over which a puddle wells out from under the core. */
    private static final double WELLS = 0.12;
    private static final int GOUT_TICKS = MomentLength.SLOW.ticks();
    private static final float GOUT_CELLS = 1.8f;
    private static final float GOUT_BACK_CELLS = 0.4f;
    private static final float TEAR_CELLS = 2.6f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return MoltenCorePoses.hurt(1f - mob.getHealthFraction()).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>(6);
        // Its slag lies under the shell, which stands.
        slag(draws, fight, fight.into(), 0f);
        draws.addAll(this.shell(fight, true));
        DefinedEnemyMob mob = fight.mob();
        Optional<MobShedding> shedding = mob.appearance().mechanic(MobShedding.class);
        if (shedding.isPresent()) {
            float since = fight.gameTime() + fight.into() - shedding.get().shedAt();
            Vec2 back = mob.appearance().stoodBack(GOUT_BACK_CELLS * mob.cellSize());
            BossDebrisDraw gout = fight.burst(EnemyLook.MOLTEN_CORE, back.x(), back.y(), GOUT_CELLS, since / GOUT_TICKS);
            if (gout != null) {
                draws.add(gout);
            }
        }
        return draws;
    }

    /**
     * Its slag, spilled aside of its way now and then as it walked, two puddles near each other and then none for a while, so
     * each lies where it fell and keeps its shape, the furthest back the coolest; {@code dark} of it gone dark from the far
     * end, sinking away at the last.
     */
    private static void slag(List<BossDraw> draws, BossFight fight, float into, float dark) {
        DefinedEnemyMob mob = fight.mob();
        float cell = mob.cellSize();
        double walked = mob.appearance().walked(into);
        double stands = mob.appearance().walked(1);
        int last = (int) (walked / (PUDDLE_STEP_CELLS * cell)) + 1;
        List<ArcLengthPath> lanes = lanesNear(fight, stands - walked);
        List<ColossusSlagDraw.Puddle> puddles = new ArrayList<>(PUDDLES);
        for (int laid = last; laid >= 0 && laid > last - PUDDLES; laid--) {
            boolean splash = laid % 2 == 1;
            double fell = (laid - (splash ? SPLASH_NEARS : 0) + 0.35 * Noise.of(laid, 1)) * PUDDLE_STEP_CELLS * cell;
            float far = (float) ((walked - fell) / (SLAG_CELLS * cell));
            if (far <= 0f || far >= 1f) {
                continue;
            }
            float heat = (1f - far) * (1f - Math.clamp(dark * 2f - (1f - far), 0f, 1f));
            float shows = (float) ((1 - Easing.inOut(0.75, 1, far)) * (1 - Easing.inOut(0.7, 1, dark)));
            int shape = 2 * (int) (Noise.of(laid, 4) * ColossusSlagDraw.SHAPES / 2) + (splash ? 1 : 0);
            Optional<Vec2> lies = lies(mob, lanes, stands - fell, laid, shape);
            if (lies.isPresent()) {
                puddles.add(new ColossusSlagDraw.Puddle((float) lies.get().x(), (float) lies.get().y(), shape, (float) Easing.inOut(0, WELLS, far), heat, shows));
            }
        }
        if (!puddles.isEmpty()) {
            draws.add(new ColossusSlagDraw(puddles, (int) cell));
        }
    }

    /**
     * The stretches of every lane that a puddle of its trail could touch the signs of, the trail beginning {@code from}
     * behind it: cut out once, so that no puddle is held against a whole lane.
     */
    private static List<ArcLengthPath> lanesNear(BossFight fight, double from) {
        DefinedEnemyMob mob = fight.mob();
        float cell = mob.cellSize();
        double half = SLAG_CELLS * cell / 2;
        Vec2 middle = mob.appearance().stoodBack(from + half);
        double reaches = half + (2 * (ColossusBossDraw.SIGNS_CELLS + SlagPoses.FURTHEST) + ASIDE_CELLS) * cell;
        List<ArcLengthPath> near = new ArrayList<>(4);
        for (ArcLengthPath lane : fight.ground().lanes()) {
            for (ArcLengthPath.Span span : lane.spansWithin(middle.x(), middle.y(), reaches)) {
                near.add(lane.around(span));
            }
        }
        return near;
    }

    /**
     * Where puddle {@code laid} of {@code shape} lies that fell {@code back} behind it: aside of its way by no less than keeps
     * all of it off the lane's signs, on the other side if another lane's are there; nowhere if they are there too.
     */
    private static Optional<Vec2> lies(DefinedEnemyMob mob, List<ArcLengthPath> lanes, double back, int laid, int shape) {
        float cell = mob.cellSize();
        Vec2 at = mob.appearance().stoodBack(back);
        Vec2 on = mob.appearance().stoodBack(back - WAY_CELLS * cell);
        double way = Math.hypot(on.x() - at.x(), on.y() - at.y());
        if (way < 1e-6) {
            return Optional.empty();
        }
        double side = Noise.of(laid, 2) < 0.5 ? -1 : 1;
        for (int turn = 0; turn < 2; turn++) {
            double nx = -side * (on.y() - at.y()) / way;
            double ny = side * (on.x() - at.x()) / way;
            double reaches = 0;
            for (SlagPoses.Pool pool : SlagPoses.pools(shape)) {
                reaches = Math.max(reaches, pool.radius() * SlagPoses.WAVERS - pool.x() * nx - pool.y() * ny);
            }
            double aside = (ColossusBossDraw.SIGNS_CELLS + reaches + ASIDE_CELLS * Noise.of(laid, 3)) * cell;
            Vec2 place = new Vec2(at.x() + nx * aside, at.y() + ny * aside);
            if (isClear(place, shape, lanes, cell)) {
                return Optional.of(place);
            }
            side = -side;
        }
        return Optional.empty();
    }

    /**
     * Whether a puddle of {@code shape} at {@code place} leaves the signs of every lane clear. Its pools are held against a
     * lane one by one only where that comes near enough to tell.
     */
    private static boolean isClear(Vec2 place, int shape, List<ArcLengthPath> lanes, float cell) {
        for (ArcLengthPath lane : lanes) {
            ArcLengthPath.Nearest nearest = lane.nearest(place.x(), place.y());
            if (nearest.distance() <= (SlagPoses.reach(shape) + ColossusBossDraw.SIGNS_CELLS) * cell && !isClear(place, shape, lane, nearest.along(), cell)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isClear(Vec2 place, int shape, ArcLengthPath lane, double along, float cell) {
        for (SlagPoses.Pool pool : SlagPoses.pools(shape)) {
            // A little less than it was laid by, or a bend it hugs would turn it away.
            double keeps = (pool.radius() * SlagPoses.WAVERS + ColossusBossDraw.SIGNS_CELLS * 0.97) * cell;
            if (lane.passesWithin(place.x() + pool.x() * cell, place.y() + pool.y() * cell, keeps, along - NEAR_CELLS * cell, along + NEAR_CELLS * cell)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        List<BossDraw> draws = new ArrayList<>(4);
        DefinedEnemyMob mob = fight.mob();
        OptionalInt died = mob.moments().ticksSince(Moment.DEATH, fight.gameTime());
        float since = died.isEmpty() ? 0f : died.getAsInt() + fight.into();
        // The game stands still as it bursts: its light is gone by the end of that, and its slag, cooling with it, soon after.
        float out = (float) Easing.inOut(LIGHT_STAYS, 1, fight.broken());
        if (out < 1f) {
            float left = 1f - out;
            draws.add(new BossLightDraw(EnemyLook.MOLTEN_CORE, x, footY, GLOW_CELLS * mob.cellSize() * left, true, 1f, left, 0f));
        }
        float cooled = COOLS_WITH_LIGHT * out + (1f - COOLS_WITH_LIGHT) * since / OUT_TICKS;
        if (cooled < 1f) {
            slag(draws, fight, 0f, cooled);
        }
        draws.addAll(this.shell(fight, false));
        BossDebrisDraw lump = fight.burst(EnemyLook.MOLTEN_CORE, x, footY, TEAR_CELLS, 0f);
        if (lump != null) {
            draws.add(lump.cooled(out));
        }
        return draws;
    }

    /** The shell it burst from, and while it bursts, the flash and the plates; {@code live} while the core walks. */
    private List<BossDraw> shell(BossFight fight, boolean live) {
        DefinedEnemyMob mob = fight.mob();
        OptionalInt born = mob.moments().ticksSince(Moment.ABILITY_SPAWN, fight.gameTime());
        Optional<ArcLengthPath> course = mob.appearance().course();
        if (born.isEmpty() || course.isEmpty()) {
            return List.of();
        }
        PathPose where = course.get().poseAt(mob.appearance().bornAt());
        float since = born.getAsInt() + fight.into();
        float cell = mob.cellSize();
        float x = (float) where.position().x();
        float y = (float) where.position().y();
        List<BossDraw> draws = new ArrayList<>(3);
        float burst = since / BURST_TICKS;
        if (live && burst < 1f) {
            draws.add(new BossWaveDraw(BossWaveDraw.Moment.BURSTS, EnemyLook.COLOSSUS, x, y, FLASH_CELLS * cell, true, burst));
            draws.add(fight.burst(EnemyLook.COLOSSUS, x, y, BURST_CELLS, burst));
        }
        draws.add(new ColossusDraw(Piece.SHELL, x, y, SHELL_CELLS * cell, (float) where.facingRadians(),
                Math.min(1f, burst / LANDS), Math.max(0f, 1f - since / COOL_TICKS)));
        return draws;
    }
}
