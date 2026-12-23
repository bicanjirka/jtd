package td.tower.mortar;

import td.board.BoardGeometry;
import td.path.Bearing;
import td.path.Vec2;
import td.projectile.CannonballProjectile;
import td.projectile.ProjectileRoster;
import td.projectile.ProjectileStats;
import td.projectile.ShellLaunch;
import td.tower.CastMark;
import td.tower.TowerSite;
import td.tower.TurnClock;
import td.util.RandomSource;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * An Air Strike under way: a plane comes onto the board behind where the line starts, flies its heading and drops each
 * shell so that it lands on its point, then flies off. It runs from its Mortar's settle, so it goes on while the Mortar
 * is frozen; a wave's end calls it off.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class AirStrike {

    static final float CELLS_PER_SECOND = 8f;
    /** How long a shell falls from the plane. */
    static final int FALL_TICKS = Math.round(0.6f * TickRate.TICKS_PER_SECOND);

    /** A drawn line shorter than this share of a cell gives no heading of its own. */
    private static final float SHORTEST_LINE_CELLS = 0.5f;

    private final TowerSite site;
    private final TurnClock clock;
    private final Supplier<BoardGeometry> board;
    private final ProjectileRoster projectiles;
    private final MortarImpact impact;
    private final MortarShells shells;
    private Optional<Plane> plane = Optional.empty();
    /** The last strike called, where its plane came in; it outlasts a wave's end. */
    private Optional<CastMark> lastCalled = Optional.empty();

    AirStrike(TowerSite site, TurnClock clock, Supplier<BoardGeometry> board, ProjectileRoster projectiles,
              MortarImpact impact, MortarShells shells) {
        this.site = site;
        this.clock = clock;
        this.board = board;
        this.projectiles = projectiles;
        this.impact = impact;
        this.shells = shells;
    }

    /**
     * The shells a strike under {@code spec} drops, front first, drawn with {@code random} as the magazine draws, which
     * it leaves as it was: the plain number, in the order drawn, unless Fusion or Rich Mix fix them.
     */
    static List<HeldShell> load(MortarSpec spec, RandomSource random) {
        return fixedLoad(spec).orElseGet(() -> {
            List<HeldShell> load = new ArrayList<>();
            Optional<ShellKind> inFront = Optional.empty();
            for (int i = 0; i < AirStrikeMechanic.SHELLS; i++) {
                ShellKind drawn = spec.magazine().draw(inFront, random);
                load.add(MortarShells.asFired(HeldShell.behind(drawn, inFront), spec));
                inFront = Optional.of(drawn);
            }
            return load;
        });
    }

    /**
     * The shells a strike under {@code spec} drops when no draw decides them: with Fusion one Nuke; with Rich Mix one of
     * each kind owned, Flare, payload, Normal, Heavy. Empty for a plain strike, whose shells are drawn.
     */
    static Optional<List<HeldShell>> fixedLoad(MortarSpec spec) {
        MagazineSpec magazine = spec.magazine();
        if (magazine.fuses()) {
            return Optional.of(List.of(HeldShell.behind(ShellKind.NUKE, Optional.empty())));
        }
        if (!magazine.mixes()) {
            return Optional.empty();
        }
        List<ShellKind> kinds = new ArrayList<>();
        if (magazine.owns(ShellKind.FLARE)) {
            kinds.add(ShellKind.FLARE);
        }
        for (ShellKind kind : ShellKind.values()) {
            if (kind.isPayload() && magazine.owns(kind)) {
                kinds.add(kind);
            }
        }
        kinds.add(ShellKind.NORMAL);
        kinds.add(ShellKind.HEAVY);
        List<HeldShell> load = new ArrayList<>();
        for (ShellKind kind : kinds) {
            Optional<ShellKind> inFront = load.isEmpty() ? Optional.empty() : Optional.of(load.getLast().kind());
            load.add(MortarShells.asFired(HeldShell.behind(kind, inFront), spec));
        }
        return Optional.of(List.copyOf(load));
    }

    /** The heading of a line drawn from {@code from} to {@code to}: one too short takes the Mortar's toward {@code from}. */
    double headingOf(Vec2 from, Vec2 to) {
        double length = Math.hypot(to.x() - from.x(), to.y() - from.y());
        return length < SHORTEST_LINE_CELLS * this.site.cellPixels()
                ? Bearing.between(this.site.centerX(), this.site.centerY(), from.x(), from.y())
                : Bearing.between(from.x(), from.y(), to.x(), to.y());
    }

    /** Where {@code count} shells land along {@code heading} from {@code from}, the gap apart, the first on it. */
    List<Vec2> landings(Vec2 from, double heading, int count) {
        double gap = AirStrikeMechanic.GAP_CELLS * this.site.cellPixels();
        List<Vec2> landings = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            landings.add(new Vec2(from.x() + Math.cos(heading) * gap * i, from.y() + Math.sin(heading) * gap * i));
        }
        return landings;
    }

    /** Whether a plane is in the air. */
    boolean flying() {
        return this.plane.isPresent();
    }

    /** Sends a plane along {@code heading} to drop each of {@code shells} on its point of {@code landings}. */
    void fly(List<FiredShell> shells, List<Vec2> landings, double heading) {
        BoardGeometry on = this.board.get();
        Vec2 first = landings.getFirst();
        double cos = Math.cos(heading);
        double sin = Math.sin(heading);
        double back = Math.min(backTo(first.x(), cos, on.maxX()), backTo(first.y(), sin, on.maxY()));
        Vec2 entry = new Vec2(first.x() - cos * back, first.y() - sin * back);
        double fall = this.step() * FALL_TICKS;
        List<Drop> drops = new ArrayList<>();
        for (int i = 0; i < shells.size(); i++) {
            Vec2 lands = landings.get(i);
            double along = Math.hypot(lands.x() - entry.x(), lands.y() - entry.y());
            drops.add(new Drop(shells.get(i), lands, Math.max(0d, along - fall)));
        }
        this.plane = Optional.of(new Plane(entry, heading, drops));
        this.lastCalled = Optional.of(new CastMark(entry, this.clock.now()));
    }

    /** How far back along a heading whose part on this axis is {@code part} the edge lies from {@code at}. */
    private static double backTo(double at, double part, double most) {
        if (part > 0d) {
            return at / part;
        }
        return part < 0d ? (most - at) / -part : Double.MAX_VALUE;
    }

    /** The plane's turn: it flies on, drops each shell whose time has come, and is gone once it has left the board. */
    void settle() {
        this.plane.ifPresent(this::flyOn);
    }

    private void flyOn(Plane flying) {
        BoardGeometry on = this.board.get();
        float step = this.step();
        flying.flyOn(step);
        while (!flying.drops.isEmpty() && flying.drops.getFirst().releasedAt() <= flying.along) {
            this.drop(flying.drops.removeFirst(), flying.at);
        }
        boolean inside = on.containsPoint(flying.at.x(), flying.at.y());
        flying.entered |= inside;
        // A plane crosses the board once; the bound keeps one that never finds the board from flying for good.
        if (flying.drops.isEmpty() && (flying.entered && !inside || flying.along > on.pixelWidth() + on.pixelHeight())) {
            this.plane = Optional.empty();
        }
    }

    /** {@code drop}'s shell leaves the plane at {@code at} and falls onto its point, landing as a strike's shell. */
    private void drop(Drop drop, Vec2 at) {
        FiredShell shell = drop.shell();
        Vec2 lands = drop.lands();
        float speed = (float) Math.max(1d, Math.hypot(lands.x() - at.x(), lands.y() - at.y()) / FALL_TICKS);
        ProjectileStats flight = this.shells.flight(shell);
        this.projectiles.add(new CannonballProjectile(at.x(), at.y(), lands.x(), lands.y(),
                new ProjectileStats(speed, flight.size(), flight.look()), shell.kind().look(),
                shell.carried().map(ShellKind::look), ShellLaunch.fromAbove(),
                (x, y, gameTime) -> this.impact.land(x, y, shell, gameTime)));
    }

    private float step() {
        return this.site.pixelsPerTick(CELLS_PER_SECOND);
    }

    /** The plane as a frame draws it, while it flies. */
    Optional<PlaneMark> mark() {
        return this.plane.map(flying -> new PlaneMark(flying.from, flying.at, flying.heading));
    }

    /** The last strike called, while that is within {@code window} ticks of {@code gameTime}, its plane in the air or not. */
    Optional<CastMark> lastCalled(int gameTime, int window) {
        return this.lastCalled.filter(cast -> cast.isWithin(gameTime, window));
    }

    /** A wave's end: the plane is called off. */
    void endFight() {
        this.plane = Optional.empty();
    }

    /** A shell still aboard: it, where it lands, and how far along its way the plane lets it go. */
    private record Drop(FiredShell shell, Vec2 lands, double releasedAt) {
    }

    /** A plane in the air. */
    private static final class Plane {
        private final Vec2 entry;
        private final double heading;
        private final List<Drop> drops;
        private Vec2 from;
        private Vec2 at;
        private double along;
        private boolean entered;

        Plane(Vec2 entry, double heading, List<Drop> drops) {
            this.entry = entry;
            this.heading = heading;
            this.drops = drops;
            this.from = entry;
            this.at = entry;
        }

        void flyOn(float step) {
            this.from = this.at;
            this.along += step;
            this.at = new Vec2(this.entry.x() + Math.cos(this.heading) * this.along,
                    this.entry.y() + Math.sin(this.heading) * this.along);
        }
    }
}
