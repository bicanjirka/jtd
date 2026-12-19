package td.tower.scorcher;

import td.board.BoardGeometry;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Bearing;
import td.path.Vec2;
import td.tower.TowerSite;
import td.tower.TowerStats;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The captives Unchained broke loose. Each pours the tower's own fire, with what the nodes the tower owned as it broke
 * loose put on an enemy but none of its stream's bands, at no cost to the tank, and stops whom it reaches; one hovers
 * over the crowd it chose, one flies a line through the tower and that crowd across the board. They go on while the
 * tower is frozen, and what they pour charges no bar; one whose captive the tower no longer holds is back in its chains.
 * What it keeps is fight state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class LooseCaptives {

    /** How far round the spot it hovers over a hovering captive reaches, and how far round an enemy a crowd counts. */
    static final float RADIUS_CELLS = 1.5f;
    static final float HOVER_SECONDS = 3f;
    /** A hovering captive pours this many times the tower's Flame. */
    static final float HEAT = 2f;
    /** How long it stops whom it reaches. */
    static final float STOP_SECONDS = 2f;
    static final float FLIGHT_CELLS_PER_SECOND = 6f;
    /** How near its line a flight burns an enemy. */
    static final float FLIGHT_WIDTH_CELLS = 0.75f;
    /** A flight pours this many seconds of the tower's Flame into each enemy it passes, at once. */
    static final float FLIGHT_POUR_SECONDS = 5f;

    private static final int HOVER_TICKS = Math.round(HOVER_SECONDS * TickRate.TICKS_PER_SECOND);
    private static final int STOP_TICKS = Math.round(STOP_SECONDS * TickRate.TICKS_PER_SECOND);

    private final TowerSite site;
    private final FlameTouch touch;
    private final EnemyRegistry enemies;
    private final LaidGround ground;
    private final Supplier<BoardGeometry> board;
    private List<Loose> loose = new ArrayList<>();

    LooseCaptives(TowerSite site, FlameTouch touch, EnemyRegistry enemies, LaidGround ground,
                  Supplier<BoardGeometry> board) {
        this.site = site;
        this.touch = touch;
        this.enemies = enemies;
        this.ground = ground;
        this.board = board;
    }

    /**
     * The captive of {@code spec}'s fuel breaks loose over the biggest crowd on the board, pouring with {@code stats}:
     * whether there was a crowd, an enemy the tower may aim at.
     */
    boolean breakLoose(ScorcherSpec spec, TowerStats stats, int gameTime) {
        Optional<Breakout> breakout = spec.fuel().breakout();
        Optional<EnemyMob> crowd = this.biggestCrowd();
        if (breakout.isEmpty() || crowd.isEmpty()) {
            return false;
        }
        Vec2 over = crowd.get().position();
        Loose cast = breakout.get().hovers() ? this.hovering(breakout.get(), spec, stats, over, gameTime)
                : this.flying(breakout.get(), spec, stats, over, gameTime);
        this.loose.add(cast);
        return true;
    }

    private Loose hovering(Breakout breakout, ScorcherSpec spec, TowerStats stats, Vec2 over, int gameTime) {
        Loose cast = new Loose(breakout, spec, stats, over, 0d, gameTime);
        for (EnemyMob enemy : InRangeTargetQuery.everyone(over, this.radius()).matching(this.enemies)) {
            this.touch.stop(enemy, breakout.freezes(), STOP_TICKS, spec, stats);
        }
        return cast;
    }

    /** A flight from the board's edge behind the tower, through the tower and {@code over}, on to the far edge. */
    private Loose flying(Breakout breakout, ScorcherSpec spec, TowerStats stats, Vec2 over, int gameTime) {
        double x = this.site.centerX();
        double y = this.site.centerY();
        double heading = Bearing.between(x, y, over.x(), over.y());
        double cos = Math.cos(heading);
        double sin = Math.sin(heading);
        BoardGeometry on = this.board.get();
        double back = Math.min(backTo(x, cos, on.maxX()), backTo(y, sin, on.maxY()));
        return new Loose(breakout, spec, stats, new Vec2(x - cos * back, y - sin * back), heading, gameTime);
    }

    /** How far back along a heading whose part on this axis is {@code part} the edge lies from {@code at}. */
    private static double backTo(double at, double part, double most) {
        if (part > 0d) {
            return at / part;
        }
        return part < 0d ? (most - at) / -part : Double.MAX_VALUE;
    }

    /**
     * The enemy the tower may aim at with the most others it may aim at round it, anywhere on the board: a hidden crowd
     * is never given away.
     */
    private Optional<EnemyMob> biggestCrowd() {
        BoardGeometry on = this.board.get();
        float everywhere = on.pixelWidth() + on.pixelHeight();
        Optional<EnemyMob> biggest = Optional.empty();
        int most = -1;
        for (EnemyMob enemy : InRangeTargetQuery.visible(0, 0, everywhere).matching(this.enemies)) {
            // Each count holds the enemy it is taken round, which changes no comparison.
            int others = InRangeTargetQuery.visible(enemy.position(), this.radius()).matching(this.enemies).size();
            if (others > most) {
                most = others;
                biggest = Optional.of(enemy);
            }
        }
        return biggest;
    }

    /**
     * Each loose captive's turn, frozen or not: it pours, and goes once its time or the board is over, or at once when
     * the tank holds {@code serving} and so its captive is another.
     */
    void settle(ScorcherFuel serving) {
        if (this.loose.isEmpty()) {
            return;
        }
        this.loose.removeIf(cast -> cast.spec.fuel() != serving || (cast.breakout.hovers() ? this.hover(cast)
                : this.fly(cast)));
    }

    /** One tick over its spot: the tower's fire at its heat on everyone inside. Whether its time is over. */
    private boolean hover(Loose cast) {
        cast.ticks++;
        boolean last = cast.ticks >= HOVER_TICKS;
        float fuel = HEAT * cast.stats.damage() / TickRate.TICKS_PER_SECOND;
        List<EnemyMob> inside = InRangeTargetQuery.everyone(cast.at, this.radius()).matching(this.enemies);
        if (cast.spec.fuel().pulsesCold()) {
            cast.pulseFuel += fuel;
            boolean pulses = FlameTouch.pulsesOn(cast.ticks, last);
            for (EnemyMob enemy : inside) {
                this.touch.singe(enemy, cast.spec);
                if (pulses) {
                    this.touch.pulse(enemy, cast.pulseFuel, cast.spec, cast.stats);
                }
            }
            cast.pulseFuel = pulses ? 0f : cast.pulseFuel;
        } else {
            boolean checksHeat = FlameTouch.checksHeatOn(cast.ticks);
            for (EnemyMob enemy : inside) {
                this.touch.on(enemy, fuel, cast.spec, checksHeat);
            }
        }
        return last;
    }

    /**
     * One tick of a flight: on along its line, laying the tower's burning line, if it has one, a patch a step; each
     * enemy near its line for the first time takes its pour at once and is stopped. Whether it has left the board.
     */
    private boolean fly(Loose cast) {
        float step = this.site.pixelsPerTick(FLIGHT_CELLS_PER_SECOND);
        BoardGeometry on = this.board.get();
        cast.ticks++;
        cast.from = cast.at;
        cast.at = new Vec2(cast.at.x() + Math.cos(cast.heading) * step, cast.at.y() + Math.sin(cast.heading) * step);
        boolean inside = on.containsPoint(cast.at.x(), cast.at.y());
        cast.entered |= inside;
        BurningLine line = cast.spec.aftermath().line();
        cast.sincePatch += step;
        if (line.burns() && inside && cast.sincePatch >= line.stepCells() * this.site.cellPixels()) {
            cast.sincePatch = 0f;
            this.ground.lay(cast.at.x(), cast.at.y(), line);
        }
        float fuel = FLIGHT_POUR_SECONDS * cast.stats.damage();
        for (EnemyMob enemy : InRangeTargetQuery.everyone(cast.at, this.flightWidth()).matching(this.enemies)) {
            if (!cast.burned.contains(enemy)) {
                cast.burned.add(enemy);
                if (cast.spec.fuel().pulsesCold()) {
                    this.touch.pulse(enemy, fuel, cast.spec, cast.stats);
                } else {
                    this.touch.on(enemy, fuel, cast.spec, true);
                }
                this.touch.stop(enemy, cast.breakout.freezes(), STOP_TICKS, cast.spec, cast.stats);
            }
        }
        // A flight crosses the board once; the bound keeps one that never finds the board from flying for good.
        return cast.entered && !inside || cast.ticks * step > on.pixelWidth() + on.pixelHeight();
    }

    private float radius() {
        return RADIUS_CELLS * this.site.cellPixels();
    }

    private float flightWidth() {
        return FLIGHT_WIDTH_CELLS * this.site.cellPixels();
    }

    /** Every captive loose now, as the board draws it. */
    List<LooseMark> marks() {
        if (this.loose.isEmpty()) {
            return List.of();
        }
        List<LooseMark> marks = new ArrayList<>(this.loose.size());
        for (Loose cast : this.loose) {
            marks.add(cast.breakout.hovers()
                    ? LooseMark.hovering(cast.breakout, cast.at, this.radius(), cast.startedAt, HOVER_TICKS)
                    : LooseMark.flying(cast.breakout, cast.from, cast.at, cast.heading, this.flightWidth()));
        }
        return marks;
    }

    /** A wave's end: every captive is back in its chains. */
    void endFight() {
        this.loose = new ArrayList<>();
    }

    /** One captive loose: how it broke loose, the fire it pours, and where it is. */
    private static final class Loose {
        private final Breakout breakout;
        private final ScorcherSpec spec;
        private final TowerStats stats;
        private final double heading;
        private final int startedAt;
        /** Whom a flight has burned, so it burns each once. */
        private final List<EnemyMob> burned = new ArrayList<>();
        private Vec2 from;
        private Vec2 at;
        private int ticks;
        /** What a cold captive has poured since its last pulse, in damage units. */
        private float pulseFuel;
        /** How far a flight has come since it last laid a patch, in pixels. */
        private float sincePatch;
        /** Whether a flight has come onto the board. */
        private boolean entered;

        Loose(Breakout breakout, ScorcherSpec spec, TowerStats stats, Vec2 at, double heading, int startedAt) {
            this.breakout = breakout;
            this.spec = spec;
            this.stats = stats;
            this.heading = heading;
            this.startedAt = startedAt;
            this.from = at;
            this.at = at;
        }
    }
}
