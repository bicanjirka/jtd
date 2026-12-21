package td.ui.board;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.path.ArcLengthPath;
import td.path.Path;
import td.spell.AimSight;
import td.tower.Tower;
import td.tower.spell.AimMark;
import td.ui.render.AimDraw;
import td.ui.render.AimGroundDraw;
import td.ui.render.AimSignDraw;
import td.ui.render.PlacedDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes the spell in the player's hand from what the engine sees of it: what it reaches on the ground, and over
 * everything the units it would take, the name of the first, and the tower that would cast it. Keeps nothing between
 * frames.
 */
final class AimFrameBuilder {

    /** How far out of an enemy's body the ring round it stands, and the least it stands out at all. */
    private static final float UNIT_RING_FACTOR = 1.25f;
    private static final float UNIT_RING_MIN = 9f;
    /** A share of a cell: how far out of the tower's middle the ring round the casting tower stands. */
    private static final float CASTER_RING_SHARE = 0.55f;
    /** A share of a cell: how far out of a tower's middle the ring round a tower the spell takes stands. */
    private static final float ALLY_RING_SHARE = 0.45f;
    /** A share of a cell: how wide a stretch of a path is drawn. */
    private static final float TRAIL_SHARE = 0.6f;
    /** A share of a cell: how far above the unit its name stands. */
    private static final float LABEL_RISE_SHARE = 0.75f;

    private AimFrameBuilder() {
    }

    /** The aim's draws, placed, a stretch on {@code paths}; none for a sight that shows nothing. */
    static List<PlacedDraw> build(AimSight sight, List<Path> paths, int scale, double interpolationAlpha,
                                  float nearestFoot) {
        List<AimDraw.Circle> rings = new ArrayList<>();
        List<AimDraw.Band> lanes = new ArrayList<>();
        List<AimDraw.Trail> trails = new ArrayList<>();
        List<AimDraw.Square> cells = new ArrayList<>();
        List<AimDraw.Circle> units = new ArrayList<>();
        Optional<AimDraw.Label> label = Optional.empty();
        for (AimMark mark : sight.marks()) {
            switch (mark) {
                case AimMark.Ring ring -> rings.add(new AimDraw.Circle((float) ring.at().x(), (float) ring.at().y(),
                        ring.radius()));
                case AimMark.Lane lane -> lanes.add(new AimDraw.Band((float) lane.from().x(), (float) lane.from().y(),
                        (float) lane.to().x(), (float) lane.to().y(), lane.width()));
                case AimMark.Cell cell -> cells.add(new AimDraw.Square(cell.cellX() * scale, cell.cellY() * scale,
                        scale));
                case AimMark.Unit unit -> {
                    AimDraw.Circle ring = unitRing(unit.enemy(), interpolationAlpha);
                    units.add(ring);
                    if (label.isEmpty()) {
                        label = Optional.of(new AimDraw.Label(nameOf(unit.enemy()), ring.x(),
                                ring.y() - ring.radius() - LABEL_RISE_SHARE * scale));
                    }
                }
                case AimMark.Ally ally -> {
                    AimDraw.Circle ring = new AimDraw.Circle((float) ally.at().x(), (float) ally.at().y(),
                            ALLY_RING_SHARE * scale);
                    units.add(ring);
                    if (label.isEmpty()) {
                        label = Optional.of(new AimDraw.Label(ally.name(), ring.x(),
                                ring.y() - ring.radius() - LABEL_RISE_SHARE * scale));
                    }
                }
                case AimMark.Stretch stretch -> {
                    Optional<AimDraw.Trail> trail = trailOf(stretch, paths, scale);
                    if (trail.isPresent()) {
                        trails.add(trail.get());
                    }
                }
            }
        }
        Optional<AimDraw.Circle> caster = sight.caster().isPresent()
                ? Optional.of(casterRing(sight.caster().get(), scale)) : Optional.empty();
        List<PlacedDraw> placed = new ArrayList<>(2);
        if (!rings.isEmpty() || !lanes.isEmpty() || !trails.isEmpty() || !cells.isEmpty()) {
            placed.add(PlacedDraw.of(new AimGroundDraw(sight.valid(), rings, lanes, trails, cells), 0f));
        }
        if (!units.isEmpty() || caster.isPresent()) {
            placed.add(PlacedDraw.of(new AimSignDraw(sight.valid(), units, label, caster), nearestFoot));
        }
        return placed;
    }

    /** The stretch of its path {@code stretch} names, if that path is still there. */
    private static Optional<AimDraw.Trail> trailOf(AimMark.Stretch stretch, List<Path> paths, int scale) {
        if (stretch.pathIndex() >= paths.size()) {
            return Optional.empty();
        }
        Optional<ArcLengthPath> lane = ArcLengthPath.of(paths.get(stretch.pathIndex()));
        if (lane.isEmpty()) {
            return Optional.empty();
        }
        ArcLengthPath path = lane.get();
        double length = path.totalLength();
        return Optional.of(new AimDraw.Trail(new ArcLengthPath.Stretch(path, Math.min(stretch.from(), length),
                Math.min(stretch.to(), length)).points(), TRAIL_SHARE * scale));
    }

    private static AimDraw.Circle unitRing(EnemyMob enemy, double alpha) {
        DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
        float x = (float) (mob.appearance().prevX() + (enemy.getX() - mob.appearance().prevX()) * alpha);
        float y = (float) (mob.appearance().prevY() + (enemy.getY() - mob.appearance().prevY()) * alpha);
        return new AimDraw.Circle(x, y, Math.max(UNIT_RING_FACTOR * enemy.getBodyScale(), UNIT_RING_MIN));
    }

    private static String nameOf(EnemyMob enemy) {
        return enemy.accept(EnemyMobVisitor.AS_DEFINED).definition().title();
    }

    private static AimDraw.Circle casterRing(Tower tower, int scale) {
        return new AimDraw.Circle(tower.getX(), tower.getY(), CASTER_RING_SHARE * scale);
    }
}
