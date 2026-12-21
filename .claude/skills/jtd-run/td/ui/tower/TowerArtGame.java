package td.ui.tower;

import td.projectile.CannonballProjectile;
import td.projectile.ProjectileStats;
import td.tower.mortar.ShellKind;
import td.ui.paint.EffectLooks;
import td.ui.paint.KeptPictures;
import td.ui.paint.SceneLight;
import td.ui.paint.Tones;
import td.ui.paint.TowerLooks;
import td.ui.paint.TowerMarks;

import td.ui.render.EffectLook;
import td.ui.render.FlightTrail;
import td.ui.render.MissileDraw;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * The art sheets' way into the game's own tower art (TowerWorks, TowerSprites, TowerLooks), which is
 * package-private: the sheets draw every tower through here, so a sheet shows what the game paints.
 * Everything is in cell units: the pen stands at the tower's cell centre, one unit to a cell.
 */
public final class TowerArtGame {

    /** What the sheets' paints keep, as a renderer keeps its own: the game's art is painted only inside one. */
    private static final KeptPictures PICTURES = new KeptPictures();

    /** Shots fly on a board of this many pixels to a cell, a Normal shell this many cells a tick. */
    private static final int CELL = 40;
    private static final float SHELL_STEP = 0.2f;

    private TowerArtGame() {
    }

    /**
     * The missile of {@code kind} ("frost", "ruby", "shade", "white") as large as the game draws it, at the head of
     * {@code way} and pointing along it: points in cells from the head back to its tail's end, evenly apart.
     */
    public static void paintMissile(Graphics2D g, String kind, List<double[]> way) {
        double[] head = way.getFirst();
        double heading = Math.atan2(head[1] - way.get(1)[1], head[0] - way.get(1)[0]);
        List<FlightTrail.Point> points = IntStream.range(0, way.size()).mapToObj(i -> new FlightTrail.Point(way.get(i)[0],
                way.get(i)[1], i / (way.size() - 1.0))).toList();
        PICTURES.paint(() -> MissileArt.paint(g, new MissileDraw(missile(kind), (float) head[0], (float) head[1], heading,
                ProjectileFrameBuilder.MISSILE_LENGTH_CELLS, new FlightTrail(points, 1, 1, 3)), 1));
    }

    /**
     * A Mortar's shell of {@code kind} as the game draws it, shadow and all, on its way from {@code x0, y0} to
     * {@code x1, y1}, once it has flown {@code share} of it.
     */
    public static void paintFlyingShell(Graphics2D g, ShellKind kind, double[] from, double[] to, double share) {
        CannonballProjectile shell = new CannonballProjectile(from[0] * CELL, from[1] * CELL, to[0] * CELL, to[1] * CELL,
                ProjectileStats.of(SHELL_STEP * CELL * kind.speedFactor()), kind.look(), (_, _, _) -> { });
        int tick = 0;
        while (shell.flownAt(shell.getX(), shell.getY()) < share * shell.distance()) {
            shell.doTick(++tick);
        }
        ProjectileFrameBuilder flying = new ProjectileFrameBuilder(tick, 1, CELL, Map.of(), Map.of());
        flying.add(shell);
        AffineTransform save = g.getTransform();
        g.scale(1.0 / CELL, 1.0 / CELL);
        PICTURES.paint(() -> flying.build().forEach(draw -> ProjectilePainter.paint(g, draw, CELL)));
        g.setTransform(save);
    }

    /** The nest at the foot of {@code look} at {@code tier} on the pen's origin, {@code count} places each holding one. */
    public static void paintNest(Graphics2D g, TowerLook look, int tier, int count, String kind, boolean bright) {
        PICTURES.paint(() -> NestArt.paint(g, new td.ui.render.NestDraw(look, tier, 0f, 0f,
                java.util.Collections.nCopies(count, new td.ui.render.NestEgg(missile(kind),
                        td.ui.render.NestEgg.State.HELD, 0f)), bright), 1, SceneLight.none()));
    }

    /**
     * The game's birds of {@code flock} ("terns", "embers", "crows", "eagles") circling ({@code x}, {@code y}) in pixels,
     * a cell {@code cellPixels} wide, settled in, at {@code seconds} on the wall clock.
     */
    public static void paintBirds(Graphics2D g, String flock, int count, double x, double y, double cellPixels,
                                  double seconds, int seed) {
        td.ui.render.FlockLook look = switch (flock) {
            case "embers" -> td.ui.render.FlockLook.EMBERS;
            case "crows" -> td.ui.render.FlockLook.CROWS;
            case "eagles" -> td.ui.render.FlockLook.EAGLES;
            default -> td.ui.render.FlockLook.TERNS;
        };
        PICTURES.paint(() -> FlockArt.birds(g, new td.ui.render.FlockDraw(look, count, (float) x, (float) y,
                (float) cellPixels, (float) seconds, seed, 1f, 0f)));
    }

    /** How many birds of {@code flock} the game sends to a tower of {@code tier}. */
    public static int birdCount(String flock, int tier) {
        return AerieEffectFrameBuilder.birdCount(switch (flock) {
            case "embers" -> td.ui.render.FlockLook.EMBERS;
            case "crows" -> td.ui.render.FlockLook.CROWS;
            case "eagles" -> td.ui.render.FlockLook.EAGLES;
            default -> td.ui.render.FlockLook.TERNS;
        }, tier);
    }

    /** The "an upgrade is ready" arrow round the pen's origin. */
    public static void paintUpgradeArrow(Graphics2D g) {
        PICTURES.paint(() -> TowerGroundPainter.paintUpgradeArrow(g, 1, EffectLooks.color(EffectLook.UPGRADE_READY)));
    }

    private static td.ui.render.LoadedMissile missile(String kind) {
        return switch (kind) {
            case "ruby" -> td.ui.render.LoadedMissile.RUBY;
            case "shade" -> td.ui.render.LoadedMissile.SHADE;
            case "white" -> td.ui.render.LoadedMissile.MOONSTONE;
            default -> td.ui.render.LoadedMissile.FROST;
        };
    }

    /** The tower with its shadow, its head turned to {@code aimDegrees} (0 east, -90 north). */
    public static void paint(Graphics2D g, TowerLook look, int tier, TowerPose pose, double aimDegrees) {
        TowerSpriteDraw draw = new TowerSpriteDraw(look, tier, pose, 0, 0, false, 0f, 0f, 0f, 0f,
                (float) Math.toRadians(aimDegrees), false, 1f, 1f, 0f, td.ui.render.TowerLife.awake());
        paintAtCell(g, draw);
    }

    /**
     * One frame of the game's own moving picture of a tower: {@code rise} of the way up to {@code tier}, {@code build} of the way through settling onto its cell (1 for neither), its lights at
     * {@code seconds} on the wall clock.
     */
    public static void paintLive(Graphics2D g, TowerLook look, int tier, TowerPose pose, double aimDegrees,
                                 double rise, double build, double seconds) {
        TowerSpriteDraw draw = new TowerSpriteDraw(look, tier, pose, 0, 0, false, 0f, 0f, 0f, 0f,
                (float) Math.toRadians(aimDegrees), false, (float) rise, (float) build, (float) seconds,
                td.ui.render.TowerLife.awake());
        paintAtCell(g, draw);
    }

    /** Paints in the game's pixels, not in cells: an outline has a least width in pixels, which a cell would blow up. */
    private static void paintAtCell(Graphics2D g, TowerSpriteDraw draw) {
        AffineTransform save = g.getTransform();
        g.scale(1.0 / CELL, 1.0 / CELL);
        PICTURES.paint(() -> {
            TowerSprites.paintShadow(g, draw, CELL, SceneLight.none());
            TowerSprites.paint(g, draw, CELL, SceneLight.none());
        });
        g.setTransform(save);
    }

    /** The tower's mark, a cell wide, at the pen's origin. */
    public static void paintIcon(Graphics2D g, TowerLook look) {
        PICTURES.paint(() -> TowerMarks.paint(g, look, 1));
    }

    /** The Upgrades panel's thumbnail of a tier: the tower at rest, {@code cell} pixels to a cell, grey when locked. */
    public static void paintThumbnail(Graphics2D g, TowerLook look, int tier, double cell, boolean locked) {
        PICTURES.paint(() -> TowerSprites.paintStill(g, look, tier, cell, locked));
    }

    /**
     * The game's flame from a nozzle at the pen's origin along +x, {@code range} cells long and {@code halfDegrees}
     * either side, its middle burning blue if {@code white}; {@code flicker} picks its moment.
     */
    public static void paintStream(Graphics2D g, double range, double halfDegrees, boolean soulfire, boolean white,
                                   float coreHalfWidth, int flicker) {
        float half = (float) Math.toRadians(halfDegrees);
        PICTURES.paint(() -> FlameArt.paint(g, td.ui.render.FlameDraw.of(List.of(new td.ui.render.FlameDraw.Stream(0f,
                0f, 0f, 0f, (float) range, half, white ? half * 0.6f : 0f, white ? 2 : 0, coreHalfWidth,
                soulfire ? td.ui.render.FlameDraw.Fire.SOUL : td.ui.render.FlameDraw.Fire.FLAME, 1f, 0f, 0f, 0f, 0f)), 1f,
                flicker * 0.15f)));
    }

    /** One lit part: {@code shape} standing {@code height} tall in the three tones of {@code body}. */
    public static void paintSolid(Graphics2D g, Shape shape, double height, Color body, double pixels) {
        Tones tones = Tones.of(body);
        double top = -TowerAnchors.LIFT * height;
        int steps = Math.max(1, (int) Math.ceil(Math.abs(top) * pixels / 0.5));
        g.setColor(tones.shade());
        for (int i = 0; i <= steps; i++) {
            g.fill(AffineTransform.getTranslateInstance(0, top * i / steps).createTransformedShape(shape));
        }
        Shape lid = AffineTransform.getTranslateInstance(0, top).createTransformedShape(shape);
        g.setColor(tones.highlight());
        g.fill(lid);
        Shape clip = g.getClip();
        g.clip(lid);
        g.setColor(tones.body());
        g.fill(AffineTransform.getTranslateInstance(0.024, 0.024).createTransformedShape(lid));
        g.setClip(clip);
    }

    /** How many masses the game's work of {@code look} at {@code tier} in {@code pose} is built from. */
    public static int partCount(TowerLook look, int tier, TowerPose pose) {
        Work work = TowerWorks.of(WorkPose.of(look, tier, pose, WorkPose.Stance.AWAKE, TowerWorks.designOf(look)));
        return work.body().parts().size() + work.head().map(head -> head.parts().size()).orElse(0)
                + work.front().map(front -> front.parts().size()).orElse(0);
    }

    public static double footprint(int tier) {
        return WorkFooting.footprint(tier);
    }

    /** How high the tower's top stands, in cells of height. */
    public static double top(TowerLook look, int tier) {
        return TowerAnchors.of(look, tier, TowerPose.idle()).top();
    }

    /** How high the ring round the tower circles, in cells of height. */
    public static double nest(TowerLook look, int tier) {
        return TowerAnchors.of(look, tier, TowerPose.idle()).nest();
    }

    /** How far out along its aim a shot leaves the head, in cells. */
    public static double muzzle(TowerLook look, int tier, TowerPose pose) {
        return TowerAnchors.of(look, tier, pose).muzzle();
    }

    public static Color color(TowerLook look) {
        return TowerLooks.color(look);
    }

    public static Color tierColor(TowerLook look, int tier) {
        return TowerLooks.tierColor(look, tier);
    }
}
