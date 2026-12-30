package td.tower.scorcher;

import td.board.BoardGeometry;
import td.damage.DamageUnits;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Bearing;
import td.path.Vec2;
import td.tower.TowerSite;
import td.tower.TowerStats;
import td.tower.spell.AimMark;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.zone.HeatGrid;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The Dragon's flight: from the board's edge behind the tower, through the tower and the crowd, to the far edge. Each
 * enemy near its line takes its pour at once and is Dazed, the first time only; with scorched ground, the whole
 * width of its way burns on behind it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class DragonFlight implements LooseCaptive {

    static final float CELLS_PER_SECOND = 6f;
    /** How near its line it burns an enemy. */
    static final float WIDTH_CELLS = 1.25f;
    /** It pours this many seconds of the tower's Flame into each enemy it passes, at once. */
    static final float POUR_SECONDS = 5f;
    static final float DAZE_SECONDS = 2f;

    private static final int DAZE_TICKS = Math.round(DAZE_SECONDS * TickRate.TICKS_PER_SECOND);

    private final TowerSite site;
    private final FlameTouch touch;
    private final EnemyRegistry enemies;
    private final BoardGeometry board;
    private final ScorcherSpec spec;
    private final TowerStats stats;
    private final double heading;
    /** The plates its way burns in; empty without scorched ground. */
    private final Optional<HeatGrid> way;
    /** Whom it has poured into: each enemy once. Membership only. */
    private final Set<EnemyMob> met = Collections.newSetFromMap(new IdentityHashMap<>());
    /** The same in order, as the board is told it: replaced whole as it grows. */
    private List<LooseMark.Burned> burned = List.of();
    private Vec2 from;
    private Vec2 at;
    private int ticks;
    /** Whether it has come onto the board. */
    private boolean entered;

    /** A flight across {@code board} through the tower at {@code site} and {@code over}. */
    DragonFlight(TowerSite site, FlameTouch touch, EnemyRegistry enemies, LaidGround ground, BoardGeometry board,
                 ScorcherSpec spec, TowerStats stats, Vec2 over) {
        this.site = site;
        this.touch = touch;
        this.enemies = enemies;
        this.board = board;
        this.spec = spec;
        this.stats = stats;
        double x = site.centerX();
        double y = site.centerY();
        this.heading = Bearing.between(x, y, over.x(), over.y());
        double cos = Math.cos(this.heading);
        double sin = Math.sin(this.heading);
        double back = Math.min(backTo(x, cos, board.maxX()), backTo(y, sin, board.maxY()));
        this.at = new Vec2(x - cos * back, y - sin * back);
        this.from = this.at;
        ScorchedGround scorched = spec.aftermath().ground();
        AimMark.Lane lane = lane(site, board, over);
        this.way = scorched.burns() ? Optional.of(ground.along(lane.from(), lane.to(), this.width(), scorched)) : Optional.empty();
    }

    /**
     * The whole of a flight through the tower at {@code site} toward {@code over}, from where it comes onto
     * {@code board} to where it leaves, as wide as it burns.
     */
    static AimMark.Lane lane(TowerSite site, BoardGeometry board, Vec2 over) {
        double x = site.centerX();
        double y = site.centerY();
        double heading = Bearing.between(x, y, over.x(), over.y());
        double cos = Math.cos(heading);
        double sin = Math.sin(heading);
        double back = Math.min(backTo(x, cos, board.maxX()), backTo(y, sin, board.maxY()));
        double ahead = Math.min(backTo(x, -cos, board.maxX()), backTo(y, -sin, board.maxY()));
        return new AimMark.Lane(new Vec2(x - cos * back, y - sin * back), new Vec2(x + cos * ahead, y + sin * ahead),
                2f * WIDTH_CELLS * site.cellPixels());
    }

    /** The Dragon on its way in to where that flight comes onto {@code board}, as fast as it will fly. */
    static LooseMark.Leaving comingIn(TowerSite site, BoardGeometry board, Vec2 over) {
        return LooseMark.Leaving.along(Breakout.DRAGON, lane(site, board, over).from(), site.pixelsPerTick(CELLS_PER_SECOND),
                Bearing.between(site.centerX(), site.centerY(), over.x(), over.y()), WIDTH_CELLS * site.cellPixels());
    }

    /** How far back along a heading whose part on this axis is {@code part} the edge lies from {@code at}. */
    private static double backTo(double at, double part, double most) {
        if (part > 0d) {
            return at / part;
        }
        return part < 0d ? (most - at) / -part : Double.MAX_VALUE;
    }

    @Override
    public boolean act() {
        float step = this.site.pixelsPerTick(CELLS_PER_SECOND);
        this.ticks++;
        this.from = this.at;
        this.at = new Vec2(this.at.x() + Math.cos(this.heading) * step, this.at.y() + Math.sin(this.heading) * step);
        boolean inside = this.board.containsPoint(this.at.x(), this.at.y());
        this.entered |= inside;
        this.way.ifPresent(this::burn);
        float fuel = POUR_SECONDS * this.stats.damage();
        for (EnemyMob enemy : InRangeTargetQuery.everyone(this.at, this.width()).matching(this.enemies)) {
            if (this.met.add(enemy)) {
                float fed = this.touch.on(enemy, fuel, this.spec, true);
                this.tell(new LooseMark.Burned(enemy, DamageUnits.inPoints(fed) / POUR_SECONDS, this.ticks));
                this.touch.daze(enemy, DAZE_TICKS);
            }
        }
        // A flight crosses the board once; the bound keeps one that never finds the board from flying for good.
        return this.entered && !inside
                || this.ticks * step > this.board.pixelWidth() + this.board.pixelHeight();
    }

    private void tell(LooseMark.Burned one) {
        this.burned = Stream.concat(this.burned.stream(), Stream.of(one)).collect(Collectors.toUnmodifiableList());
    }

    /** Its fire on the plates it is over now. */
    private void burn(HeatGrid plates) {
        double cos = Math.cos(this.heading);
        double sin = Math.sin(this.heading);
        float half = plates.platePixels() / 2;
        plates.light((x, y) -> Math.abs((x - this.at.x()) * cos + (y - this.at.y()) * sin) <= half);
    }

    private float width() {
        return WIDTH_CELLS * this.site.cellPixels();
    }

    @Override
    public LooseMark mark() {
        return LooseMark.Flight.of(this.from, this.at, this.heading, this.width()).withBurned(this.burned).withTicks(this.ticks);
    }
}
