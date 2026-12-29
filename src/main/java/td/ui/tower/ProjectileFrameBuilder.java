package td.ui.tower;

import td.path.Vec2;
import td.projectile.ArrowProjectile;
import td.projectile.CannonballProjectile;
import td.projectile.MissileLook;
import td.projectile.MissileProjectile;
import td.projectile.Projectile;
import td.projectile.ShellLaunch;
import td.projectile.ShellLook;
import td.ui.being.BeingPoint;
import td.ui.enemy.EnemyExtents;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.Easing;
import td.ui.render.ArrowDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.FlightTrail;
import td.ui.render.LoadedMissile;
import td.ui.render.LoadedShell;
import td.ui.render.MissileDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.PlaneDraw;
import td.ui.render.PlaneShadowDraw;
import td.ui.render.ProjectileDraw;
import td.ui.render.ShellAim;
import td.ui.render.ShellDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Describes each projectile, interpolated between ticks. A lobbed shot's position is its point on the ground; how high
 * it is drawn comes from the one arc here, never from the shot or its tower. The arc starts at the shot's launch height
 * (a stone at the arm that threw it, a shell at the muzzle) and climbs by its length on the ground.
 */
public final class ProjectileFrameBuilder {

    /** How long a missile of the standard size is drawn, in cells. */
    static final float MISSILE_LENGTH_CELLS = 0.36f;
    /**
     * The one steep arc of every lobbed shot, in cells: it climbs this high over its launch, and this much more for
     * every cell it flies on the ground, so even a short lob goes up high and drops almost straight down.
     */
    private static final float LOB_RISE_CELLS = 1.1f;
    private static final float LOB_RISE_PER_CELL = 0.32f;
    /** No lob climbs higher than this, in cells, so a long one stays on the board. */
    private static final float LOB_TOP_CELLS = 2.6f;
    /**
     * A Mortar's shell starts its arc this high over the tower's centre on screen, in cells, whatever the tier; it is
     * drawn out of the muzzle as that tower has it.
     */
    static final float SHELL_LAUNCH_CELLS = 0.55f;
    /** At its peak the shadow is this much smaller than on the ground. */
    private static final float SHADOW_SHRINK = 0.45f;
    private static final int TRAIL_POINTS = 12;
    /**
     * A shell coming down burns this much of its tail off from this share of its way on, so little is left as it
     * lands.
     */
    private static final double AHEAD_CELLS = 0.45;
    private static final double TAIL_BURNS_OFF = 0.55;
    private static final double TAIL_BURNS_OFF_FROM = 0.7;
    /**
     * A shell whose length shows no less than the first of these at the narrowest keeps its tail as it turns over the
     * top of its arc; at the second and under, the tail draws in, from where the shell shows this much of its length.
     */
    private static final double OPEN_TURN = 0.75;
    private static final double TIGHT_TURN = 0.3;
    private static final double DRAWS_IN = 0.9;
    private static final int SEEDS = 1000;
    /**
     * A shell comes out of the bore at this share of its size, whole this far on, and is on its arc alone this far
     * on, in cells.
     */
    private static final double IN_BORE = 0.45;
    private static final double LEAVES_BORE_CELLS = 0.3;
    private static final double MUZZLE_CELLS = 1;
    /** A shell's shadow comes in once it is this far out, in cells: clear of its own tower. */
    private static final double SHADOW_LEAVES_CELLS = 0.5;

    /** A missile drops from its spire's tip to its flight, and back, over this many cells round its tower. */
    private static final float LAUNCH_DROP_CELLS = 1f;

    private final List<ProjectileDraw> draws = new ArrayList<>();
    private final double interpolationAlpha;
    private final int scale;
    private final int tick;
    private final Map<Vec2, Vec2> launches;
    private final Map<Vec2, List<BeingPoint>> mouths;

    /**
     * A builder for the frame at {@code tick}, which the tails of missiles move with. Both maps are by the centre of
     * the tower a shot left, in board pixels: {@code launches} says where an Aerie's missiles leave its spire,
     * {@code mouths} how far ahead of its centre, aside and up a Mortar's mouths lie, in the order they fire.
     */
    public ProjectileFrameBuilder(int tick, double interpolationAlpha, int scale, Map<Vec2, Vec2> launches,
                                  Map<Vec2, List<BeingPoint>> mouths) {
        this.tick = tick;
        this.interpolationAlpha = interpolationAlpha;
        this.scale = scale;
        this.launches = Map.copyOf(launches);
        this.mouths = Map.copyOf(mouths);
    }

    /** Describes {@code projectile} as it is drawn this frame. */
    public void add(Projectile projectile) {
        switch (projectile) {
            case CannonballProjectile shell -> this.addShell(shell);
            case MissileProjectile missile -> this.addMissile(missile);
            case ArrowProjectile arrow -> this.addArrow(arrow);
        }
    }

    private static float lerp(double from, double to, double alpha) {
        return (float) (from + (to - from) * alpha);
    }

    /** The drawing of a missile of {@code look}. */
    static LoadedMissile loadedMissileOf(MissileLook look) {
        return switch (look) {
            case STANDARD -> LoadedMissile.FROST;
            case RUBY -> LoadedMissile.RUBY;
            case SHADE -> LoadedMissile.SHADE;
            case MOONSTONE -> LoadedMissile.MOONSTONE;
        };
    }

    /** The drawing of a shell of {@code look}: the same in flight as in the bore and in the pane. */
    public static LoadedShell loadedShellOf(ShellLook look) {
        return switch (look) {
            case NORMAL -> LoadedShell.NORMAL;
            case HEAVY -> LoadedShell.HEAVY;
            case NUKE -> LoadedShell.NUKE;
            case NAPALM -> LoadedShell.NAPALM;
            case TAR -> LoadedShell.TAR;
            case CRYO -> LoadedShell.CRYO;
            case FLARE -> LoadedShell.FLARE;
        };
    }

    public List<ProjectileDraw> build() {
        return this.draws;
    }

    /** Each shot placed by the ground under it, which a lobbed one flies high above. */
    public List<PlacedDraw> placed() {
        List<PlacedDraw> placed = new ArrayList<>(this.draws.size());
        for (ProjectileDraw projectile : this.draws) {
            placed.add(PlacedDraw.of(projectile, footOf(projectile)));
        }
        return placed;
    }

    private static float footOf(ProjectileDraw projectile) {
        return switch (projectile) {
            case ShellDraw shell -> shell.y();
            case MissileDraw missile -> missile.y();
            case ArrowDraw arrow -> arrow.y();
            // A plane is placed by its shadow, which lies on the ground under it.
            case PlaneDraw plane -> plane.y();
            case PlaneShadowDraw shadow -> shadow.y();
        };
    }

    /** How high a lob that flies {@code groundCells} on the ground climbs over its launch at its peak, in pixels. */
    static float lobPeak(double groundCells, int scale) {
        return (float) Math.min(LOB_TOP_CELLS * scale, (LOB_RISE_CELLS + LOB_RISE_PER_CELL * groundCells) * scale);
    }

    /**
     * How high a lob is once it has flown {@code flown} of its way: from its {@code launch} height, which it leaves
     * behind as it goes, up its arc of this {@code peak} and down onto the ground.
     */
    static float lobLift(float launch, float peak, double flown) {
        double share = Math.clamp(flown, 0, 1);
        return (float) (launch * (1 - share) + peak * 4 * share * (1 - share));
    }

    /** How small a lob's shadow is once it has flown {@code flown} of its way: smallest at the arc's peak. */
    static float lobShadowScale(double flown) {
        double share = Math.clamp(flown, 0, 1);
        return (float) (1 - SHADOW_SHRINK * 4 * share * (1 - share));
    }

    /**
     * The way of one shell over the board, in pixels: from over its tower's centre along the unit step of its way, up
     * its lob, and drawn out of its barrel's mouth, as far ahead of the centre, aside and up as that lies.
     */
    private final class Arc {

        private final int scale = ProjectileFrameBuilder.this.scale;
        private final Vec2 start;
        private final double wayX;
        private final double wayY;
        private final double distance;
        private final double launch;
        private final double peak;
        private final BeingPoint mouth;
        private final boolean dropped;

        Arc(CannonballProjectile shell) {
            this.start = new Vec2(shell.startX(), shell.startY());
            this.distance = Math.max(1, shell.distance());
            this.wayX = (shell.destinationX() - shell.startX()) / this.distance;
            this.wayY = (shell.destinationY() - shell.startY()) / this.distance;
            switch (shell.launch()) {
                case ShellLaunch.Barrel barrel -> {
                    this.dropped = false;
                    this.launch = SHELL_LAUNCH_CELLS * this.scale;
                    this.peak = lobPeak(this.distance / this.scale, this.scale);
                    this.mouth = ProjectileFrameBuilder.this.mouthAt(this.start, barrel.n());
                }
                case ShellLaunch.FromAbove _ -> {
                    // A shell a plane lets go starts at the plane's belly and only falls, keeping on under the plane.
                    this.dropped = true;
                    this.launch = PlaneDraw.HIGH_CELLS * this.scale;
                    this.peak = 0;
                    this.mouth = new BeingPoint(0, 0, this.launch);
                }
            }
        }

        /** Where the shell is drawn once it has flown {@code flown}. */
        Vec2 at(double flown) {
            double leaving = Math.max(0, 1 - flown / (MUZZLE_CELLS * this.scale));
            double ahead = flown + this.mouth.x() * leaving;
            double aside = this.mouth.y() * Math.max(0, 1 - flown / this.distance);
            return new Vec2(this.start.x() + this.wayX * ahead - this.wayY * aside,
                    this.start.y() + this.wayY * ahead + this.wayX * aside - this.lift(flown)
                            - (this.mouth.z() - this.launch) * leaving);
        }

        double lift(double flown) {
            if (this.dropped) {
                double share = Math.clamp(flown / this.distance, 0, 1);
                return this.launch * (1 - share * share);
            }
            return lobLift((float) this.launch, (float) this.peak, flown / this.distance);
        }

        /** How small its shadow is once it has flown {@code share} of its way: smallest where it is highest. */
        float shadowScale(double share) {
            return this.dropped ? (float) (1 - SHADOW_SHRINK * (1 - share * share)) : lobShadowScale(share);
        }

        /** How the shell stands to the eye, which looks down the board from the south. */
        ShellAim aim(double flown) {
            double from = Math.clamp(flown, 1, Math.max(1, this.distance - 1));
            Vec2 before = this.at(from - 1);
            Vec2 after = this.at(from + 1);
            double x = (after.x() - before.x()) / 2;
            double y = (after.y() - before.y()) / 2;
            double rise = (this.lift(from + 1) - this.lift(from - 1)) / 2;
            double seen = Math.min(1, Math.hypot(x, y) / Math.hypot(1, rise));
            return new ShellAim(Math.atan2(y, x), seen, Math.copySign(Math.sqrt(1 - seen * seen), this.wayY + rise));
        }

        /**
         * How much of a tail of {@code tail} pixels that is {@code reach} long shows. A shell lobbed up or down the
         * screen comes to fly along the eye's line near the top of its arc and then turns back over its own way: its
         * tail draws in behind it as it does and is laid anew from there, so it never comes out of its nose. A dropped
         * shell keeps on under its plane, nearly level at first: its tail is no longer than the height it has lost, so
         * it streaks along the fall rather than back along the flight.
         */
        double shown(double reach, double flown, double tail, double seen) {
            if (this.dropped) {
                return Math.min(reach, (this.launch - this.lift(flown)) / tail);
            }
            double turnsAt = this.distance * (1 - (this.wayY * this.distance + this.launch) / (4 * this.peak)) / 2;
            double narrowest = Math.sqrt(2) * Math.abs(this.wayX) / Math.hypot(1, this.wayY);
            double tight = Easing.inOut(OPEN_TURN, TIGHT_TURN, narrowest);
            double drawnIn = flown < turnsAt ? reach * Easing.inOut(0, DRAWS_IN, seen) : Math.min(reach, (flown - turnsAt) / tail);
            return reach + (drawnIn - reach) * tight;
        }

        /** Tells this shell's tail from another's by where it flies from and to. */
        int seed() {
            double to = (this.start.x() + this.wayX * this.distance) * 13 + (this.start.y() + this.wayY * this.distance) * 17;
            return Math.floorMod((int) (this.start.x() * 31 + this.start.y() * 7 + to), SEEDS);
        }
    }

    /**
     * How far ahead of its centre, aside and up {@code barrel}'s mouth of the Mortar at {@code centre} lies. A shell
     * outlives a Mortar that is sold; it keeps to the arc every tier shares, which only its first cell can tell apart.
     */
    private BeingPoint mouthAt(Vec2 centre, int barrel) {
        List<BeingPoint> mouths = this.mouths.getOrDefault(centre, List.of());
        return barrel < mouths.size() ? mouths.get(barrel) : new BeingPoint(0, 0, SHELL_LAUNCH_CELLS * this.scale);
    }

    private void addShell(CannonballProjectile projectile) {
        float x = lerp(projectile.getPrevX(), projectile.getX(), this.interpolationAlpha);
        float y = lerp(projectile.getPrevY(), projectile.getY(), this.interpolationAlpha);
        double flown = projectile.flownAt(x, y);
        Arc arc = new Arc(projectile);
        LoadedShell kind = loadedShellOf(projectile.look());
        double tail = tailTicks(kind) * projectile.stats().speed();
        double share = Math.min(1, flown / arc.distance);
        ShellAim aim = arc.aim(flown);
        double burnt = Math.min(flown / tail, 1 - TAIL_BURNS_OFF * Easing.inOut(TAIL_BURNS_OFF_FROM, 1, share));
        double reach = arc.shown(burnt, flown, tail, aim.seen());
        List<FlightTrail.Point> points = new ArrayList<>(TRAIL_POINTS);
        for (int i = 0; i < TRAIL_POINTS; i++) {
            double back = reach * i / (TRAIL_POINTS - 1);
            Vec2 at = arc.at(flown - back * tail);
            points.add(new FlightTrail.Point(at.x(), at.y(), back));
        }
        float size = (float) (projectile.stats().size() * (IN_BORE + (1 - IN_BORE) * Easing.out(flown / (LEAVES_BORE_CELLS * this.scale))));
        Optional<LoadedShell> carried = projectile.carried().isPresent()
                ? Optional.of(loadedShellOf(projectile.carried().get())) : Optional.empty();
        this.draws.add(new ShellDraw(kind, carried, x, y,
                (float) arc.lift(flown), aim, arc.shadowScale(share),
                (float) Easing.inOut(SHADOW_LEAVES_CELLS, SHADOW_LEAVES_CELLS * 2, flown / this.scale), size,
                new FlightTrail(List.copyOf(points), flown / tail, reach, arc.seed())));
    }

    /** An arrow on its arc, or stuck where it came down: in the ground, or in whom it struck, who walks on with it. */
    private void addArrow(ArrowProjectile arrow) {
        ArrowArc arc = ArrowArc.of(arrow.from(), arrow.archer(), arrow.to(), this.scale);
        double flown = arrow.flown(this.interpolationAlpha);
        Vec2 at = arc.over(flown);
        double lift = arc.lift(flown);
        double stuck = arrow.stuckTicks() < 0 ? -1 : (arrow.stuckTicks() + this.interpolationAlpha) / ArrowProjectile.STICKS_TICKS;
        if (stuck >= 0 && arrow.struck().isPresent()) {
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(arrow.struck().get(), this.interpolationAlpha);
            at = new Vec2(body.x(), body.y());
            lift = EnemyExtents.of(body.look(), body.rank()).centre() * body.scale();
        }
        if (stuck < 0) {
            // Its tip is ahead of the bow that looses it by as much of it as was ahead of the string.
            double ahead = AHEAD_CELLS * this.scale * (1 - flown);
            at = new Vec2(at.x() + Math.cos(arc.heading(flown)) * ahead, at.y());
            lift -= Math.sin(arc.heading(flown)) * ahead;
        }
        this.draws.add(new ArrowDraw((float) at.x(), (float) at.y(), (float) lift, arc.heading(flown), (float) arc.seen(flown),
                (float) Easing.inOut(0, 0.2, flown), (float) stuck, this.scale));
    }

    /** How long a whole tail of {@code kind} is, in the ticks it flies it. */
    private static double tailTicks(LoadedShell kind) {
        return switch (kind) {
            case NORMAL -> 3;
            case HEAVY -> 8;
            case NUKE -> 13;
            case NAPALM, TAR, CRYO -> 7;
            case FLARE -> 4.5;
        };
    }

    /** How long a whole tail of {@code kind} is, in the ticks it flies it. */
    private static double tailTicks(LoadedMissile kind) {
        return switch (kind) {
            case FROST -> 4;
            case RUBY -> 3.7;
            case SHADE -> 5.5;
            case MOONSTONE -> 6;
        };
    }

    /** How far from its home a missile's tower sends it off, in board pixels: none for a missile no Aerie sent. */
    private Vec2 launchOffset(MissileProjectile projectile) {
        Vec2 home = new Vec2(projectile.homeX(), projectile.homeY());
        Vec2 launch = this.launches.get(home);
        return launch == null ? new Vec2(0, 0) : new Vec2(launch.x() - home.x(), launch.y() - home.y());
    }

    /** How much of its launch's offset a missile at ({@code x}, {@code y}) is drawn with: all of it at home, none a cell away. */
    private float launchShareAt(MissileProjectile projectile, double x, double y) {
        double away = Math.hypot(x - projectile.homeX(), y - projectile.homeY()) / (LAUNCH_DROP_CELLS * this.scale);
        return (float) Math.max(0.0, 1.0 - away);
    }

    private void addMissile(MissileProjectile projectile) {
        double x = lerp(projectile.getPrevX(), projectile.getX(), this.interpolationAlpha);
        double y = lerp(projectile.getPrevY(), projectile.getY(), this.interpolationAlpha);
        List<MissileProjectile.TrailPoint> passed = projectile.trail();
        LoadedMissile kind = loadedMissileOf(projectile.stats().look());
        double tail = tailTicks(kind);
        List<FlightTrail.Point> points = new ArrayList<>(passed.size() + 1);
        points.add(this.onScreen(projectile, x, y, 0));
        double age = 0;
        for (int i = passed.size() - 1; i >= 0 && age < tail; i--) {
            age = passed.size() - 1 - i + this.interpolationAlpha;
            if (age > 0) {
                points.add(this.onScreen(projectile, passed.get(i).x(), passed.get(i).y(), age / tail));
            }
        }
        FlightTrail.Point head = points.getFirst();
        int seed = Math.floorMod(Double.hashCode(projectile.launchHeadingRadians() + projectile.homeX() * 31 + projectile.homeY()), SEEDS);
        // Each of a volley moves in its own time, so their tails don't beat as one.
        double laid = (this.tick + this.interpolationAlpha) / tail + seed * 0.37;
        this.draws.add(new MissileDraw(kind, (float) head.x(), (float) head.y(), this.headingOf(projectile, passed),
                MISSILE_LENGTH_CELLS * this.scale * projectile.stats().size(),
                new FlightTrail(List.copyOf(points), laid, Math.min(1, age / tail), seed)));
    }

    /** A missile's heading between the last two ticks: from the way it flew the tick before to the way it flies now. */
    private double headingOf(MissileProjectile projectile, List<MissileProjectile.TrailPoint> passed) {
        double now = projectile.headingRadians();
        if (passed.size() < 2) {
            return now;
        }
        MissileProjectile.TrailPoint last = passed.getLast();
        MissileProjectile.TrailPoint before = passed.get(passed.size() - 2);
        double then = Math.atan2(last.y() - before.y(), last.x() - before.x());
        return then + Math.IEEEremainder(now - then, 2 * Math.PI) * this.interpolationAlpha;
    }

    /** A point a missile passed, drawn with as much of its launch's height as it has there. */
    private FlightTrail.Point onScreen(MissileProjectile projectile, double x, double y, double age) {
        Vec2 launch = this.launchOffset(projectile);
        float share = this.launchShareAt(projectile, x, y);
        return new FlightTrail.Point(x + launch.x() * share, y + launch.y() * share, age);
    }
}
