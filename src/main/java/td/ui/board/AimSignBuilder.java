package td.ui.board;

import td.board.BoardGeometry;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.path.Vec2;
import td.spell.AimSight;
import td.tower.Tower;
import td.tower.spell.AimMark;
import td.tower.spell.AimRefusal;
import td.ui.render.AimDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Collects the signs of the spell in the player's hand over everything: the tower that would cast it, the units it would
 * take or may not, the name of the one it is aimed at alone, and what it would send or set down.
 */
final class AimSignBuilder {

    /** How far out of an enemy's body its lock stands, and the least it stands out at all: round its health bar too. */
    private static final float UNIT_RING_FACTOR = 1.8f;
    private static final float UNIT_RING_MIN = 15f;
    /** Shares of a cell: how far out of a tower's middle the marks of the one that casts and of one taken stand. */
    private static final float CASTER_RING_SHARE = 0.62f;
    private static final float ALLY_RING_SHARE = 0.52f;
    /** A share of a cell: how far off the unit's lock its name stands, and how far below it, clear of its health bar. */
    private static final float LABEL_RISE_SHARE = 0.4f;
    private static final float LABEL_DROP_SHARE = 0.6f;
    /** Shares of a cell: the plane's size, how far in from the edge it stands, and the standing stone's. */
    private static final float PLANE_SHARE = 0.42f;
    private static final float PLANE_IN_SHARE = 0.4f;
    private static final float STONE_SHARE = 0.72f;
    /** How high over its ground the stone's middle stands, in its own size. */
    private static final float STONE_LIFT = 0.7f;
    /** How far from the pointer a line of dots starts, in cells, clear of the crosshair. */
    private static final double POINTER_CLEAR = 0.3;

    private final AimSight sight;
    private final BoardGeometry board;
    private final double interpolationAlpha;
    private final float lockOpen;
    private final boolean single;
    private final List<AimDraw.Sign> signs = new ArrayList<>();

    /** @param single whether {@code sight} aims at one unit alone, which is then named */
    AimSignBuilder(AimSight sight, BoardGeometry board, double interpolationAlpha, float lockOpen, boolean single) {
        this.sight = sight;
        this.board = board;
        this.interpolationAlpha = interpolationAlpha;
        this.lockOpen = lockOpen;
        this.single = single;
        Optional<Tower> caster = sight.caster();
        if (caster.isPresent()) {
            this.signs.add(new AimDraw.Caster(new AimDraw.Circle(caster.get().getX(), caster.get().getY(),
                    CASTER_RING_SHARE * board.scale())));
        }
    }

    List<AimDraw.Sign> signs() {
        return List.copyOf(this.signs);
    }

    /** The plane coming in. */
    void addStrike(AimMark.Strike strike) {
        AimDraw.Way way = AimGroundBuilder.way(strike.from(), strike.to());
        double in = PLANE_IN_SHARE * this.board.scale();
        this.signs.add(new AimDraw.Emblem((float) (way.fromX() + Math.cos(way.heading()) * in),
                (float) (way.fromY() + Math.sin(way.heading()) * in), PLANE_SHARE * this.board.scale(),
                (float) (way.heading() + Math.PI / 2)));
    }

    void addStone(AimMark.Stone stone) {
        AimDraw.Circle footing = AimGroundBuilder.circle(stone.at(), stone.radius());
        float size = STONE_SHARE * this.board.scale();
        this.addLeader(footing);
        this.signs.add(new AimDraw.Emblem(footing.x(), footing.y() - size * STONE_LIFT, size, 0f));
    }

    void addLit(AimMark.Lit lit) {
        this.signs.add(new AimDraw.Lock(AimGroundBuilder.circle(lit.at(), ALLY_RING_SHARE * this.board.scale()), 0f, false));
    }

    /** Marks an enemy, by its noun alone: its affixes show on its body, and their words would stretch the name over the lane. */
    AimDraw.Circle addEnemy(AimMark.Unit unit) {
        EnemyMob enemy = unit.enemy();
        return this.addUnit(AimGroundBuilder.circle(AimGroundBuilder.drawnAt(enemy, this.interpolationAlpha),
                Math.max(UNIT_RING_FACTOR * enemy.getBodyScale(), UNIT_RING_MIN)),
                enemy.accept(EnemyMobVisitor.AS_DEFINED).definition().displayName());
    }

    AimDraw.Circle addTower(AimMark.Ally ally) {
        return this.addUnit(AimGroundBuilder.circle(ally.at(), ALLY_RING_SHARE * this.board.scale()), ally.name());
    }

    private AimDraw.Circle addUnit(AimDraw.Circle unit, String name) {
        this.signs.add(this.sight.valid() ? new AimDraw.Lock(unit, this.single ? this.lockOpen : 0f, this.single)
                : new AimDraw.Cross(unit));
        if (this.single) {
            this.addLeader(unit);
            this.addLabel(unit, name);
        }
        return unit;
    }

    /** The name on the side of {@code unit} the player does not point from, and on the board. */
    private void addLabel(AimDraw.Circle unit, String name) {
        int scale = this.board.scale();
        float above = unit.y() - unit.radius() - LABEL_RISE_SHARE * scale;
        float below = unit.y() + unit.radius() + LABEL_DROP_SHARE * scale;
        Optional<Vec2> pointer = this.sight.pointer();
        boolean pointedFromAbove = pointer.isPresent() && pointer.get().y() < unit.y() - unit.radius() / 2;
        boolean fitsBelow = below < this.board.maxY() - LABEL_RISE_SHARE * scale;
        boolean goesBelow = above < LABEL_RISE_SHARE * scale || pointedFromAbove && fitsBelow;
        Optional<AimRefusal> refusal = this.sight.preview().refusal();
        this.signs.add(new AimDraw.Label(name, refusal.isPresent() ? Optional.of(refusal.get().words()) : Optional.empty(),
                unit.x(), goesBelow ? below : above, this.board.maxX()));
    }

    /** The dots from the pointer to {@code taken}, where it lies clear of it. */
    private void addLeader(AimDraw.Circle taken) {
        Optional<Vec2> pointer = this.sight.pointer();
        if (pointer.isEmpty()) {
            return;
        }
        AimDraw.Way way = AimGroundBuilder.way(pointer.get(), new Vec2(taken.x(), taken.y()));
        double clear = POINTER_CLEAR * this.board.scale();
        double to = way.length() - taken.radius();
        if (to <= clear) {
            return;
        }
        double ux = Math.cos(way.heading());
        double uy = Math.sin(way.heading());
        this.signs.add(new AimDraw.Leader(new AimDraw.Way((float) (way.fromX() + ux * clear), (float) (way.fromY() + uy * clear),
                (float) (way.fromX() + ux * to), (float) (way.fromY() + uy * to))));
    }
}
