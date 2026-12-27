package td.ui.tower;

import td.ui.being.Edged;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.LoadedShell;
import td.ui.render.TowerLook;
import td.ui.render.TowerSpriteDraw;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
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

    /** Where a head points in a still picture. */
    private static final double STILL_HEADING = Math.toRadians(-35);

    private TowerSprites() {
    }

    /** The soft shadow a tower casts on the ground, down and to the right; it grows as a placed tower settles. */
    static void paintShadow(Graphics2D g2, TowerSpriteDraw tower, int scale, SceneLight light) {
        WorkSprites.paintShadow(g2, tower, scale, light);
    }

    /** {@code band} round the outline of {@code tower}'s work. */
    static void paintBand(Graphics2D g2, TowerSpriteDraw tower, Edged band, int scale) {
        WorkSprites.paintBand(g2, tower, TowerWorks.designOf(tower.look()), band, scale);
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
     * its head to {@code heading}: the look a pick left.
     */
    private static void paintSinking(Graphics2D g2, TowerLook look, int tier, float x, float y, double heading, float gone,
                             int scale, SceneLight light) {
        WorkSprites.paintSinking(g2, look, TowerWorks.designOf(look), tier, x, y, heading, gone, scale, light);
    }

    /** {@code look} at {@code tier} at rest, centred on the pen, a cell {@code cell} wide, its head turned as a sheet shows it. */
    static void paintStill(Graphics2D g2, TowerLook look, int tier, double cell) {
        AffineTransform pen = g2.getTransform();
        g2.scale(cell, cell);
        WorkSprites.paintStill(g2, look, TowerWorks.designOf(look), tier, STILL_HEADING, SceneLight.none());
        g2.setTransform(pen);
    }

    /**
     * A shell of {@code kind} as the sheets show it, centred at {@code x, y}, a standard shell {@code radius} pixels
     * round, banded in a payload it carries.
     */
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
