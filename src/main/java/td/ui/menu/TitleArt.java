package td.ui.menu;

import td.ui.paint.FlatShapes;
import td.ui.paint.Tones;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The game's name, built as its towers are: letters cut from stone with straight edges, lit from the top left and standing
 * on their side faces, each T a tower with battlements and the O a loaded barrel.
 */
public final class TitleArt {

    /** A letter is this many units tall; the lengths below are in the same units. */
    private static final double TALL = 6;
    private static final double THICK = 1.35;
    private static final double SPACE = 1.05;
    private static final double WORD_SPACE = 2.6;
    private static final double DEEP = 0.95;
    private static final double BEVEL = 0.24;

    private static final Color STONE = new Color(0xB9AFA8);
    private static final Color STONE_LIT = new Color(0xEFE6DA);
    private static final Color STONE_TURNED = new Color(0x8C8488);
    private static final Color SIDE = new Color(0x4A4A5C);
    private static final Color SIDE_LOW = new Color(0x2B2C3A);
    private static final Color STEEL = new Color(0x7F8CA6);
    private static final Color BORE = new Color(0x14151B);
    private static final Color OUTLINE = new Color(0x0B0B0F);
    private static final Color GOLD = new Color(0xD8B04E);

    private final Area letters = new Area();
    private final Shape foot;
    private final Shape side;
    private final Shape upperSide;
    private final Shape litRim;
    private final Shape turnedRim;
    private final List<double[]> barrels = new ArrayList<>();
    private final double wide;

    public TitleArt(String name) {
        double x = 0;
        for (char letter : name.toCharArray()) {
            if (letter == ' ') {
                x += WORD_SPACE - SPACE;
                continue;
            }
            Shape cut = cut(letter);
            Rectangle2D box = cut.getBounds2D();
            this.letters.add(new Area(AffineTransform.getTranslateInstance(x - box.getX(), 0).createTransformedShape(cut)));
            if (letter == 'O') {
                this.barrels.add(new double[] {x + box.getWidth() / 2, TALL / 2});
            }
            x += box.getWidth() + SPACE;
        }
        this.wide = x - SPACE;
        // Plain paths: an area answers a fill far more slowly.
        this.foot = new Path2D.Double(this.sunk(DEEP + 0.42));
        this.side = new Path2D.Double(this.sunk(DEEP));
        this.upperSide = new Path2D.Double(this.sunk(DEEP * 0.55));
        this.litRim = new Path2D.Double(this.edge(BEVEL));
        this.turnedRim = new Path2D.Double(this.edge(-BEVEL));
    }

    /** Paints the name {@code tall} pixels high round {@code middle}, its letters' tops at {@code top}, its lowest step in {@code light}. */
    public void paint(Graphics2D g, double middle, double top, double tall, Color light, double lit) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        double unit = tall / TALL;
        g2.translate(middle - this.wide * unit / 2, top);
        g2.scale(unit, unit);

        Color step = Tones.toward(GOLD, light, (float) lit);
        g2.setColor(OUTLINE);
        g2.setStroke(new BasicStroke(0.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g2.draw(this.foot);
        g2.setColor(Tones.toward(step, Color.BLACK, 0.25f));
        g2.fill(this.foot);
        g2.setColor(SIDE_LOW);
        g2.fill(this.side);
        g2.setColor(SIDE);
        g2.fill(this.upperSide);

        g2.setColor(STONE);
        g2.fill(this.letters);
        g2.setColor(Tones.toward(STONE_LIT, light, (float) lit * 0.3f));
        g2.fill(this.litRim);
        g2.setColor(STONE_TURNED);
        g2.fill(this.turnedRim);
        for (double[] barrel : this.barrels) {
            paintBarrel(g2, barrel[0], barrel[1], step);
        }
        g2.dispose();
    }

    /** The letters run down by {@code depth}: their side faces, as a viewer from above sees them. */
    private Area sunk(double depth) {
        Area all = new Area(this.letters);
        int steps = 8;
        for (int i = 1; i <= steps; i++) {
            all.add(this.letters.createTransformedArea(AffineTransform.getTranslateInstance(0, depth * i / steps)));
        }
        return all;
    }

    /** The rim of the letters on the side {@code by} points away from. */
    private Area edge(double by) {
        Area rim = new Area(this.letters);
        rim.subtract(this.letters.createTransformedArea(AffineTransform.getTranslateInstance(by, by)));
        return rim;
    }

    private static void paintBarrel(Graphics2D g, double x, double y, Color core) {
        g.setColor(BORE);
        g.fill(octagon(x, y, 1.62));
        double r = 0.98;
        g.setColor(STEEL);
        g.fill(octagon(x, y, r));
        g.setColor(Tones.of(STEEL).highlight());
        g.fill(FlatShapes.polygon(new double[] {x, y}, new double[] {x - r * 0.92, y + r * 0.38}, new double[] {x - r * 0.92, y - r * 0.38},
                new double[] {x - r * 0.38, y - r * 0.92}, new double[] {x + r * 0.38, y - r * 0.92}));
        g.setColor(core);
        g.fill(octagon(x, y, r * 0.42));
    }

    private static Path2D octagon(double x, double y, double r) {
        double[][] corners = new double[8][];
        for (int i = 0; i < corners.length; i++) {
            double angle = Math.PI / 8 + Math.PI / 4 * i;
            corners[i] = new double[] {x + Math.cos(angle) * r, y + Math.sin(angle) * r};
        }
        return FlatShapes.polygon(corners);
    }

    /** One letter cut out; a letter the name does not need is not here. */
    private static Shape cut(char letter) {
        return switch (letter) {
            case 'T' -> tower();
            case 'O' -> ring();
            case 'W' -> strokes(new double[][] {{0, 0.1}, {1.15, 5.45}, {2.55, 1.9}, {3.95, 5.45}, {5.1, 0.1}});
            case 'E' -> strokes(new double[][] {{3.3, 0.68}, {0.68, 0.68}, {0.68, 5.32}, {3.3, 5.32}}, new double[][] {{0.68, 2.95}, {2.8, 2.95}});
            case 'F' -> strokes(new double[][] {{3.3, 0.68}, {0.68, 0.68}, {0.68, 6}}, new double[][] {{0.68, 3.1}, {2.8, 3.1}});
            case 'R' -> strokes(new double[][] {{0.68, 6}, {0.68, 0.68}, {2.4, 0.68}, {3.3, 1.5}, {3.3, 2.5}, {2.4, 3.35}, {0.68, 3.35}},
                    new double[][] {{1.7, 3.2}, {3.5, 6}});
            case 'D' -> strokes(new double[][] {{0.68, 3}, {0.68, 0.68}, {2.4, 0.68}, {3.7, 1.95}, {3.7, 4.05}, {2.4, 5.32}, {0.68, 5.32}, {0.68, 2.9}});
            case 'N' -> strokes(new double[][] {{0.68, 6}, {0.68, 0}}, new double[][] {{0.6, 0.5}, {3.6, 5.5}}, new double[][] {{3.52, 0}, {3.52, 6}});
            case 'S' -> strokes(new double[][] {{3.6, 0.68}, {1.5, 0.68}, {0.68, 1.45}, {0.68, 2.2}, {1.5, 2.98}, {2.75, 2.98}, {3.5, 3.75},
                    {3.5, 4.55}, {2.75, 5.32}, {0.5, 5.32}});
            default -> throw new IllegalArgumentException("No letter is cut for " + letter);
        };
    }

    /** A T as a tower: battlements over a jutting head, a shaft that widens to its foot. */
    private static Shape tower() {
        return FlatShapes.polygon(new double[] {0, -1}, new double[] {1.05, -1}, new double[] {1.05, -0.15}, new double[] {1.85, -0.15},
                new double[] {1.85, -1}, new double[] {2.95, -1}, new double[] {2.95, -0.15}, new double[] {3.75, -0.15},
                new double[] {3.75, -1}, new double[] {4.8, -1}, new double[] {4.8, 0.95}, new double[] {4.2, 1.55},
                new double[] {3.15, 1.55}, new double[] {3.15, 4.7}, new double[] {3.65, 5.3}, new double[] {3.65, 6},
                new double[] {1.15, 6}, new double[] {1.15, 5.3}, new double[] {1.65, 4.7}, new double[] {1.65, 1.55},
                new double[] {0.6, 1.55}, new double[] {0, 0.95});
    }

    private static Shape ring() {
        Area ring = new Area(octagon(3.1, 3, 3.25));
        ring.subtract(new Area(octagon(3.1, 3, 1.62)));
        return ring;
    }

    private static Shape strokes(double[][]... lines) {
        Area letter = new Area();
        BasicStroke stroke = new BasicStroke((float) THICK, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL);
        for (double[][] line : lines) {
            Path2D.Double path = new Path2D.Double();
            for (double[] joint : line) {
                FlatShapes.to(path, joint[0], joint[1]);
            }
            letter.add(new Area(stroke.createStrokedShape(path)));
        }
        return letter;
    }
}
