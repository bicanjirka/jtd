package td.ui.hud;

import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.path.PathColor;
import td.stat.StatWording;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.enemy.EnemyPainter;
import td.ui.paint.Hud;
import td.ui.paint.KeptPictures;
import td.ui.paint.MarkerLooks;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.MarkerLook;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.ui.sheet.EnemyInfoText;
import td.ui.sheet.TooltipSpot;
import td.util.ThreadConfined;
import td.wave.Wave;
import td.world.LoadedLevel;
import td.world.PathRuntime;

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
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * What one round sends, each kind of enemy drawn large as a real mob: with a sentence about it in a row of few, with its
 * name and affixes under it in a fuller one, and with its count and signs alone in a round of too many kinds. As tall as
 * the level's fullest round needs, so it never moves the pane over it between rounds.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RoundGrid extends JComponent {
    @Serial
    private static final long serialVersionUID = 1L;

    private static final Ink STRONG = new Ink(Hud.font(Font.BOLD, Hud.BODY), Hud.FOREGROUND);
    private static final Ink NAME = new Ink(Hud.CAPTION_FONT, Hud.FOREGROUND);
    private static final Ink PROSE = new Ink(Hud.CAPTION_FONT, Hud.TEXT_PROSE);
    private static final Ink AFFIX = new Ink(Hud.CAPTION_FONT, MarkerLooks.color(MarkerLook.AFFIXED));
    private static final Ink SMALL_AFFIX = new Ink(Hud.font(Font.PLAIN, Hud.MICRO), MarkerLooks.color(MarkerLook.AFFIXED));
    private static final int LANE_WIDTH = 20;
    private static final int CHEVRON_SIZE = 11;

    private static final int CARD_HEIGHT = 78;
    private static final int CARD_ART = 58;
    private static final int CARD_GAP = 8;
    private static final int CARD_LINE = 13;

    /** A named row's height without its words: the badge, the body and the room under the row. */
    private static final int CELL_HEIGHT = 58;
    private static final int CELL_ART = 38;
    private static final int CELL_ART_WIDTH = 44;
    private static final int BADGE_ROOM = 13;
    private static final int NAME_LINE = 13;
    private static final int AFFIX_LINE = 10;
    /** A row of fewer still gives each no more than this share of it, so neighbours stay together. */
    private static final int LEAST_COLUMNS = 5;

    private static final int CROWDED_HEIGHT = 66;
    private static final int CROWDED_ART = 34;
    /** How much larger a body may be drawn where its row has height to spare. */
    private static final float MOST_GROWTH = 1.35f;

    private final transient EnemyPainter enemyPainter = new EnemyPainter();
    private final transient KeptPictures pictures = new KeptPictures();
    private final transient LaneChevron chevron = new LaneChevron();
    private final int width;
    private transient LoadedLevel level = LoadedLevel.none();
    /** Whether the level has lanes to tell apart, in whichever of its rounds. */
    private boolean laned;
    private int height = CARD_HEIGHT;
    /** Empty until the level's first round is laid out. */
    private transient Optional<List<Wave>> shown = Optional.empty();
    private transient List<Kind> kinds = List.of();
    private transient List<EnemyOverlayDraw> signs = List.of();
    private transient List<Line> lines = List.of();
    private transient List<LaneMark> lanes = List.of();
    private int gameTime = 0;

    /** One kind of enemy a wave sends. */
    private record Sent(EnemyDefinition definition, Rank rank, int count) {

        String times() {
            return this.count > 1 ? "×" + this.count : "";
        }

        List<String> affixes() {
            return this.definition.affixTitles();
        }
    }

    /** One kind as it stands in its slot. */
    private record Kind(Sent sent, StandingEnemy enemy, Rectangle slot) {
    }

    private record Ink(Font font, Color color) {
    }

    private record Line(String text, float x, float baseline, Ink ink) {
    }

    /** A lane's chevron beside its rows, and the rule over them, if another lane is above. */
    private record LaneMark(PathColor color, float middle, int top) {
    }

    /** {@code width} pixels wide. */
    RoundGrid(int width) {
        this.width = width;
    }

    /** Shows {@code waves} of {@code installed}, one for each of {@code lanes}, the lanes of their round. */
    void show(LoadedLevel installed, List<PathRuntime> lanes, List<Wave> waves) {
        if (installed != this.level) {
            this.level = installed;
            this.laned = installed.roads().size() > 1;
            this.shown = Optional.empty();
            this.height = IntStream.range(0, installed.waveCount()).map(round -> this.heightOf(installed.wavesAt(round)))
                    .max().orElse(CARD_HEIGHT);
            revalidate();
        }
        if (!this.shown.equals(Optional.of(waves))) {
            this.shown = Optional.of(List.copyOf(waves));
            // A body's outline is read off its kept picture.
            this.pictures.paint(() -> this.place(lanes, waves));
        }
        repaint();
    }

    void doTick(int time) {
        this.gameTime = time;
        repaint();
    }

    /** The tooltip of the enemy whose slot {@code point} is in. */
    Optional<TooltipSpot> spotAt(Point point) {
        return IntStream.range(0, this.kinds.size()).filter(at -> this.kinds.get(at).slot.contains(point)).mapToObj(at -> {
            Kind kind = this.kinds.get(at);
            TooltipKey key = TooltipKey.of("round-enemy", at + ":" + kind.sent.definition.id());
            // The previews' own boards are sized to their art, so speeds read in the game board's cells.
            StatWording wording = new StatWording(this.level.board().scale());
            return new TooltipSpot(new SheetTooltip(key, kind.enemy.mob().accept(new EnemyInfoText(wording))), kind.slot);
        }).findFirst();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(this.width, this.height);
    }

    @Override
    public Dimension getMinimumSize() {
        return this.getPreferredSize();
    }

    private static List<Sent> sentBy(Wave wave) {
        return wave.enemySet().stream().map(enemy -> new Sent(enemy, wave.rankFor(enemy), wave.enemyCount(enemy))).toList();
    }

    private static RoundRows rowsOf(List<List<Sent>> lanes) {
        return RoundRows.of(lanes.stream().map(List::size).toList());
    }

    private int left() {
        return this.laned ? LANE_WIDTH : 0;
    }

    private int heightOf(List<Wave> waves) {
        List<List<Sent>> lanes = waves.stream().map(RoundGrid::sentBy).toList();
        RoundRows rows = rowsOf(lanes);
        return rows.rows().stream().mapToInt(row -> this.heightOf(row, lanes)).sum();
    }

    private int heightOf(RoundRows.Row row, List<List<Sent>> lanes) {
        return switch (row.style()) {
            case CROWDED -> CROWDED_HEIGHT;
            case DESCRIBED -> CARD_HEIGHT;
            case NAMED -> CELL_HEIGHT + in(row, lanes).stream()
                    .mapToInt(sent -> this.nameLines(sent, this.columnOf(row)).size() * NAME_LINE + sent.affixes().size() * AFFIX_LINE)
                    .max().orElse(0);
        };
    }

    private static List<Sent> in(RoundRows.Row row, List<List<Sent>> lanes) {
        return lanes.get(row.lane()).subList(row.first(), row.first() + row.kinds());
    }

    private float columnOf(RoundRows.Row row) {
        return (this.width - this.left()) / (float) (row.style() == RoundRows.Style.NAMED ? Math.max(LEAST_COLUMNS, row.kinds()) : row.kinds());
    }

    private void place(List<PathRuntime> lanes, List<Wave> waves) {
        List<Kind> placed = new ArrayList<>();
        List<Line> written = new ArrayList<>();
        List<LaneMark> marks = new ArrayList<>();
        List<List<Sent>> sent = waves.stream().map(RoundGrid::sentBy).toList();
        RoundRows rows = rowsOf(sent);
        int spare = rows.rows().isEmpty() ? 0 : Math.max(0, this.height - this.heightOf(waves)) / rows.rows().size();
        int y = 0;
        for (RoundRows.Row row : rows.rows()) {
            int rowHeight = this.heightOf(row, sent) + spare;
            if (row.startsLane()) {
                int laneHeight = rows.rows().stream().filter(other -> other.lane() == row.lane())
                        .mapToInt(other -> this.heightOf(other, sent) + spare).sum();
                marks.add(new LaneMark(lanes.get(waves.get(row.lane()).getPathIndex()).color(), y + laneHeight / 2f, y));
            }
            List<Sent> held = in(row, sent);
            float across = this.columnOf(row);
            for (int i = 0; i < held.size(); i++) {
                Rectangle slot = new Rectangle(Math.round(this.left() + i * across), y, Math.round(across), rowHeight);
                StandingEnemy enemy = switch (row.style()) {
                    case CROWDED -> this.crowded(held.get(i), slot, spare, written);
                    case DESCRIBED -> this.described(held.get(i), slot, spare, written);
                    case NAMED -> this.named(held.get(i), slot, spare, written);
                };
                placed.add(new Kind(held.get(i), enemy, slot));
            }
            y += rowHeight;
        }
        this.kinds = List.copyOf(placed);
        this.signs = placed.stream().flatMap(kind -> kind.enemy.signs().stream()).toList();
        this.lines = List.copyOf(written);
        this.lanes = List.copyOf(marks);
    }

    /** How much larger than its least size a body of {@code art} pixels stands with {@code spare} more under the row's top. */
    private static float growth(int art, int spare) {
        return Math.min(MOST_GROWTH, (art + spare * 0.7f) / art);
    }

    private StandingEnemy crowded(Sent sent, Rectangle slot, int spare, List<Line> into) {
        float growth = growth(CROWDED_ART, spare);
        float feet = slot.y + spare / 2f + BADGE_ROOM + CROWDED_ART * (1 + growth) / 2;
        this.centred("×" + sent.count, slot, feet + NAME_LINE, NAME, into);
        return StandingEnemy.signed(sent.definition, sent.rank, new StandingEnemy.Place((float) slot.getCenterX(), feet,
                slot.width - 6, CROWDED_ART * growth));
    }

    private StandingEnemy named(Sent sent, Rectangle slot, int spare, List<Line> into) {
        float growth = growth(CELL_ART, spare);
        float feet = slot.y + spare / 2f + BADGE_ROOM + CELL_ART * (1 + growth) / 2;
        float count = sent.count > 1 ? getFontMetrics(STRONG.font).stringWidth(sent.times()) + 2 : 0;
        StandingEnemy enemy = StandingEnemy.ranked(sent.definition, sent.rank, new StandingEnemy.Place(
                (float) slot.getCenterX() - count / 2, feet, Math.min(CELL_ART_WIDTH * growth, slot.width - count - 6), CELL_ART * growth));
        into.add(new Line(sent.times(), enemy.right() + 2, feet - 2, STRONG));
        float baseline = feet;
        for (String name : this.nameLines(sent, slot.width)) {
            baseline += NAME_LINE;
            this.centred(name, slot, baseline, NAME, into);
        }
        for (String affix : sent.affixes()) {
            baseline += AFFIX_LINE;
            this.centred(affix, slot, baseline, SMALL_AFFIX, into);
        }
        return enemy;
    }

    private StandingEnemy described(Sent sent, Rectangle slot, int spare, List<Line> into) {
        float art = CARD_ART * growth(CARD_ART, spare);
        float x = slot.x + art + CARD_GAP;
        float room = slot.x + slot.width - x - CARD_GAP;
        List<Line> words = new ArrayList<>();
        this.wrapped((sent.definition.displayName() + " " + sent.times()).strip(), room, STRONG).forEach(line -> words.add(new Line(line, x, 0, STRONG)));
        this.wrapped(String.join(", ", sent.affixes()), room, AFFIX).forEach(line -> words.add(new Line(line, x, 0, AFFIX)));
        this.wrapped(sent.definition.description(), room, PROSE).forEach(line -> words.add(new Line(line, x, 0, PROSE)));
        int fitting = Math.min(words.size(), (slot.height - 4) / CARD_LINE);
        float top = slot.y + (slot.height - fitting * CARD_LINE) / 2f;
        for (int i = 0; i < fitting; i++) {
            Line line = words.get(i);
            String text = i == fitting - 1 && fitting < words.size() ? line.text + "…" : line.text;
            into.add(new Line(text, line.x, top + (i + 0.8f) * CARD_LINE, line.ink));
        }
        return StandingEnemy.ranked(sent.definition, sent.rank, new StandingEnemy.Place(slot.x + art / 2,
                slot.y + (slot.height + art + BADGE_ROOM) / 2 - 4, art, art - 4));
    }

    private void centred(String text, Rectangle slot, float baseline, Ink ink, List<Line> into) {
        FontMetrics metrics = getFontMetrics(ink.font);
        into.add(new Line(text, (float) slot.getCenterX() - metrics.stringWidth(text) / 2f, baseline, ink));
    }

    /** The name on one line, or broken at its spaces where it is too wide. */
    private List<String> nameLines(Sent sent, float room) {
        return this.wrapped(sent.definition.displayName(), room - 2, NAME);
    }

    private List<String> wrapped(String text, float room, Ink ink) {
        FontMetrics metrics = getFontMetrics(ink.font);
        List<String> wrapped = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && metrics.stringWidth(longer) > room) {
                wrapped.add(line);
                line = word;
            } else {
                line = longer;
            }
        }
        if (!line.isEmpty()) {
            wrapped.add(line);
        }
        return wrapped;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(getBackground());
        g2.fillRect(0, 0, getWidth(), getHeight());
        for (LaneMark lane : this.lanes) {
            if (lane.top > 0) {
                g2.setColor(Hud.FILL_HOVER);
                g2.fillRect(0, lane.top - 1, this.width, 1);
            }
            if (this.laned) {
                this.chevron.paint(g2, lane.color, CHEVRON_SIZE / 2f + 2, lane.middle, CHEVRON_SIZE);
            }
        }
        EnemyFrameBuilder bodies = new EnemyFrameBuilder(this.gameTime, 1.0);
        this.kinds.forEach(kind -> kind.enemy.mob().accept(bodies));
        this.pictures.paint(() -> this.enemyPainter.paintEnemies(g2, bodies.build(), this.signs));
        for (Line line : this.lines) {
            g2.setFont(line.ink.font);
            g2.setColor(line.ink.color);
            g2.drawString(line.text, line.x, line.baseline);
        }
        g2.dispose();
    }
}
