package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.path.Vec2;
import td.ui.enemy.CalderaPoses.Crust;
import td.ui.paint.Easing;
import td.ui.render.BossDraw;
import td.ui.render.CalderaCrustDraw.Layer;
import td.ui.render.CalderaDraw;
import td.ui.render.CalderaDraw.Piece;
import td.ui.render.CalderaTrailDraw;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes what the Caldera has round it: its crust ({@link CalderaCrust}), the lava it leaves on its path, the smoke
 * or the fire in its crater, and its eruption with what that throws over the board.
 */
final class CalderaFrameBuilder implements BossBody {

    private static final float FISSURES_CELLS = 2.6f;
    private static final float CORE_CELLS = 1.6f;
    private static final float SMOKE_CELLS = 1.5f;
    private static final float FIRE_CELLS = 2.2f;
    private static final float RAYS_CELLS = 3.2f;
    private static final float LAKE_CELLS = 1.9f;
    private static final float BURST_CELLS = 3.4f;
    private static final float CRACK_CELLS = 2.2f;
    private static final float SLAM_CELLS = 2.6f;
    private static final float COLD_FIRE = 0.5f;
    /** Its trail: how far apart it bends, then how many bends it has and how wide it is, before it erupts and after. */
    private static final float BEND_CELLS = 0.45f;
    private static final int BENDS = 12;
    private static final int BENDS_ERUPTED = 22;
    private static final float TRAIL_CELLS = 0.55f;
    private static final float TRAIL_ERUPTED_CELLS = 1.1f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return CalderaPoses.of(mob).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        boolean isErupted = CalderaPoses.of(fight.mob()).erupted();
        draws.add(trail(fight, at, footY, isErupted));
        float gathered = BossFight.gathered(fight.mob());
        float since = CalderaCrust.sinceErupted(fight);
        float cooled = since / CalderaPoses.WRECK_SECONDS;
        if (isErupted) {
            draws.add(piece(Piece.LAKE, fight, at, footY, LAKE_CELLS, since < 0f ? 1f : Math.min(1f, since)));
        }
        if (gathered < 1f || since >= 0f) {
            float cracked = gathered < 1f ? gathered * gathered : 1f - (float) Easing.inOut(0.6, 1, cooled);
            draws.add(piece(Piece.FISSURES, fight, at, footY, FISSURES_CELLS, cracked));
        }
        if (since >= 0f) {
            draws.add(piece(Piece.WRECK, fight, at, footY, CalderaPoses.ERUPTION_CELLS, cooled));
        }
        CalderaCrust crust = CalderaCrust.of(fight, at);
        if (crust.flash() >= 0f && crust.flash() < 1f) {
            float cells = crust.shut() ? SLAM_CELLS : crust.state() == Crust.FROZEN ? BURST_CELLS : CRACK_CELLS;
            draws.add(piece(crust.shut() ? Piece.SLAM : Piece.BURST, fight, at, footY, cells, crust.flash()));
        }
        draws.add(crust.draw(crust.lies() ? Layer.LYING : Layer.BEHIND, fight, at, footY));
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        float craterY = footY - fight.mob().getBodyScale() * CalderaPoses.CRATER_UP;
        CalderaPoses worn = CalderaPoses.of(fight.mob());
        boolean isWarm = worn.crust() == Crust.WARM;
        List<BossDraw> draws = new ArrayList<>();
        if (worn.crust() == Crust.FROZEN) {
            draws.add(piece(Piece.CORE, fight, at, craterY, CORE_CELLS, 1f));
        } else if (worn.erupted()) {
            draws.add(piece(Piece.FIRE, fight, at, craterY, FIRE_CELLS, isWarm ? 1f : COLD_FIRE));
        } else {
            draws.add(piece(Piece.SMOKE, fight, at, craterY, SMOKE_CELLS, isWarm ? 1f : 0f));
        }
        CalderaCrust crust = CalderaCrust.of(fight, at);
        if (!crust.lies()) {
            draws.add(crust.draw(Layer.BEFORE, fight, at, footY));
        }
        float gathered = BossFight.gathered(fight.mob());
        if (gathered < 1f) {
            draws.add(piece(Piece.RAYS, fight, at, craterY, RAYS_CELLS, gathered));
        }
        float erupted = CalderaCrust.sinceErupted(fight) / CalderaPoses.ERUPTION_SECONDS;
        if (erupted >= 0f && erupted < 1f) {
            draws.add(piece(Piece.ERUPTION, fight, at, craterY, CalderaPoses.ERUPTION_CELLS, erupted));
        }
        return draws;
    }

    /** The lava on the ground it has walked over, each bend where it first was. */
    private static CalderaTrailDraw trail(BossFight fight, EnemyStatusSpot at, float footY, boolean isErupted) {
        DefinedEnemyMob mob = fight.mob();
        double apart = BEND_CELLS * mob.cellSize();
        double walked = mob.appearance().walked(1.0);
        double bends = mob.appearance().walked(fight.into()) / apart;
        int first = (int) Math.floor(bends);
        List<Vec2> course = new ArrayList<>();
        course.add(new Vec2(at.x(), footY));
        for (int i = 0; i < (isErupted ? BENDS_ERUPTED : BENDS) && i <= first; i++) {
            course.add(mob.appearance().stoodBack(walked - (first - i) * apart));
        }
        return new CalderaTrailDraw(course, first + 1, (float) (bends - first),
                (isErupted ? TRAIL_ERUPTED_CELLS : TRAIL_CELLS) * mob.cellSize(), at.signAlpha());
    }

    private static CalderaDraw piece(Piece piece, BossFight fight, EnemyStatusSpot at, float y, float cells, float share) {
        return new CalderaDraw(piece, at.x(), y, cells * fight.mob().cellSize(), fight.mob().appearance().headingRadians(),
                share, at.seconds(), at.signAlpha());
    }
}
