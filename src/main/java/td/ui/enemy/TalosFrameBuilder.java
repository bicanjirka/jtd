package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobWallBreak;
import td.path.Shortcut;
import td.path.Vec2;
import td.ui.paint.MomentLength;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.EnemyLook;
import td.ui.render.TalosDraw;
import td.ui.render.TalosShellDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what Talos brings with it: its shell as its own skin, plates flying off as its first breaks, and its death,
 * through the standstill it holds: it sinks to its knees and the nail comes out of its ankle, its vein drains dark, and
 * with its last move it throws its shell over the maze onto the wall it brings down, which bursts as play goes on. It
 * kneels there cooling, a statue, for the rest of the level, the shell beside the hole.
 */
final class TalosFrameBuilder implements BossBody, BossRemains {

    /** The one there is: it keeps nothing of its own. */
    static final TalosFrameBuilder FALL = new TalosFrameBuilder();

    /** Through the standstill: it has knelt by the first mark, drained by the second, and thrown by the third. */
    private static final float KNELT = 0.25f;
    private static final float DRAINED = 0.5f;
    private static final float THROWN = 0.85f;
    /** It cools a tone at a time, one in each such stretch. */
    private static final int COOL_STEP_TICKS = MomentLength.LONG.ticks() * 2;
    private static final int COOL_STEPS = 4;
    private static final int BURST_TICKS = MomentLength.LONG.ticks();
    private static final float BURST_CELLS = 2.2f;
    /** How tall it kneels and how wide its shell is, in cells. */
    private static final float STATUE_CELLS = 1.3f;
    private static final float SHELL_CELLS = 0.85f;
    /** The shell lands this far short of the wall, back towards where it was thrown from. */
    private static final float SHORT_CELLS = 0.45f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return TalosPoses.of(mob).number();
    }

    @Override
    public boolean showsShield(DefinedEnemyMob mob) {
        return true;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        DefinedEnemyMob mob = fight.mob();
        OptionalInt ticks = mob.moments().ticksSince(Moment.DEATH, fight.gameTime());
        if (ticks.isEmpty()) {
            return List.of();
        }
        float since = ticks.getAsInt() + fight.into();
        // With no standstill (none to hold, or one over) its death is as far through as it goes.
        float share = ticks.getAsInt() == 0 ? mob.appearance().phase().stillFor(fight.gameTime()).orElse(1f) : 1f;
        float cell = mob.cellSize();
        float facing = (float) mob.appearance().headingRadians();
        float heat = 1f - (float) Math.min(COOL_STEPS, (int) (since / COOL_STEP_TICKS)) / COOL_STEPS;
        List<BossDraw> draws = new ArrayList<>();
        Optional<MobWallBreak> breaks = mob.appearance().mechanic(MobWallBreak.class);
        if (breaks.isPresent() && breaks.get().aimed().isPresent()) {
            Shortcut wall = breaks.get().aimed().get();
            float flown = Math.clamp((share - DRAINED) / (THROWN - DRAINED), 0f, 1f);
            if (flown > 0f) {
                draws.add(shell(x, footY, wall, flown, heat, cell));
            }
            BossDebrisDraw burst = fight.burst(EnemyLook.TALOS, wall.middle().x(), wall.middle().y(), BURST_CELLS, (since - 1) / BURST_TICKS);
            if (burst != null) {
                draws.add(burst);
            }
        }
        draws.add(new TalosDraw(x, footY, STATUE_CELLS * cell, facing, Math.min(1f, share / KNELT),
                1f - Math.clamp((share - KNELT) / (DRAINED - KNELT), 0f, 1f), heat));
        return draws;
    }

    @Override
    public List<BossDraw> remains(Left left, float cell) {
        float x = (float) left.at().x();
        float y = (float) left.at().y();
        List<BossDraw> draws = new ArrayList<>();
        if (left.broke().isPresent()) {
            draws.add(shell(x, y, left.broke().get(), 1f, 0f, cell));
        }
        draws.add(new TalosDraw(x, y, STATUE_CELLS * cell, (float) left.facingRadians(), 1f, 0f, 0f));
        return draws;
    }

    /** Its shell thrown from ({@code x, y}) to land just short of {@code wall}, {@code flown} of the way. */
    private static TalosShellDraw shell(float x, float y, Shortcut wall, float flown, float heat, float cell) {
        Vec2 middle = wall.middle();
        double dx = x - middle.x();
        double dy = y - middle.y();
        double far = Math.max(1e-6, Math.hypot(dx, dy));
        double back = Math.min(far, SHORT_CELLS * cell);
        return new TalosShellDraw(x, y, (float) (middle.x() + dx / far * back), (float) (middle.y() + dy / far * back), SHELL_CELLS * cell,
                flown, heat);
    }
}
