package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.NearestWallBreakRule;
import td.path.Shortcut;
import td.path.Vec2;
import td.ui.paint.MomentLength;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.EnemyLook;
import td.ui.render.TalosDraw;
import td.ui.render.TalosDraw.Piece;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what Talos brings with it: its shell as its own skin, plates flying off as its first breaks, and its fall:
 * it topples full length the way it faced, the ichor runs from its ankle along the seams of the floor to the wall its
 * fall brings down, which bursts, and both lie there for the rest of the level.
 */
final class TalosFrameBuilder implements BossBody, BossRemains {

    /** The one there is: it keeps nothing of its own. */
    static final TalosFrameBuilder FALL = new TalosFrameBuilder();

    private static final int TOPPLE_TICKS = MomentLength.SLOW.ticks();
    /** The ichor reaches the wall in this many ticks, however far it is. */
    private static final int RUN_TICKS = 10;
    private static final int COOL_TICKS = MomentLength.LONG.ticks() * 3;
    private static final int BURST_TICKS = MomentLength.LONG.ticks();
    private static final float LANDS = 0.4f;
    private static final float BURST_CELLS = 2.2f;
    /** How long it lies, in cells. */
    private static final float LENGTH_CELLS = 2.3f;
    /** How cool the ichor's track is once it has cooled. */
    private static final float COOLED = 0.15f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return TalosPoses.of(mob).number();
    }

    @Override
    public boolean showsShield(DefinedEnemyMob mob) {
        return true;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        return fight.shed(at.x(), footY);
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
        DefinedEnemyMob mob = fight.mob();
        OptionalInt ticks = mob.moments().ticksSince(Moment.DEATH, fight.gameTime());
        if (ticks.isEmpty()) {
            return List.of();
        }
        float since = ticks.getAsInt() + fight.into();
        float cell = mob.cellSize();
        float facing = (float) mob.appearance().headingRadians();
        List<BossDraw> draws = new ArrayList<>();
        Optional<Shortcut> wall = NearestWallBreakRule.nearest(mob.appearance().lane(), new Vec2(x, footY));
        wall.ifPresent(broke -> {
            draws.add(ichor(x, footY, broke, Math.min(1f, since / RUN_TICKS), Math.max(COOLED, 1f - since / COOL_TICKS)));
            float burst = (since - RUN_TICKS) / BURST_TICKS;
            if (burst >= 0f && burst < 1f) {
                draws.add(new BossDebrisDraw(EnemyLook.TALOS, (float) broke.middle().x(), (float) broke.middle().y(),
                        BURST_CELLS * cell, Math.min(1f, burst / LANDS), 1f - burst * burst));
            }
        });
        draws.add(new TalosDraw(Piece.BODY, x, footY, LENGTH_CELLS * cell, facing, x, footY, Math.min(1f, since / TOPPLE_TICKS), 0f));
        return draws;
    }

    @Override
    public List<BossDraw> remains(Left left, float cell) {
        float x = (float) left.at().x();
        float y = (float) left.at().y();
        List<BossDraw> draws = new ArrayList<>();
        left.broke().ifPresent(broke -> draws.add(ichor(x, y, broke, 1f, COOLED)));
        draws.add(new TalosDraw(Piece.BODY, x, y, LENGTH_CELLS * cell, (float) left.facingRadians(), x, y, 1f, 0f));
        return draws;
    }

    private static TalosDraw ichor(float x, float y, Shortcut broke, float share, float heat) {
        return new TalosDraw(Piece.ICHOR, x, y, 0f, 0f, (float) broke.middle().x(), (float) broke.middle().y(), share, heat);
    }
}
