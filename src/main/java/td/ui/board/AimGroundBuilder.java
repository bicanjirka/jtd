package td.ui.board;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.path.ArcLengthPath;
import td.path.Lane;
import td.path.Vec2;
import td.tower.spell.AimMark;
import td.ui.render.AimDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Collects what the spell in the player's hand reaches on the ground, in the order the engine names it. */
final class AimGroundBuilder {

    /** A share of a cell: how wide a stretch of a path is drawn. */
    private static final float TRAIL_SHARE = 0.7f;

    private final List<Lane> paths;
    private final int scale;
    private final double interpolationAlpha;
    private final List<AimDraw.Ground> marks = new ArrayList<>();

    AimGroundBuilder(List<Lane> paths, int scale, double interpolationAlpha) {
        this.paths = paths;
        this.scale = scale;
        this.interpolationAlpha = interpolationAlpha;
    }

    List<AimDraw.Ground> marks() {
        return List.copyOf(this.marks);
    }

    void addRing(AimMark.Ring ring) {
        this.addCircle(circle(ring.at(), ring.radius()), ring.role());
    }

    void addAround(AimMark.Around around) {
        this.addCircle(circle(drawnAt(around.enemy(), this.interpolationAlpha), around.radius()), around.role());
    }

    private void addCircle(AimDraw.Circle circle, AimMark.Role role) {
        this.marks.add(switch (role) {
            case REACH -> new AimDraw.Reach(circle);
            case SNAP -> new AimDraw.Search(circle);
        });
    }

    /** The light under a unit, if it is one the spell takes. */
    void addFootlight(AimDraw.Circle unit, boolean taken) {
        if (taken) {
            this.marks.add(new AimDraw.Footlight(unit));
        }
    }

    void addShot(AimMark.Shot shot) {
        this.marks.add(new AimDraw.Shot(way(shot.from(), drawnAt(shot.to(), this.interpolationAlpha)), shot.width()));
    }

    void addFlight(AimMark.Lane lane) {
        this.marks.add(new AimDraw.Flight(way(lane.from(), lane.to()), lane.width()));
    }

    void addFooting(AimMark.Stone stone) {
        this.marks.add(new AimDraw.Footing(circle(stone.at(), stone.radius())));
    }

    void addStrike(AimMark.Strike strike) {
        this.marks.add(new AimDraw.Strike(way(strike.from(), strike.to()), landings(strike)));
    }

    /** What {@code strike} drops, as it is drawn. */
    private static List<AimDraw.Landing> landings(AimMark.Strike strike) {
        List<AimDraw.Landing> landings = new ArrayList<>(strike.landings().size());
        for (AimMark.Landing landing : strike.landings()) {
            landings.add(new AimDraw.Landing(circle(landing.at(), landing.radius()), switch (landing.shell()) {
                case PLAIN -> AimDraw.Shell.PLAIN;
                case CALLING -> AimDraw.Shell.CALLING;
                case NUKE -> AimDraw.Shell.NUKE;
            }));
        }
        return landings;
    }

    /** The stretch of its path {@code stretch} names, if that path is still there. */
    void addTrail(AimMark.Stretch stretch) {
        if (stretch.pathIndex() >= this.paths.size()) {
            return;
        }
        Optional<ArcLengthPath> lane = this.paths.get(stretch.pathIndex()).course();
        if (lane.isEmpty()) {
            return;
        }
        ArcLengthPath path = lane.get();
        double length = path.totalLength();
        List<Vec2> points = new ArcLengthPath.Stretch(path, Math.min(stretch.from(), length),
                Math.min(stretch.to(), length)).points();
        if (points.size() < 2) {
            return;
        }
        this.marks.add(new AimDraw.Trail(points, TRAIL_SHARE * this.scale, switch (stretch.role()) {
            case CROWD -> AimDraw.TrailRole.CROWD;
            case PREY -> AimDraw.TrailRole.PREY;
        }));
    }

    static AimDraw.Circle circle(Vec2 at, float radius) {
        return new AimDraw.Circle((float) at.x(), (float) at.y(), radius);
    }

    static AimDraw.Way way(Vec2 from, Vec2 to) {
        return new AimDraw.Way((float) from.x(), (float) from.y(), (float) to.x(), (float) to.y());
    }

    /** Where {@code enemy} is drawn between the last two ticks. */
    static Vec2 drawnAt(EnemyMob enemy, double interpolationAlpha) {
        DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
        double x = mob.appearance().prevX();
        double y = mob.appearance().prevY();
        return new Vec2(x + (enemy.getX() - x) * interpolationAlpha, y + (enemy.getY() - y) * interpolationAlpha);
    }
}
