package td.ui.hud;

import td.level.LevelDefinition;
import td.path.PathBuilder;
import td.path.Vec2;
import td.ui.control.ClickListener;
import td.ui.control.HudToggleButton;
import td.ui.menu.MenuBackdrop;
import td.ui.menu.MenuScenes;
import td.ui.menu.TitleArt;
import td.ui.paint.Hud;
import td.ui.paint.TextTint;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.wave.PathDefinition;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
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
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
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
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * The level-select screen: one card per level with a path preview and its waves, credits and lives, the first nine
 * with a digit key on a chip, each a window on the level's place, which moves and spreads over the screen while the
 * pointer is on the card. Clicking a card or pressing its digit only calls the callback; loading the level is the
 * caller's job.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class PanelLevelSelect extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String NAME = "TOWER DEFENSE";
    private static final int MARGIN = 36;
    private static final int GAP = 28;
    private static final int HEADER_HEIGHT = 138;
    private static final int TITLE_TOP = 40;
    private static final int TITLE_TALL = 50;
    private static final int INSET = 16;
    private static final int CHIP_INSET = 10;
    private static final int KEYED_CARDS = 9;
    private static final int CARDS_PER_ROW = 3;
    private static final int DESCRIPTION_ROWS = 3;
    private static final float HOVER_LIGHTEN = 0.35f;
    private static final int FRAME_MILLIS = 16;
    /** A frame that comes later than this moves the scene no further, so a hitch never shows as a jump. */
    private static final double LONGEST_STEP = 0.15;

    private final List<LevelDefinition> levels;
    private final transient Consumer<LevelDefinition> onLevelSelected;
    private final transient MenuBackdrop backdrop;
    private final transient TitleArt title = new TitleArt(NAME);
    private final JPanel cards;
    private final HudToggleButton dev = DevParts.toggle("Dev");
    private final JTextArea problem = wrappingText("", Hud.BODY_FONT, Hud.SHORT);
    private final Timer frames = new Timer(FRAME_MILLIS, _ -> this.showNextFrame());
    private long frameAt;

    public PanelLevelSelect(List<LevelDefinition> levels, Consumer<LevelDefinition> onLevelSelected) {
        this.levels = List.copyOf(levels);
        this.onLevelSelected = onLevelSelected;
        this.backdrop = MenuScenes.backdropOf(levels.stream().map(level -> level.ground().motif()).toList());
        this.setLayout(new BorderLayout());
        this.setBackground(Hud.BACKGROUND);
        this.setBorder(new EmptyBorder(0, MARGIN, MARGIN, MARGIN));

        // The title is painted behind this strip.
        JPanel header = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, MARGIN));
        header.setOpaque(false);
        header.setPreferredSize(new Dimension(0, HEADER_HEIGHT));
        header.add(this.dev);
        this.add(header, BorderLayout.NORTH);

        this.cards = new JPanel(new GridLayout(0, Math.clamp(levels.size(), 1, CARDS_PER_ROW), GAP, GAP));
        this.cards.setOpaque(false);
        for (int i = 0; i < levels.size(); i++) {
            this.cards.add(this.buildCard(levels.get(i), i));
        }
        this.add(this.cards, BorderLayout.CENTER);

        this.problem.setBorder(new EmptyBorder(16, 0, 0, 0));
        this.problem.setCursor(Cursor.getDefaultCursor());
        this.problem.setVisible(false);
        this.add(this.problem, BorderLayout.SOUTH);

        this.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentHidden(ComponentEvent e) {
                PanelLevelSelect.this.frames.stop();
                PanelLevelSelect.this.backdrop.clear();
            }
        });
    }

    /** Called with whether the developer's panels are to be there in a game, as the player switches it. */
    public void onDev(Consumer<Boolean> listener) {
        this.dev.addActionListener(_ -> listener.accept(this.dev.isSelected()));
    }

    /** Has the switch say whether the developer's panels are there. */
    public void showDev(boolean on) {
        this.dev.setSelected(on);
    }

    void setTooltips(TooltipLayer tooltips) {
        tooltips.watchButton(this.dev, () -> Optional.of(NamedTooltip.of("Dev", List.of(
                "For making levels: the wave panel (Ctrl+Shift+W) and the dev panel (Ctrl+Shift+D) can be opened in a game.",
                "Towers sell for all they cost, and Z starts a round again without asking."))));
    }

    /** Shows {@code text}, why a level could not start or what of it was lost, below the cards; nothing if it is empty. */
    public void showProblem(String text) {
        this.problem.setText(text);
        this.problem.setVisible(!text.isEmpty());
        this.revalidate();
    }

    @Override
    protected void paintComponent(Graphics g) {
        List<Rectangle> places = Arrays.stream(this.cards.getComponents())
                .map(card -> SwingUtilities.convertRectangle(this.cards, card.getBounds(), this)).toList();
        this.backdrop.paint((Graphics2D) g, this.getWidth(), this.getHeight(), places);
        this.title.paint((Graphics2D) g, this.getWidth() / 2.0, TITLE_TOP, TITLE_TALL, this.light(), Math.min(1, this.litShares()));
    }

    /** The colour of the cards the pointer lights, each by how far it is lit, so one gives way to the next smoothly. */
    private Color light() {
        double all = Math.max(1e-6, this.litShares());
        double red = 0;
        double green = 0;
        double blue = 0;
        for (int i = 0; i < this.levels.size(); i++) {
            Color accent = Hud.colorOf(this.levels.get(i).cardColor());
            double share = this.backdrop.litShare(i) / all;
            red += accent.getRed() * share;
            green += accent.getGreen() * share;
            blue += accent.getBlue() * share;
        }
        return new Color(Math.min(255, (int) red), Math.min(255, (int) green), Math.min(255, (int) blue));
    }

    private double litShares() {
        return IntStream.range(0, this.levels.size()).mapToDouble(this.backdrop::litShare).sum();
    }

    /** The pointer is on card {@code card}, or on none: its scene spreads over the menu and moves. */
    void point(OptionalInt card) {
        this.backdrop.point(card);
        if (!this.frames.isRunning()) {
            this.frameAt = System.nanoTime();
            this.frames.start();
        }
    }

    private void showNextFrame() {
        long now = System.nanoTime();
        this.backdrop.advance(Math.min(LONGEST_STEP, (now - this.frameAt) / 1e9));
        this.frameAt = now;
        this.repaint();
        if (this.backdrop.isStill()) {
            this.frames.stop();
        }
    }

    /**
     * Starts the level whose card shows {@code key}, as a click on it would.
     *
     * @return whether a card has that key
     */
    public boolean startByKey(char key) {
        int index = key - '1';
        if (index < 0 || index >= Math.min(KEYED_CARDS, this.levels.size())) {
            return false;
        }
        this.onLevelSelected.accept(this.levels.get(index));
        return true;
    }

    private JPanel buildCard(LevelDefinition level, int index) {
        Color accent = Hud.colorOf(level.cardColor());
        Color textTint = TextTint.of(accent);

        JPanel card = new JPanel(new BorderLayout()) {
            @Serial
            private static final long serialVersionUID = 1L;

            /** The border and the key chip, over everything in the card. */
            @Override
            protected void paintChildren(Graphics g) {
                super.paintChildren(g);
                paintFrame((Graphics2D) g, accent, PanelLevelSelect.this.backdrop.litShare(index), this.getWidth(), this.getHeight());
                if (index < KEYED_CARDS) {
                    Hud.paintChip((Graphics2D) g, String.valueOf(index + 1), CHIP_INSET, CHIP_INSET,
                            Hud.CHIP_BORDER, Hud.FOREGROUND);
                }
            }
        };
        card.setOpaque(false);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(INSET, 0, 0, INSET));
        top.add(new PathPreview(level), BorderLayout.EAST);
        card.add(top, BorderLayout.CENTER);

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
        card.add(words, BorderLayout.SOUTH);

        attachToWholeCard(card, new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                PanelLevelSelect.this.point(OptionalInt.of(index));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                PanelLevelSelect.this.point(OptionalInt.empty());
            }
        });
        attachToWholeCard(card, new ClickListener(_ -> this.onLevelSelected.accept(level)));
        return card;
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

    private static JTextArea wrappingText(String text, Font font, Color foreground) {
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

    /** A decorative sketch of a level's real paths. */
    private static final class PathPreview extends JComponent {

        @Serial
        private static final long serialVersionUID = 1L;

        private final transient LevelDefinition level;
        private final transient List<List<Vec2>> everyPathsPoints;

        PathPreview(LevelDefinition level) {
            this.level = level;
            this.everyPathsPoints = level.paths().stream()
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

            List<PathDefinition> paths = this.level.paths();
            double[] bounds = sharedBounds(this.everyPathsPoints);

            for (int i = 0; i < paths.size(); i++) {
                List<Point2D.Float> mapped = mapToBounds(this.everyPathsPoints.get(i), bounds, width, height, 8);
                if (mapped.size() < 2) {
                    continue;
                }
                Color strokeColor = Hud.colorOf(paths.get(i).color());

                GeneralPath outline = new GeneralPath();
                outline.moveTo(mapped.getFirst().x, mapped.getFirst().y);
                for (int p = 1; p < mapped.size(); p++) {
                    outline.lineTo(mapped.get(p).x, mapped.get(p).y);
                }
                g2.setColor(new Color(13, 14, 16, 150));
                g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(outline);
                g2.setColor(new Color(strokeColor.getRed(), strokeColor.getGreen(), strokeColor.getBlue(), 230));
                g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(outline);

                Point2D.Float start = mapped.getFirst();
                g2.setColor(Hud.FOREGROUND);
                g2.fillRect(Math.round(start.x - 4), Math.round(start.y - 4), 8, 8);

                Point2D.Float end = mapped.getLast();
                Point2D.Float beforeEnd = mapped.get(Math.max(0, mapped.size() - 2));
                double angle = Math.atan2(end.y - beforeEnd.y, end.x - beforeEnd.x);
                g2.setColor(strokeColor);
                g2.fill(arrowShape(end.x, end.y, angle));
            }

            g2.dispose();
        }
    }
}
