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
import td.ui.render.PathMarkerDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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
    /** The strip down its middle left to the lane's signs, both sides of it; the lava may lap the tips of their wings. */
    private static final float SIGNS_CELLS = (float) (2 * PathMarkerDraw.STRIP_CELLS);
    /** How much shorter than the lane the straight way between two bends is where the lane turns a corner, and into how many steps it is looked for. */
    private static final double CUTS_CORNER = 0.01;
    private static final int KNEE_STEPS = 9;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return CalderaPoses.of(mob).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        boolean isErupted = CalderaPoses.hasErupted(fight.mob());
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
        CalderaCrust crust = CalderaCrust.of(fight, at);
        boolean isWarm = crust.state() == Crust.WARM;
        List<BossDraw> draws = new ArrayList<>();
        if (crust.state() == Crust.FROZEN) {
            draws.add(piece(Piece.CORE, fight, at, craterY, CORE_CELLS, 1f));
        } else if (CalderaPoses.hasErupted(fight.mob())) {
            draws.add(piece(Piece.FIRE, fight, at, craterY, FIRE_CELLS, isWarm ? 1f : COLD_FIRE));
        } else {
            draws.add(piece(Piece.SMOKE, fight, at, craterY, SMOKE_CELLS, isWarm ? 1f : 0f));
        }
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
        List<Optional<Vec2>> knees = new ArrayList<>();
        knees.add(Optional.empty());
        for (int i = 1; i < course.size() - 1; i++) {
            knees.add(knee(mob, course.get(i), course.get(i + 1), walked - (first - i + 1) * apart, apart));
        }
        return new CalderaTrailDraw(course, knees, first + 1, (float) (bends - first),
                (isErupted ? TRAIL_ERUPTED_CELLS : TRAIL_CELLS) * mob.cellSize(), SIGNS_CELLS * mob.cellSize(), at.signAlpha());
    }

    /** Where the lane is farthest from the straight way between two bends that are {@code apart} on it, the nearer {@code back} from where it stands; empty where it hardly leaves it. */
    private static Optional<Vec2> knee(DefinedEnemyMob mob, Vec2 bend, Vec2 next, double back, double apart) {
        double dx = next.x() - bend.x();
        double dy = next.y() - bend.y();
        double straight = Math.hypot(dx, dy);
        if (straight > (1 - CUTS_CORNER) * apart) {
            return Optional.empty();
        }
        Vec2 knee = bend;
        double farthest = 0;
        for (int step = 1; step < KNEE_STEPS; step++) {
            Vec2 at = mob.appearance().stoodBack(back + step * apart / KNEE_STEPS);
            double off = Math.abs((at.x() - bend.x()) * dy - (at.y() - bend.y()) * dx);
            if (off > farthest) {
                farthest = off;
                knee = at;
            }
        }
        return farthest > 0 ? Optional.of(knee) : Optional.empty();
    }

    private static CalderaDraw piece(Piece piece, BossFight fight, EnemyStatusSpot at, float y, float cells, float share) {
        return new CalderaDraw(piece, at.x(), y, cells * fight.mob().cellSize(), fight.mob().appearance().headingRadians(),
                share, at.seconds(), at.signAlpha());
    }
}
