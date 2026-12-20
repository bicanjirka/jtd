package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobShedding;
import td.path.ArcLengthPath;
import td.path.PathPose;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.BossLightDraw;
import td.ui.render.ColossusDraw;
import td.ui.render.ColossusDraw.Piece;
import td.ui.render.EnemyLook;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what the Molten Core brings with it out of the shell it bursts from: the plates flying off, the flash, and
 * the lower shell left standing cold where it burst, for as long as the core lies listed; a trail of slag drops behind
 * it, cooling the further back they lie and lying where they fell; a gout of fire torn off its back each time it bleeds;
 * and as the core is killed, its light drawing back into it and going out, its last swarm tearing free and its trail
 * going dark from the far end. A core that came from no shell has none of the shell.
 */
final class MoltenCoreFrameBuilder implements BossBody {

    private static final int BURST_TICKS = MomentLength.SLOW.ticks();
    private static final int COOL_TICKS = MomentLength.SLOW.ticks() * 6;
    private static final int OUT_TICKS = MomentLength.SLOW.ticks() * 2;
    private static final float LANDS = 0.45f;
    private static final float BURST_CELLS = 3.4f;
    private static final float FLASH_CELLS = 5f;
    private static final float SHELL_CELLS = 1.5f;
    private static final float GLOW_CELLS = 3.2f;
    /** The most drops of slag behind it. */
    private static final int DROPS = 12;
    private static final float DROP_STEP_CELLS = 0.45f;
    private static final float DROP_CELLS = 0.16f;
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
        List<BossDraw> draws = new ArrayList<>(DROPS + 4);
        draws.addAll(this.shell(fight, true));
        slag(draws, fight.mob(), fight.into(), 0f);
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
     * Its slag drops, laid at even steps of what it walked so each lies where it fell, the furthest back the coolest;
     * {@code dark} of them gone dark from the far end.
     */
    private static void slag(List<BossDraw> draws, DefinedEnemyMob mob, float into, float dark) {
        float cell = mob.cellSize();
        double step = DROP_STEP_CELLS * cell;
        double walked = mob.appearance().walked(into);
        double first = walked % step;
        for (int i = 0; i < DROPS; i++) {
            double back = first + (i + 1) * step;
            if (back > walked) {
                return;
            }
            float cooled = Math.clamp(dark * DROPS - (DROPS - 1 - i), 0f, 1f);
            float heat = (1f - (float) (back / (step * (DROPS + 1)))) * (1f - cooled);
            Vec2 at = mob.appearance().stoodBack(back);
            draws.add(new ColossusDraw(Piece.SLAG, (float) at.x(), (float) at.y(), DROP_CELLS * cell, 0f, 0f, heat));
        }
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        List<BossDraw> draws = new ArrayList<>(this.shell(fight, false));
        DefinedEnemyMob mob = fight.mob();
        OptionalInt died = mob.moments().ticksSince(Moment.DEATH, fight.gameTime());
        float since = died.isEmpty() ? 0f : died.getAsInt() + fight.into();
        // The game stands still as it falls: the light draws in by the turn's share, else by ticks.
        float out = mob.appearance().phase().fellStill() ? 1f - BossFight.gathered(mob) : Math.min(1f, since / OUT_TICKS);
        if (out < 1f) {
            float left = 1f - (float) Easing.inOut(out);
            draws.add(new BossLightDraw(EnemyLook.MOLTEN_CORE, x, footY, GLOW_CELLS * mob.cellSize() * left, true, 1f, left, 0f));
            slag(draws, mob, 0f, out);
            BossDebrisDraw tear = fight.burst(EnemyLook.MOLTEN_CORE, x, footY, TEAR_CELLS, out * 2f);
            if (tear != null) {
                draws.add(tear);
            }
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
            draws.add(new BossLightDraw(EnemyLook.COLOSSUS, x, y, FLASH_CELLS * cell * (0.4f + 0.6f * (float) Easing.out(burst)), true, 1f,
                    (1f - burst) * (1f - burst), 0f));
            draws.add(fight.burst(EnemyLook.COLOSSUS, x, y, BURST_CELLS, burst));
        }
        draws.add(new ColossusDraw(Piece.SHELL, x, y, SHELL_CELLS * cell, (float) where.facingRadians(),
                Math.min(1f, burst / LANDS), Math.max(0f, 1f - since / COOL_TICKS)));
        return draws;
    }
}
