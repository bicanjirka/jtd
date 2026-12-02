package td.ui.tower;

import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.LoadedShell;
import td.ui.render.TowerLook;
import td.ui.render.TowerSpriteDraw;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Optional;

/**
 * Paints a tower in the raised view: every look is a work ({@link TowerWorks}), painted in its layers by
 * {@link WorkSprites}. Here are the ways in from the board and the panels, and the shells a Mortar's magazine shows.
 */
public final class TowerSprites {

    // A shell grows as it climbs; its kept pictures come in quarter-pixel sizes.
    private static final float SHELL_SIZE_STEPS = 4f;
    // How far a shell's drawing reaches from its centre, in shell radii: its fins and its lit side.
    private static final double SHELL_REACH = 2.5;

    /** Where a head points in a still picture, and the room a tower takes in one, in cells. */
    static final double STILL_HEADING = Math.toRadians(-35);
    private static final double STILL_ROOM_CELLS = 2.0;
    private static final double DRAINED_LIGHT = 0.62;
    private static final double DRAINED_ALPHA = 0.75;

    private TowerSprites() {
    }

    /** Opens a paint of the board; the board's one bracket calls it with the enemies' own. */
    public static void beginPaint() {
        WorkSprites.beginPaint();
    }

    /** Ends the paint {@link #beginPaint} opened: what time it left goes to pictures wanted soon. */
    public static void endPaint() {
        WorkSprites.endPaint();
    }

    /** The soft shadow a tower casts on the ground, down and to the right; it grows as a placed tower settles. */
    static void paintShadow(Graphics2D g2, TowerSpriteDraw tower, int scale, SceneLight light) {
        WorkSprites.paintShadow(g2, tower, scale, light);
    }

    /** A glow of colour {@code rgb} reaching {@code reachSteps} of a halo round the outline of {@code tower}'s work, at {@code alpha}. */
    static void paintGlow(Graphics2D g2, TowerSpriteDraw tower, int rgb, int reachSteps, float alpha, int scale) {
        WorkSprites.paintGlow(g2, tower, TowerWorks.designOf(tower.look()), rgb, reachSteps, alpha, scale);
    }

    /**
     * The tower's work in its layers; while a pick changes its look, the look it leaves sinks into the footing under
     * the one that rises.
     */
    public static void paint(Graphics2D g2, TowerSpriteDraw tower, int scale, SceneLight light) {
        float change = tower.life().change();
        if (change < 1f) {
            tower.life().changedFrom().ifPresent(left -> paintSinking(g2, left, tower.tier(), tower.centerX(),
                    tower.centerY(), tower.headingRadians(), change, scale, light));
        }
        WorkSprites.paint(g2, tower, TowerWorks.designOf(tower.look()), scale, light);
    }

    /**
     * {@code look} at {@code tier} sinking into its footing {@code gone} of the way (0 standing, 1 gone) at {@code x, y},
     * its head to {@code heading}: a tower sold, or the look a pick left.
     */
    static void paintSinking(Graphics2D g2, TowerLook look, int tier, float x, float y, double heading, float gone,
                             int scale, SceneLight light) {
        WorkSprites.paintSinking(g2, look, TowerWorks.designOf(look), tier, x, y, heading, gone, scale, light);
    }

    /** {@code look} at {@code tier} at rest at the pen's origin, a cell a unit, its head turned as a panel shows it. */
    private static void paintStill(Graphics2D g2, TowerLook look, int tier) {
        WorkSprites.paintStill(g2, look, TowerWorks.designOf(look), tier, STILL_HEADING, SceneLight.none());
    }


    /**
     * {@code look} at {@code tier} at rest, for a panel: centred on the pen, a cell {@code cell} wide. {@code drained}
     * takes its colour away, for a tier not reached yet.
     */
    static void paintStill(Graphics2D g2, TowerLook look, int tier, double cell, boolean drained) {
        AffineTransform pen = g2.getTransform();
        if (!drained) {
            g2.scale(cell, cell);
            paintStill(g2, look, tier);
            g2.setTransform(pen);
            return;
        }
        double device = cell * Math.max(1.0, pen.getScaleX());
        int side = (int) Math.ceil(device * STILL_ROOM_CELLS);
        BufferedImage picture = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = picture.createGraphics();
        g.translate(side / 2.0, side / 2.0);
        g.scale(device, device);
        paintStill(g, look, tier);
        g.dispose();
        drain(picture);
        g2.scale(cell / device, cell / device);
        g2.drawImage(picture, -side / 2, -side / 2, null);
        g2.setTransform(pen);
    }

    private static void drain(BufferedImage picture) {
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                int argb = picture.getRGB(x, y);
                int grey = (int) ((0.3 * ((argb >> 16) & 0xff) + 0.59 * ((argb >> 8) & 0xff) + 0.11 * (argb & 0xff))
                        * DRAINED_LIGHT);
                int alpha = (int) ((argb >>> 24) * DRAINED_ALPHA);
                picture.setRGB(x, y, alpha << 24 | grey << 16 | grey << 8 | grey);
            }
        }
    }

    /**
     * A shell of {@code kind} centred at {@code x, y}, a standard shell {@code radius} pixels round: the drawing its
     * look's bore holds, scaled up.
     */
    static void paintShell(Graphics2D g2, LoadedShell kind, float x, float y, float radius) {
        paintShell(g2, kind, Optional.empty(), x, y, radius);
    }

    /** A shell as {@link #paintShell(Graphics2D, LoadedShell, float, float, float)}, banded in a payload it carries. */
    public static void paintShell(Graphics2D g2, LoadedShell kind, Optional<LoadedShell> carried, float x, float y,
                           float radius) {
        float stepped = Math.max(1, Math.round(radius * SHELL_SIZE_STEPS)) / SHELL_SIZE_STEPS;
        double toPixels = stepped / ShellTops.BORE_SHELL;
        double pixels = toPixels * Math.max(1.0, g2.getTransform().getScaleX());
        Stamps.paint(g2, new ShellLook(kind, carried, stepped), x, y, stepped * SHELL_REACH, g -> {
            g.scale(toPixels, toPixels);
            ShellTops.paint(g, kind, ShellTops.BORE_SHELL, pixels);
            carried.ifPresent(payload -> ShellTops.paintBand(g, payload, ShellTops.BORE_SHELL));
        });
    }

    private record ShellLook(LoadedShell kind, Optional<LoadedShell> carried, float radius) {
    }
}
