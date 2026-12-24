package td.ui.board;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.path.ArcLengthPath;
import td.path.Lane;
import td.path.Vec2;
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
    /** A share of a cell: how wide the cross is where an aim that casts nothing was aimed. */
    private static final float CROSS_SHARE = 0.42f;
    /** A share of a cell: how far above the unit its name stands. */
    private static final float LABEL_RISE_SHARE = 0.75f;

    private AimFrameBuilder() {
    }

    /** The aim's draws, placed, a stretch on its lane of {@code paths}; none for a sight that shows nothing. */
    static List<PlacedDraw> build(AimSight sight, List<Lane> paths, int scale, double interpolationAlpha,
                                  float nearestFoot) {
        List<AimDraw.Ring> rings = new ArrayList<>();
        List<AimDraw.Ring> landings = new ArrayList<>();
        List<AimDraw.Band> lanes = new ArrayList<>();
        List<AimDraw.Trail> trails = new ArrayList<>();
        List<AimDraw.Square> cells = new ArrayList<>();
        List<AimDraw.Circle> units = new ArrayList<>();
        Optional<AimDraw.Label> label = Optional.empty();
        for (AimMark mark : sight.marks()) {
            switch (mark) {
                case AimMark.Ring ring -> {
                    AimDraw.Ring drawn = new AimDraw.Ring((float) ring.at().x(), (float) ring.at().y(), ring.radius(),
                            roleOf(ring.role()));
                    rings.add(drawn);
                    if (drawn.role().landsShell()) {
                        landings.add(drawn);
                    }
                }
                case AimMark.Lane lane -> lanes.add(new AimDraw.Band((float) lane.from().x(), (float) lane.from().y(),
                        (float) lane.to().x(), (float) lane.to().y(), lane.width()));
                case AimMark.Around around -> {
                    AimDraw.Circle on = unitRing(around.enemy(), interpolationAlpha);
                    rings.add(new AimDraw.Ring(on.x(), on.y(), around.radius(), roleOf(around.role())));
                }
                case AimMark.Stone stone -> rings.add(new AimDraw.Ring((float) stone.at().x(), (float) stone.at().y(),
                        stone.radius(), AimDraw.RingRole.REACH));
                case AimMark.Lit lit -> units.add(new AimDraw.Circle((float) lit.at().x(), (float) lit.at().y(),
                        ALLY_RING_SHARE * scale));
                case AimMark.Course _, AimMark.Shot _ -> {
                }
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
        List<AimDraw.Circle> crosses = sight.valid() ? List.of()
                : aimedAt(rings, landings, lanes, trails, cells, !units.isEmpty(), CROSS_SHARE * scale);
        Optional<AimDraw.Circle> caster = sight.caster().isPresent()
                ? Optional.of(casterRing(sight.caster().get(), scale)) : Optional.empty();
        List<PlacedDraw> placed = new ArrayList<>(2);
        if (!rings.isEmpty() || !lanes.isEmpty() || !trails.isEmpty() || !cells.isEmpty()) {
            placed.add(PlacedDraw.of(new AimGroundDraw(sight.valid(), rings, lanes, trails, cells), 0f));
        }
        if (!units.isEmpty() || !landings.isEmpty() || !crosses.isEmpty() || caster.isPresent()) {
            placed.add(PlacedDraw.of(new AimSignDraw(sight.valid(), units, landings, crosses, label, caster),
                    nearestFoot));
        }
        return placed;
    }

    /**
     * Where an aim that casts nothing was aimed, each a circle {@code size} round: the middle of a reach (unless a unit
     * it would take is crossed already), the first landing of a strike, the middle of a flight, the near end of a stretch
     * an enemy must be on, its far end being the board's edge, the middle of a cell.
     */
    private static List<AimDraw.Circle> aimedAt(List<AimDraw.Ring> rings, List<AimDraw.Ring> landings,
                                                List<AimDraw.Band> lanes, List<AimDraw.Trail> trails,
                                                List<AimDraw.Square> cells, boolean unitCrossed, float size) {
        List<AimDraw.Circle> crosses = new ArrayList<>();
        for (AimDraw.Ring ring : rings) {
            if (ring.role() == AimDraw.RingRole.REACH && !unitCrossed) {
                crosses.add(new AimDraw.Circle(ring.x(), ring.y(), size));
            }
        }
        if (!landings.isEmpty()) {
            crosses.add(new AimDraw.Circle(landings.getFirst().x(), landings.getFirst().y(), size));
        }
        for (AimDraw.Band lane : lanes) {
            crosses.add(new AimDraw.Circle((lane.fromX() + lane.toX()) / 2, (lane.fromY() + lane.toY()) / 2, size));
        }
        for (AimDraw.Trail trail : trails) {
            if (trail.role() == AimDraw.TrailRole.PREY) {
                Vec2 end = trail.points().getFirst();
                crosses.add(new AimDraw.Circle((float) end.x(), (float) end.y(), size));
            }
        }
        for (AimDraw.Square cell : cells) {
            crosses.add(new AimDraw.Circle(cell.x() + cell.side() / 2, cell.y() + cell.side() / 2, size));
        }
        return crosses;
    }

    /** The stretch of its path {@code stretch} names, if that path is still there. */
    private static Optional<AimDraw.Trail> trailOf(AimMark.Stretch stretch, List<Lane> paths, int scale) {
        if (stretch.pathIndex() >= paths.size()) {
            return Optional.empty();
        }
        Optional<ArcLengthPath> lane = paths.get(stretch.pathIndex()).course();
        if (lane.isEmpty()) {
            return Optional.empty();
        }
        ArcLengthPath path = lane.get();
        double length = path.totalLength();
        List<Vec2> points = new ArcLengthPath.Stretch(path, Math.min(stretch.from(), length),
                Math.min(stretch.to(), length)).points();
        if (points.size() < 2) {
            return Optional.empty();
        }
        return Optional.of(new AimDraw.Trail(points, TRAIL_SHARE * scale, trailRoleOf(stretch.role())));
    }

    private static AimDraw.TrailRole trailRoleOf(AimMark.StretchRole role) {
        return switch (role) {
            case CROWD -> AimDraw.TrailRole.CROWD;
            case PREY -> AimDraw.TrailRole.PREY;
        };
    }

    private static AimDraw.RingRole roleOf(AimMark.Role role) {
        return switch (role) {
            case REACH -> AimDraw.RingRole.REACH;
            case SNAP -> AimDraw.RingRole.SNAP;
            case LANDING -> AimDraw.RingRole.LANDING;
            case CALLED -> AimDraw.RingRole.CALLED;
            case NUKE -> AimDraw.RingRole.NUKE;
        };
    }

    private static AimDraw.Circle unitRing(EnemyMob enemy, double alpha) {
        DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
        float x = (float) (mob.appearance().prevX() + (enemy.getX() - mob.appearance().prevX()) * alpha);
        float y = (float) (mob.appearance().prevY() + (enemy.getY() - mob.appearance().prevY()) * alpha);
        return new AimDraw.Circle(x, y, Math.max(UNIT_RING_FACTOR * enemy.getBodyScale(), UNIT_RING_MIN));
    }

    /** Its noun alone: the affixes show as pips on its body, and their words would stretch the name over the lane. */
    private static String nameOf(EnemyMob enemy) {
        return enemy.accept(EnemyMobVisitor.AS_DEFINED).definition().displayName();
    }

    private static AimDraw.Circle casterRing(Tower tower, int scale) {
        return new AimDraw.Circle(tower.getX(), tower.getY(), CASTER_RING_SHARE * scale);
    }
}
