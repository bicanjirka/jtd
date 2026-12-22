package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.Stamps;
import td.ui.paint.StillPictures;
import td.ui.render.ColossusBossDraw;
import td.ui.render.ColossusDraw;
import td.ui.render.ColossusHeatDraw;
import td.ui.render.ColossusSlagDraw;
import td.ui.render.EnemyLook;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * Paints the Iron Colossus's fight: the light of its open furnace down the crossing lane, and the slag its core spills
 * behind it. Its iron is {@link ColossusIronArt}'s, the crack its heat tears {@link ColossusHeatArt}'s. All of it stands still for as long as the boss
 * does, so it is kept then.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ColossusArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.COLOSSUS);
    private static final BossLook CORE = BossLooks.of(EnemyLook.MOLTEN_CORE);
    /** What the heat glows as while it is faint. */
    private static final Color EMBER = new Color(0x7A2A10);
    /** How far each stretch of the furnace's light reaches, beside its length, and how much each adds. */
    private static final double[] STRETCHES = {1, 0.68, 0.4};
    private static final double WEDGE_LIGHT = 0.23;
    private static final int WELL_STEPS = 5;
    private static final int COOLING_TONES = 12;
    /** How much of a fresh puddle its crust leaves open. */
    private static final double OPEN_METAL = 0.72;
    /** How wide the furnace's light is at the door and how it spreads, to either side. */
    private static final double WEDGE_DOOR = 0.07;
    private static final double WEDGE_SPREAD = 0.17;

    private ColossusArt() {
    }

    static void paintOf(Graphics2D g2, ColossusBossDraw draw, int scale) {
        switch (draw) {
            case ColossusDraw colossus -> {
                switch (colossus.piece()) {
                    case RING -> StillPictures.paint(g2, colossus, () -> around(colossus, 1.7), g -> ColossusIronArt.paintCollar(g, colossus));
                    case WEDGE -> StillPictures.paint(g2, colossus, () -> around(colossus, 1.1), g -> paintWedge(g, colossus));
                    case SHELL -> ColossusIronArt.paintShell(g2, colossus);
                }
            }
            case ColossusHeatDraw heat -> ColossusHeatArt.paint(g2, heat, scale);
            case ColossusSlagDraw slag -> paintSlag(g2, slag);
        }
    }

    /** The box round {@code piece}, {@code sizes} of its size to each side. */
    private static Rectangle2D around(ColossusDraw piece, double sizes) {
        return grown(new Rectangle2D.Double(piece.x(), piece.y(), 0, 0), piece.size() * sizes);
    }

    private static Rectangle2D grown(Rectangle2D box, double by) {
        return new Rectangle2D.Double(box.getX() - by, box.getY() - by, box.getWidth() + 2 * by, box.getHeight() + 2 * by);
    }

    /** Slag on the ground: each puddle a kept picture, in a few steps of welling up and of cooling. */
    private static void paintSlag(Graphics2D g2, ColossusSlagDraw slag) {
        Composite before = g2.getComposite();
        for (ColossusSlagDraw.Puddle puddle : slag.puddles()) {
            int welled = (int) Math.ceil(puddle.welled() * WELL_STEPS);
            if (welled == 0) {
                continue;
            }
            int hot = Math.round(puddle.heat() * COOLING_TONES);
            g2.setComposite(AlphaComposite.SrcOver.derive(puddle.shows()));
            double size = slag.cell() * (double) welled / WELL_STEPS;
            Stamps.paint(g2, new PuddleLook(puddle.shape(), slag.cell(), welled, hot), puddle.x(), puddle.y(),
                    () -> puddle(puddle.shape(), size, 1).getBounds2D(), g -> paintPuddle(g, puddle.shape(), size, (double) hot / COOLING_TONES));
        }
        g2.setComposite(before);
    }

    /** A puddle's picture. */
    private record PuddleLook(int shape, int cell, int welled, int hot) {
    }

    /** A puddle's dark crust, the metal open in it closing as it cools, white-hot while it is fresh. */
    private static void paintPuddle(Graphics2D g2, int shape, double cell, double heat) {
        AuraShapes.fill(g2, CORE.material().dark(), 1, puddle(shape, cell, 1));
        double open = OPEN_METAL * Math.min(1, 1.5 * heat);
        if (open > 0) {
            AuraShapes.fill(g2, BeingPainter.mix(EMBER, LOOK.light(false), Math.min(1, 1.6 * heat)), 1, puddle(shape, cell, open));
        }
        double white = Math.max(0, 3 * heat - 2) * 0.45;
        if (white > 0) {
            Path2D.Double heart = AuraShapes.path();
            AuraShapes.addPool(heart, 0, 0, SlagPoses.pools(shape).getFirst().radius() * cell * white, shape * 3);
            AuraShapes.fill(g2, CORE.light(true), 1, heart);
        }
    }

    /** A puddle, each of its pools {@code open} of its whole size. */
    private static Path2D.Double puddle(int shape, double cell, double open) {
        Path2D.Double puddle = AuraShapes.path();
        List<SlagPoses.Pool> pools = SlagPoses.pools(shape);
        for (int i = 0; i < pools.size(); i++) {
            SlagPoses.Pool pool = pools.get(i);
            AuraShapes.addPool(puddle, pool.x() * cell, pool.y() * cell, pool.radius() * cell * open, shape * 3 + i);
        }
        return puddle;
    }

    /**
     * The light of its open furnace on the ground, down the lane its squad runs: one tone, brighter the nearer the door,
     * each stretch of it cut to a point the way they run.
     */
    private static void paintWedge(Graphics2D g2, ColossusDraw wedge) {
        AffineTransform board = g2.getTransform();
        g2.translate(wedge.x(), wedge.y());
        g2.rotate(wedge.facing());
        double length = wedge.size() * (0.55 + 0.45 * wedge.share());
        double door = length * WEDGE_DOOR;
        for (double stretch : STRETCHES) {
            double end = length * stretch;
            double wide = door + end * WEDGE_SPREAD;
            AuraShapes.fill(g2, LOOK.light(false), WEDGE_LIGHT * wedge.share(), FlatShapes.polygon(new double[] {0, -door}, new double[] {end * 0.86, -wide},
                    new double[] {end, 0}, new double[] {end * 0.86, wide}, new double[] {0, door}));
        }
        g2.setTransform(board);
    }
}
