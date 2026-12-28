package td.ui.hud;

import td.level.LevelDefinition;
import td.path.PathBuilder;
import td.path.Vec2;
import td.ui.control.ClickListener;
import td.ui.paint.Hud;
import td.ui.paint.TextTint;
import td.wave.PathDefinition;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;

/**
 * One level on the menu: its name, what is told of it, its figures and a sketch of its paths. It paints no ground of its
 * own, so what lies behind the menu shows through.
 */
final class LevelCard extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int INSET = 16;
    private static final int CHIP_INSET = 10;
    private static final int DESCRIPTION_ROWS = 3;
    private static final float HOVER_LIGHTEN = 0.35f;

    private final Color accent;
    private final String key;
    private final transient DoubleSupplier lit;

    /**
     * @param key     the key that starts the level, on a chip; none if empty
     * @param lit     how far the card is lit now, 0 to 1
     * @param pointed told whether the pointer is on the card, as it comes and goes
     * @param picked  a click on the card
     */
    LevelCard(LevelDefinition level, String key, DoubleSupplier lit, Consumer<Boolean> pointed, Runnable picked) {
        super(new BorderLayout());
        this.accent = Hud.colorOf(level.cardColor());
        this.key = key;
        this.lit = lit;
        Color textTint = TextTint.of(this.accent);
        this.setOpaque(false);
        this.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(INSET, 0, 0, INSET));
        top.add(new PathPreview(level), BorderLayout.EAST);
        this.add(top, BorderLayout.CENTER);

        JPanel words = new JPanel(new BorderLayout());
        words.setOpaque(false);
        words.setBorder(new EmptyBorder(0, INSET, INSET, INSET));
        words.add(wrappingText(level.name(), Hud.font(Font.BOLD, Hud.HEADING), textTint), BorderLayout.NORTH);
        JTextArea description = wrappingText(level.description(), Hud.BODY_FONT, Hud.TEXT_PROSE);
        description.setRows(DESCRIPTION_ROWS);
        description.setBorder(new EmptyBorder(4, 0, 10, 0));
        words.add(description, BorderLayout.CENTER);

        JPanel stats = new JPanel(new GridLayout(1, 3));
        stats.setOpaque(false);
        stats.add(buildStat("WAVES", String.valueOf(level.rounds().size()), textTint));
        stats.add(buildStat("CREDITS", "$" + level.startingCredits(), textTint));
        stats.add(buildStat("LIVES", String.valueOf(level.startingLives()), textTint));
        words.add(stats, BorderLayout.SOUTH);
        this.add(words, BorderLayout.SOUTH);

        attachToWholeCard(this, new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                pointed.accept(true);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                pointed.accept(false);
            }
        });
        attachToWholeCard(this, new ClickListener(_ -> picked.run()));
    }

    /** The border and the key chip, over everything in the card. */
    @Override
    protected void paintChildren(Graphics g) {
        super.paintChildren(g);
        paintFrame((Graphics2D) g, this.accent, this.lit.getAsDouble(), this.getWidth(), this.getHeight());
        if (!this.key.isEmpty()) {
            Hud.paintChip((Graphics2D) g, this.key, CHIP_INSET, CHIP_INSET, Hud.CHIP_BORDER, Hud.FOREGROUND);
        }
    }

    private static void paintFrame(Graphics2D g, Color accent, double lit, int width, int height) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double stroke = 1 + lit;
        g2.setColor(Hud.mix(accent, Color.WHITE, (float) (HOVER_LIGHTEN * lit)));
        g2.setStroke(new BasicStroke((float) stroke));
        g2.draw(new Rectangle2D.Double(stroke / 2, stroke / 2, width - stroke, height - stroke));
        g2.dispose();
    }

    /**
     * Attaches {@code listener} to every descendant, since AWT delivers mouse events to the
     * innermost component rather than to the card.
     */
    private static void attachToWholeCard(JComponent component, MouseListener listener) {
        component.addMouseListener(listener);
        for (int i = 0; i < component.getComponentCount(); i++) {
            attachToWholeCard((JComponent) component.getComponent(i), listener);
        }
    }

    /** A value and what it counts, on one line. */
    private static JPanel buildStat(String label, String value, Color valueColor) {
        JPanel stat = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        stat.setOpaque(false);
        JLabel valueText = new JLabel(value);
        valueText.setFont(Hud.font(Font.BOLD, Hud.TITLE));
        valueText.setForeground(valueColor);
        JLabel labelText = new JLabel(label);
        labelText.setFont(Hud.font(Font.BOLD, Hud.CAPTION));
        labelText.setForeground(Hud.TEXT_PROSE);
        labelText.setBorder(new EmptyBorder(3, 6, 0, 0));
        stat.add(valueText);
        stat.add(labelText);
        return stat;
    }

    /** Text that wraps to the width it is given and lets the pointer through to what it stands on. */
    static JTextArea wrappingText(String text, Font font, Color foreground) {
        JTextArea area = new JTextArea(text);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setForeground(foreground);
        area.setFont(font);
        area.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return area;
    }

    /**
     * A decorative sketch of a level's real paths. Where a level turns, its acts walk the first path both ways and the
     * others join it: the first lies over them, and an end that one act leaves from and another walks to bears an arrow
     * alone, which the same path walked the other way would hide if the ends did not lie over every line.
     */
    private static final class PathPreview extends JComponent {

        @Serial
        private static final long serialVersionUID = 1L;

        private final transient LevelDefinition level;
        private final transient List<List<Vec2>> everyPathsPoints;

        PathPreview(LevelDefinition level) {
            this.level = level;
            this.everyPathsPoints = level.roads().stream()
                    .map(path -> PathBuilder.build(path.corners(), path.smoothing(), 1).points()).toList();
            this.setOpaque(false);
            this.setPreferredSize(new Dimension(126, 96));
        }

        /** The bounds of all paths together, so every path is drawn at one scale. */
        private static double[] sharedBounds(List<List<Vec2>> everyPathsPoints) {
            double minX = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE;
            double minY = Double.MAX_VALUE;
            double maxY = -Double.MAX_VALUE;
            for (List<Vec2> points : everyPathsPoints) {
                for (Vec2 p : points) {
                    minX = Math.min(minX, p.x());
                    maxX = Math.max(maxX, p.x());
                    minY = Math.min(minY, p.y());
                    maxY = Math.max(maxY, p.y());
                }
            }
            return new double[] {minX, maxX, minY, maxY};
        }

        private static List<Point2D.Float> mapToBounds(List<Vec2> points, double[] bounds, int width, int height, int margin) {
            if (points.isEmpty()) {
                return List.of();
            }
            double minX = bounds[0];
            double spanX = Math.max(1, bounds[1] - bounds[0]);
            double minY = bounds[2];
            double spanY = Math.max(1, bounds[3] - bounds[2]);
            float innerWidth = width - margin * 2f;
            float innerHeight = height - margin * 2f;

            // One scale for both axes keeps the path's aspect ratio; the smaller one fits the box.
            double scale = Math.min(innerWidth / spanX, innerHeight / spanY);
            float offsetX = margin + (float) (innerWidth - spanX * scale) / 2f;
            float offsetY = margin + (float) (innerHeight - spanY * scale) / 2f;

            ArrayList<Point2D.Float> mapped = new ArrayList<>(points.size());
            for (Vec2 p : points) {
                float x = offsetX + (float) ((p.x() - minX) * scale);
                float y = offsetY + (float) ((p.y() - minY) * scale);
                mapped.add(new Point2D.Float(x, y));
            }
            return mapped;
        }

        private static Shape arrowShape(float tipX, float tipY, double angle) {
            AffineTransform transform = AffineTransform.getTranslateInstance(tipX, tipY);
            transform.rotate(angle);
            Path2D.Float arrow = new Path2D.Float();
            arrow.moveTo(6, 0);
            arrow.lineTo(-4, -5);
            arrow.lineTo(-4, 5);
            arrow.closePath();
            return transform.createTransformedShape(arrow);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = this.getWidth();
            int height = this.getHeight();

            List<PathDefinition> paths = this.level.roads();
            double[] bounds = sharedBounds(this.everyPathsPoints);

            boolean turns = this.level.acts().size() > 1;
            List<Sketched> sketched = new ArrayList<>();
            for (int at = 0; at < paths.size(); at++) {
                int i = turns ? paths.size() - 1 - at : at;
                List<Point2D.Float> mapped = mapToBounds(this.everyPathsPoints.get(i), bounds, width, height, 8);
                if (mapped.size() >= 2) {
                    Vec2 from = this.everyPathsPoints.get(i).getFirst();
                    boolean isStart = !turns || this.everyPathsPoints.stream().noneMatch(path -> path.getLast().equals(from));
                    sketched.add(new Sketched(mapped, Hud.colorOf(paths.get(i).color()), isStart));
                }
            }
            for (Sketched path : sketched) {
                paintLine(g2, path);
                if (!turns) {
                    paintEnds(g2, path);
                }
            }
            if (turns) {
                sketched.forEach(path -> paintEnds(g2, path));
            }

            g2.dispose();
        }

        /** A path as it lies in the sketch, and whether nothing but a start is where it begins. */
        private record Sketched(List<Point2D.Float> points, Color color, boolean isStart) {
        }

        private static void paintLine(Graphics2D g2, Sketched path) {
            GeneralPath outline = new GeneralPath();
            outline.moveTo(path.points().getFirst().x, path.points().getFirst().y);
            for (Point2D.Float point : path.points().subList(1, path.points().size())) {
                outline.lineTo(point.x, point.y);
            }
            g2.setColor(new Color(13, 14, 16, 150));
            g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(outline);
            g2.setColor(new Color(path.color().getRed(), path.color().getGreen(), path.color().getBlue(), 230));
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(outline);
        }

        private static void paintEnds(Graphics2D g2, Sketched path) {
            if (path.isStart()) {
                Point2D.Float start = path.points().getFirst();
                g2.setColor(Hud.FOREGROUND);
                g2.fillRect(Math.round(start.x - 4), Math.round(start.y - 4), 8, 8);
            }
            Point2D.Float end = path.points().getLast();
            Point2D.Float beforeEnd = path.points().get(path.points().size() - 2);
            g2.setColor(path.color());
            g2.fill(arrowShape(end.x, end.y, Math.atan2(end.y - beforeEnd.y, end.x - beforeEnd.x)));
        }
    }
}
