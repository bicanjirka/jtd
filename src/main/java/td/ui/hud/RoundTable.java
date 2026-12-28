package td.ui.hud;

import td.dev.WaveSheet;
import td.dev.WaveSheet.OpenRound;
import td.dev.WaveSheet.Row;
import td.ui.control.ClickListener;
import td.ui.hud.RoundTableText.Column;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipSpot;
import td.util.ThreadConfined;

import javax.swing.JComponent;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntConsumer;

/**
 * Every round of the level, a line each, the open one lit and the one the game is at marked. A click on a line tells which
 * round it was. A level of many rounds has lower lines, so all of them stay in view.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RoundTable extends JComponent {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int HEAD = 18;
    private static final int LINE = 18;
    private static final int LOW_LINE = 16;
    private static final int MANY_ROUNDS = 12;
    /** Where the round numbers begin, past the mark of the one the game is at. */
    private static final int NUMBERS = 14;
    private static final int DOT = 6;
    private static final int DOT_GAP = 5;
    /** Where each column's figures end, as a share of the width. */
    private static final double[] ENDS = {0.18, 0.33, 0.56, 0.77, 0.985};
    private static final Font BOLD = Hud.font(Font.BOLD, Hud.BODY);

    private transient List<Row> rows = List.of();
    /** The round opened, from 1; 0 for none. */
    private int open;
    /** The round the game is at. */
    private int reached;
    /** Whether a round is out: then every other round's figures stand back. */
    private boolean quiet;
    private int pointed;
    private Color voice = Hud.FOREGROUND;
    private transient RoundActs acts = RoundActs.one();
    private transient IntConsumer onOpen = _ -> {
    };

    RoundTable() {
        MouseAdapter pointer = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                RoundTable.this.point(RoundTable.this.roundAt(event.getPoint()).orElse(0));
            }

            @Override
            public void mouseExited(MouseEvent event) {
                RoundTable.this.point(0);
            }
        };
        addMouseListener(pointer);
        addMouseMotionListener(pointer);
        addMouseListener(new ClickListener(press -> this.roundAt(press.getPoint()).ifPresent(round -> this.onOpen.accept(round))));
    }

    void onOpen(IntConsumer listener) {
        this.onOpen = listener;
    }

    void setActs(RoundActs of) {
        this.acts = of;
        repaint();
    }

    void setVoice(Color voice) {
        this.voice = voice;
        repaint();
    }

    void show(WaveSheet sheet) {
        List<Row> now = sheet.table().rows();
        int openNow = sheet.table().open().map(OpenRound::round).orElse(0);
        int reachedNow = sheet.stage().round();
        boolean quietNow = sheet.live().isPresent();
        if (now.equals(this.rows) && openNow == this.open && reachedNow == this.reached && quietNow == this.quiet) {
            return;
        }
        boolean resized = now.size() != this.rows.size();
        this.rows = now;
        this.open = openNow;
        this.reached = reachedNow;
        this.quiet = quietNow;
        if (resized) {
            revalidate();
        }
        repaint();
    }

    /** The round opened, from 1; 0 for none. */
    int open() {
        return this.open;
    }

    /** The title of the panel {@code panel} whose open round this shows. */
    String titled(String panel) {
        return this.acts.titled(panel, this.open - 1);
    }

    private void point(int round) {
        if (round != this.pointed) {
            this.pointed = round;
            repaint();
        }
    }

    private int line() {
        return this.rows.size() > MANY_ROUNDS ? LOW_LINE : LINE;
    }

    private OptionalInt roundAt(Point point) {
        int row = Math.floorDiv(point.y - HEAD, this.line());
        return row >= 0 && row < this.rows.size() ? OptionalInt.of(row + 1) : OptionalInt.empty();
    }

    private Column columnAt(int x) {
        for (Column column : Column.values()) {
            if (x <= ENDS[column.ordinal()] * getWidth()) {
                return column;
            }
        }
        return Column.CLOSEST;
    }

    /** The column's meaning over its title and its figures, with what this round's figure adds to it. */
    Optional<TooltipSpot> spotAt(Point point) {
        Column column = this.columnAt(point.x);
        OptionalInt round = this.roundAt(point);
        if (round.isEmpty() && point.y >= HEAD) {
            return Optional.empty();
        }
        int left = column.ordinal() == 0 ? 0 : (int) (ENDS[column.ordinal() - 1] * getWidth());
        int right = (int) (ENDS[column.ordinal()] * getWidth());
        List<String> said = new ArrayList<>();
        String name = column.title();
        int top = 0;
        if (round.isPresent()) {
            Row row = this.rows.get(round.getAsInt() - 1);
            name = "Round " + row.round() + ": " + column.title();
            top = HEAD + (row.round() - 1) * this.line();
            this.acts.nameAt(row.round() - 1).ifPresent(said::add);
            if (column == Column.CLOSEST) {
                said.addAll(RoundTableText.laneByLane(row.kept()));
            }
        }
        said.add(column.meaning());
        return Optional.of(new TooltipSpot(NamedTooltip.of(name, said), new Rectangle(left, top, right - left, round.isPresent() ? this.line() : HEAD)));
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(0, HEAD + this.rows.size() * this.line());
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(Hud.CAPTION_FONT);
        g2.setColor(Hud.TEXT_DIM);
        int middle = this.baseline(g2.getFontMetrics(), HEAD);
        for (Column column : Column.values()) {
            this.paintCell(g2, column, column.title(), middle);
        }
        for (Row row : this.rows) {
            this.paintRow(g2, row, HEAD + (row.round() - 1) * this.line());
        }
        g2.dispose();
    }

    private void paintRow(Graphics2D g2, Row row, int top) {
        boolean opened = row.round() == this.open;
        if (opened || row.round() == this.pointed) {
            g2.setColor(opened ? Hud.mix(Hud.BACKGROUND, this.voice, Hud.SELECTED_TINT) : Hud.FILL_HOVER);
            g2.fillRect(0, top, getWidth(), this.line());
        }
        if (this.acts.turnsAt(row.round() - 1)) {
            g2.setColor(Hud.BORDER_IDLE);
            g2.fillRect(0, top, getWidth(), 1);
        }
        g2.setFont(opened ? BOLD : Hud.BODY_FONT);
        FontMetrics metrics = g2.getFontMetrics();
        int baseline = top + this.baseline(metrics, this.line());
        for (Column column : Column.values()) {
            g2.setColor(this.inkOf(column, row));
            this.paintCell(g2, column, RoundTableText.cell(column, row), baseline);
        }
        float middle = top + this.line() / 2f;
        g2.setColor(Hud.FOREGROUND);
        if (row.edited()) {
            int x = NUMBERS + metrics.stringWidth(Integer.toString(row.round())) + DOT_GAP;
            g2.fill(new Ellipse2D.Float(x, middle - DOT / 2f, DOT, DOT));
        }
        if (row.round() == this.reached) {
            Path2D arrow = new Path2D.Float();
            arrow.moveTo(4, middle - 4);
            arrow.lineTo(9, middle);
            arrow.lineTo(4, middle + 4);
            arrow.closePath();
            g2.setColor(this.voice);
            g2.fill(arrow);
        }
    }

    private Color inkOf(Column column, Row row) {
        boolean leaked = column == Column.CLOSEST && row.kept().result().filter(result -> result.leaks() > 0).isPresent();
        Color bright = leaked ? Hud.SHORT : Hud.FOREGROUND;
        boolean standsBack = this.quiet && row.round() != this.open && row.round() != this.reached;
        Color ink = standsBack ? Hud.mix(Hud.BACKGROUND, bright, 0.7f) : bright;
        return RoundTableText.isStale(column, row.kept()) ? Hud.mix(Hud.BACKGROUND, ink, 0.5f) : ink;
    }

    private int baseline(FontMetrics metrics, int height) {
        return (height - metrics.getAscent() - metrics.getDescent()) / 2 + metrics.getAscent();
    }

    private void paintCell(Graphics2D g2, Column column, String text, int baseline) {
        int x = column == Column.ROUND ? NUMBERS
                : (int) (ENDS[column.ordinal()] * getWidth()) - g2.getFontMetrics().stringWidth(text);
        g2.drawString(text, x, baseline);
    }
}
