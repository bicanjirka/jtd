package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.path.PathPose;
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
 * the lower shell left standing cold where it burst, for as long as the core lies listed; and as the core is killed, its
 * light drawing back into it and going out. A core that came from no shell has none.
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

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        return this.shell(fight, true);
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
        List<BossDraw> draws = new ArrayList<>(this.shell(fight, false));
        DefinedEnemyMob mob = fight.mob();
        OptionalInt died = mob.moments().ticksSince(Moment.DEATH, fight.gameTime());
        float since = died.isEmpty() ? 0f : died.getAsInt() + fight.into();
        // The game stands still as it falls: the light draws in by the turn's share, else by ticks.
        float out = mob.appearance().phase().fellStill() ? 1f - BossFight.gathered(mob) : Math.min(1f, since / OUT_TICKS);
        if (out < 1f) {
            float left = 1f - (float) Easing.inOut(out);
            draws.add(new BossLightDraw(EnemyLook.MOLTEN_CORE, x, footY, GLOW_CELLS * mob.cellSize() * left, true, left));
        }
        return draws;
    }

    /** The shell it burst from, and while it bursts, the flash and the plates; {@code live} while the core walks. */
    private List<BossDraw> shell(BossFight fight, boolean live) {
        DefinedEnemyMob mob = fight.mob();
        OptionalInt born = mob.moments().ticksSince(Moment.ABILITY_SPAWN, fight.gameTime());
        Optional<PathPose> where = born.isEmpty() ? Optional.empty()
                : mob.appearance().course().map(course -> course.poseAt(mob.appearance().bornAt()));
        if (where.isEmpty()) {
            return List.of();
        }
        float since = born.getAsInt() + fight.into();
        float cell = mob.cellSize();
        float x = (float) where.get().position().x();
        float y = (float) where.get().position().y();
        List<BossDraw> draws = new ArrayList<>(3);
        float burst = since / BURST_TICKS;
        if (live && burst < 1f) {
            draws.add(new BossLightDraw(EnemyLook.COLOSSUS, x, y, FLASH_CELLS * cell * (0.4f + 0.6f * (float) Easing.out(burst)), true,
                    (1f - burst) * (1f - burst)));
            draws.add(new BossDebrisDraw(EnemyLook.COLOSSUS, x, y, BURST_CELLS * cell, Math.min(1f, burst / LANDS),
                    1f - burst * burst));
        }
        draws.add(new ColossusDraw(Piece.SHELL, x, y, SHELL_CELLS * cell, (float) where.get().facingRadians(),
                Math.min(1f, burst / LANDS), Math.max(0f, 1f - since / COOL_TICKS)));
        return draws;
    }
}
