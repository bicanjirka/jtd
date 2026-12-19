package td.ui.hud;

import td.path.Vec2;
import td.ui.control.ControlFace;
import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.ui.control.HudControls;
import td.ui.paint.Hud;
import td.ui.paint.RoleColors;
import td.util.ThreadConfined;

import javax.swing.JPanel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.io.Serial;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The card the results of a level are read on: its figures across the top, the towers and the one that dealt the most on
 * the left, the Bosses, the damage and the records on the right, and the buttons along the bottom. It is one size at
 * every size of window, and keeps its clicks from the board beneath.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ResultsCard extends JPanel {

    static final int WIDTH = 660;
    static final int HEIGHT = 420;

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int INSET = 22;
    private static final int ROW = 19;
    private static final int SWATCH = 9;
    private static final int SWATCH_ROOM = 16;
    private static final int GAP = 8;

    private static final int TITLE_BASELINE = 35;
    private static final int LEVEL_BASELINE = 53;
    private static final int FIGURE_BASELINE = 86;
    private static final int FIGURE_LABEL_BASELINE = 102;
    private static final int HEAD_RULE = 114;
    private static final int CAPTION_BASELINE = 134;
    private static final int FIRST_ROW = 153;
    private static final int MOST_RULE = 288;
    /** The last section of each column stands on the same lines. */
    private static final int LAST_CAPTION = MOST_RULE + 18;
    private static final int LAST_FIRST_ROW = LAST_CAPTION + 20;
    private static final int DAMAGE_CAPTION = 226;
    private static final int FOOT_RULE = 358;

    private static final int LEFT_WIDTH = 332;
    private static final int RIGHT = INSET + LEFT_WIDTH + 32;
    private static final int RIGHT_WIDTH = WIDTH - INSET - RIGHT;
    /** Where the towers' columns stand, from the left edge of theirs; the figures end there, the rest begins there. */
    private static final int COUNT_FROM = 76;
    private static final int DAMAGE_TO = 204;
    private static final int KILLS_TO = 250;
    private static final int BAR_FROM = 260;
    private static final int BAR_WIDTH = 40;
    private static final int BAR_HEIGHT = 7;
    private static final int MIX_HEIGHT = 8;
    /** Where a killed Boss's time ends, from the right edge: the room its score takes. */
    private static final int SCORE_ROOM = 48;
    private static final int RECORD_VALUE_FROM = 80;
    private static final int BOSS_ROWS = 3;

    private static final int MAP_WIDTH = 78;
    private static final int MAP_HEIGHT = 48;
    private static final double MAP_DOT = 6;
    private static final int BUTTON_GAP = 10;
    private static final int BUTTON_HEIGHT = 28;
    /** What a button gets over its preferred width, so that its text stands clear of its key. */
    private static final int BUTTON_AIR = 12;

    private static final Font TITLE_FONT = Hud.font(Font.BOLD, Hud.HEADING);
    private static final Font FIGURE_FONT = Hud.font(Font.BOLD, Hud.TITLE);
    private static final Font STRONG_FONT = Hud.font(Font.BOLD, Hud.BODY);
    private static final Font SECTION_FONT = Hud.font(Font.BOLD, Hud.MICRO);
    private static final Color TRACK = Hud.FILL_HOVER;
    private static final String HINT = "see the board";

    private final HudButton playAgain = button(GameKey.RESTART, "");
    private final HudButton restartLevel = button(GameKey.RESTART_LEVEL, "Restart level");
    private final HudButton backToMenu = button(GameKey.MENU, "Back to menu");

    private transient Optional<ResultsSheetText> text = Optional.empty();

    ResultsCard() {
        super(null);
        this.setBackground(Hud.RAISED);
        this.add(this.playAgain);
        this.add(this.restartLevel);
        this.add(this.backToMenu);
        // With a listener of its own it is what the pointer is over, so the board behind it gets no click.
        this.addMouseListener(new MouseAdapter() {
        });
    }

    private static HudButton button(GameKey key, String text) {
        HudButton button = new HudButton(text);
        button.setFace(ControlFace.button().withChip(key.chip()));
        return button;
    }

    void onPlayAgain(Runnable run) {
        this.playAgain.addActionListener(_ -> run.run());
    }

    void onRestartLevel(Runnable run) {
        this.restartLevel.addActionListener(_ -> run.run());
    }

    void onBackToMenu(Runnable run) {
        this.backToMenu.addActionListener(_ -> run.run());
    }

    void show(ResultsSheetText next) {
        this.text = Optional.of(next);
        this.playAgain.setVisible(next.heading().playAgain().isPresent());
        next.heading().playAgain().ifPresent(this.playAgain::setText);
        this.revalidate();
        this.repaint();
    }

    /** The buttons there are, side by side in the middle of the foot. */
    @Override
    public void doLayout() {
        List<HudButton> shown = Stream.of(this.playAgain, this.restartLevel, this.backToMenu).filter(HudButton::isVisible)
                .toList();
        int width = shown.stream().mapToInt(button -> widthOf(button) + BUTTON_GAP).sum() - BUTTON_GAP;
        int x = (WIDTH - width) / 2;
        for (HudButton button : shown) {
            button.setBounds(x, FOOT_RULE + (HEIGHT - FOOT_RULE - BUTTON_HEIGHT) / 2, widthOf(button), BUTTON_HEIGHT);
            x += button.getWidth() + BUTTON_GAP;
        }
    }

    private static int widthOf(HudButton button) {
        return button.getPreferredSize().width + BUTTON_AIR;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(Hud.BORDER_IDLE);
        g2.fillRect(0, 0, WIDTH, 1);
        g2.fillRect(0, HEIGHT - 1, WIDTH, 1);
        g2.fillRect(0, 0, 1, HEIGHT);
        g2.fillRect(WIDTH - 1, 0, 1, HEIGHT);
        this.text.ifPresent(told -> this.paint(g2, told));
        g2.dispose();
    }

    private void paint(Graphics2D g, ResultsSheetText told) {
        paintHeading(g, told.heading());
        rule(g, INSET, HEAD_RULE, WIDTH - 2 * INSET);
        g.setColor(Hud.BORDER_DISABLED);
        g.fillRect(INSET + LEFT_WIDTH + 16, HEAD_RULE + 10, 1, FOOT_RULE - HEAD_RULE - 20);
        paintTowers(g, told.towers().lines());
        told.towers().most().ifPresent(most -> paintMost(g, most));
        paintBosses(g, told.bossesIn(BOSS_ROWS));
        paintDamage(g, told.damage());
        paintRecords(g, told.records());
        rule(g, INSET, FOOT_RULE, WIDTH - 2 * INSET);
        this.paintHint(g);
    }

    private static void paintHeading(Graphics2D g, ResultsSheetText.Heading heading) {
        centred(g, heading.title(), TITLE_FONT, Hud.FOREGROUND, WIDTH / 2, TITLE_BASELINE);
        centred(g, heading.level(), Hud.CAPTION_FONT, Hud.TEXT_GLOSS, WIDTH / 2, LEVEL_BASELINE);
        int cell = (WIDTH - 2 * INSET) / heading.figures().size();
        int middle = INSET + cell / 2;
        for (ResultsSheetText.Figure figure : heading.figures()) {
            centred(g, figure.value(), FIGURE_FONT, Hud.FOREGROUND, middle, FIGURE_BASELINE);
            centred(g, figure.label(), Hud.CAPTION_FONT, Hud.TEXT_DIM, middle, FIGURE_LABEL_BASELINE);
            middle += cell;
        }
    }

    private static void paintTowers(Graphics2D g, List<ResultsSheetText.TowerLine> towers) {
        section(g, "TOWERS", INSET, CAPTION_BASELINE);
        if (towers.isEmpty()) {
            left(g, "None built", Hud.BODY_FONT, Hud.TEXT_GLOSS, INSET, FIRST_ROW);
            return;
        }
        right(g, "damage", Hud.CAPTION_FONT, Hud.TEXT_GLOSS, INSET + DAMAGE_TO, CAPTION_BASELINE);
        right(g, "kills", Hud.CAPTION_FONT, Hud.TEXT_GLOSS, INSET + KILLS_TO, CAPTION_BASELINE);
        right(g, "share", Hud.CAPTION_FONT, Hud.TEXT_GLOSS, INSET + LEFT_WIDTH, CAPTION_BASELINE);
        double largest = towers.stream().mapToDouble(tower -> tower.dealt().share()).max().orElse(0);
        int y = FIRST_ROW;
        for (ResultsSheetText.TowerLine tower : towers) {
            Color tone = RoleColors.colorFor(tower.tone());
            ResultsSheetText.Dealt dealt = tower.dealt();
            swatch(g, tone, INSET, y);
            left(g, tower.name(), Hud.BODY_FONT, Hud.FOREGROUND, INSET + SWATCH_ROOM, y);
            left(g, tower.count(), Hud.BODY_FONT, Hud.TEXT_DIM, INSET + COUNT_FROM, y);
            right(g, dealt.damage(), Hud.BODY_FONT, Hud.FOREGROUND, INSET + DAMAGE_TO, y);
            right(g, dealt.kills(), Hud.BODY_FONT, Hud.FOREGROUND, INSET + KILLS_TO, y);
            g.setColor(TRACK);
            g.fillRect(INSET + BAR_FROM, y - BAR_HEIGHT - 1, BAR_WIDTH, BAR_HEIGHT);
            if (dealt.share() > 0) {
                g.setColor(tone);
                g.fillRect(INSET + BAR_FROM, y - BAR_HEIGHT - 1,
                        Math.max(1, (int) Math.round(BAR_WIDTH * dealt.share() / largest)), BAR_HEIGHT);
            }
            right(g, dealt.shareText(), Hud.CAPTION_FONT, Hud.TEXT_DIM, INSET + LEFT_WIDTH, y);
            y += ROW;
        }
    }

    private static void paintMost(Graphics2D g, ResultsSheetText.MostDamage most) {
        rule(g, INSET, MOST_RULE, LEFT_WIDTH);
        section(g, "MOST DAMAGE", INSET, LAST_CAPTION);
        int y = LAST_FIRST_ROW;
        Color tone = RoleColors.colorFor(most.tone());
        swatch(g, tone, INSET, y);
        left(g, most.name(), STRONG_FONT, Hud.FOREGROUND, INSET + SWATCH_ROOM, y);
        left(g, most.deeds(), Hud.BODY_FONT, Hud.TEXT_DIM,
                INSET + SWATCH_ROOM + g.getFontMetrics(STRONG_FONT).stringWidth(most.name()) + GAP, y);
        paintPlace(g, most.place(), tone);
    }

    /** The board's outline with its lanes in it, grey for the one coloured thing in it to be the tower. */
    private static void paintPlace(Graphics2D g, ResultsSheetText.Place place, Color tone) {
        double cell = Math.min((double) MAP_WIDTH / place.widthCells(), (double) MAP_HEIGHT / place.heightCells());
        int width = (int) Math.round(cell * place.widthCells());
        int height = (int) Math.round(cell * place.heightCells());
        Graphics2D map = (Graphics2D) g.create();
        map.translate(INSET + LEFT_WIDTH - width, MOST_RULE + (FOOT_RULE - MOST_RULE - height) / 2);
        map.setColor(Hud.BACKGROUND);
        map.fillRect(0, 0, width, height);
        map.clipRect(0, 0, width, height);
        map.setColor(Hud.TEXT_GLOSS);
        map.setStroke(new BasicStroke(Hud.STROKE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        place.lanes().stream().filter(lane -> !lane.isEmpty()).forEach(lane -> map.draw(course(lane, cell)));
        map.setColor(Hud.BORDER_DISABLED);
        map.draw(new Rectangle2D.Double(0.5, 0.5, width - 1, height - 1));
        dot(map, place.tower(), cell, MAP_DOT + 2, Hud.BACKGROUND);
        dot(map, place.tower(), cell, MAP_DOT, tone);
        map.dispose();
    }

    private static Shape course(List<Vec2> lane, double cell) {
        Path2D.Double course = new Path2D.Double();
        course.moveTo(lane.getFirst().x() * cell, lane.getFirst().y() * cell);
        lane.forEach(at -> course.lineTo(at.x() * cell, at.y() * cell));
        return course;
    }

    private static void dot(Graphics2D map, Vec2 at, double cell, double size, Color color) {
        map.setColor(color);
        map.fill(new Ellipse2D.Double(at.x() * cell - size / 2, at.y() * cell - size / 2, size, size));
    }

    private static void paintBosses(Graphics2D g, ResultsSheetText.FoldedBosses bosses) {
        section(g, "BOSSES", RIGHT, CAPTION_BASELINE);
        int end = RIGHT + RIGHT_WIDTH;
        if (bosses.shown().isEmpty()) {
            left(g, "None met", Hud.BODY_FONT, Hud.TEXT_GLOSS, RIGHT, FIRST_ROW);
            return;
        }
        if (bosses.shown().stream().anyMatch(boss -> boss.score().isPresent())) {
            right(g, "killed in", Hud.CAPTION_FONT, Hud.TEXT_GLOSS, end - SCORE_ROOM, CAPTION_BASELINE);
            right(g, "score", Hud.CAPTION_FONT, Hud.TEXT_GLOSS, end, CAPTION_BASELINE);
        }
        int y = FIRST_ROW;
        for (ResultsSheetText.BossLine boss : bosses.shown()) {
            int outcomeEnd = boss.score().isPresent() ? end - SCORE_ROOM : end;
            Color ink = boss.gotThrough() ? Hud.SHORT : Hud.TEXT_DIM;
            int outcomeFrom = right(g, boss.outcome(), Hud.BODY_FONT, ink, outcomeEnd, y);
            right(g, boss.score().orElse(""), Hud.BODY_FONT, Hud.FOREGROUND, end, y);
            left(g, HudControls.fitted(boss.name(), outcomeFrom - GAP - RIGHT, g.getFontMetrics(Hud.BODY_FONT)), Hud.BODY_FONT,
                    Hud.FOREGROUND, RIGHT, y);
            y += ROW;
        }
        if (bosses.more() > 0) {
            left(g, "+" + bosses.more() + " more", Hud.BODY_FONT, Hud.TEXT_GLOSS, RIGHT, y);
        }
    }

    private static void paintDamage(Graphics2D g, List<ResultsSheetText.DamageLine> damage) {
        section(g, "DAMAGE", RIGHT, DAMAGE_CAPTION);
        g.setColor(TRACK);
        g.fillRect(RIGHT, DAMAGE_CAPTION + 9, RIGHT_WIDTH, MIX_HEIGHT);
        int legend = DAMAGE_CAPTION + 33;
        if (damage.isEmpty()) {
            left(g, "None dealt", Hud.CAPTION_FONT, Hud.TEXT_GLOSS, RIGHT, legend);
            return;
        }
        int x = RIGHT;
        double told = 0;
        int from = RIGHT;
        for (ResultsSheetText.DamageLine kind : damage) {
            Color tone = kind.tone().map(RoleColors::colorFor).orElse(Hud.FOREGROUND);
            told += kind.share();
            int to = RIGHT + (int) Math.round(RIGHT_WIDTH * told);
            g.setColor(tone);
            g.fillRect(from, DAMAGE_CAPTION + 9, to - from, MIX_HEIGHT);
            from = to;
            swatch(g, tone, x, legend);
            x = left(g, kind.text(), Hud.CAPTION_FONT, Hud.TEXT_DIM, x + SWATCH + 4, legend) + GAP;
        }
    }

    private static void paintRecords(Graphics2D g, List<ResultsSheetText.RecordLine> records) {
        section(g, "RECORDS", RIGHT, LAST_CAPTION);
        int y = LAST_FIRST_ROW;
        for (ResultsSheetText.RecordLine best : records) {
            left(g, best.name(), Hud.BODY_FONT, Hud.TEXT_DIM, RIGHT, y);
            left(g, best.value(), Hud.BODY_FONT, Hud.FOREGROUND, RIGHT + RECORD_VALUE_FROM, y);
            right(g, best.by(), Hud.BODY_FONT, Hud.TEXT_DIM, RIGHT + RIGHT_WIDTH, y);
            y += ROW;
        }
    }

    private void paintHint(Graphics2D g) {
        int middle = (FOOT_RULE + HEIGHT) / 2;
        int textFrom = right(g, HINT, Hud.CAPTION_FONT, Hud.TEXT_GLOSS, WIDTH - INSET, middle + 4);
        String key = GameKey.CANCEL.chip();
        Hud.paintChip(g, key, textFrom - Hud.CHIP_GAP - Hud.chipRoom(this, key), middle - Hud.CHIP_SIZE / 2f, Hud.CHIP_BORDER,
                Hud.FOREGROUND);
    }

    private static void rule(Graphics2D g, int x, int y, int width) {
        g.setColor(Hud.BORDER_DISABLED);
        g.fillRect(x, y, width, 1);
    }

    private static void section(Graphics2D g, String caption, int x, int baseline) {
        left(g, caption, SECTION_FONT, Hud.TEXT_GLOSS, x, baseline);
    }

    /** A square of {@code tone} standing on {@code baseline}. */
    private static void swatch(Graphics2D g, Color tone, int x, int baseline) {
        g.setColor(tone);
        g.fillRect(x, baseline - SWATCH, SWATCH, SWATCH);
    }

    /** @return where the text ends */
    private static int left(Graphics2D g, String text, Font font, Color ink, int x, int baseline) {
        g.setFont(font);
        g.setColor(ink);
        g.drawString(text, x, baseline);
        return x + g.getFontMetrics().stringWidth(text);
    }

    /** @return where the text begins */
    private static int right(Graphics2D g, String text, Font font, Color ink, int end, int baseline) {
        int x = end - g.getFontMetrics(font).stringWidth(text);
        left(g, text, font, ink, x, baseline);
        return x;
    }

    private static void centred(Graphics2D g, String text, Font font, Color ink, int middle, int baseline) {
        left(g, text, font, ink, middle - g.getFontMetrics(font).stringWidth(text) / 2, baseline);
    }
}
