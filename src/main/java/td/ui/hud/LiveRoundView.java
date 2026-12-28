package td.ui.hud;

import td.dev.WaveSheet;
import td.dev.WaveSheet.Dealt;
import td.dev.WaveSheet.Live;
import td.path.PathColor;
import td.term.TermNumbers;
import td.ui.paint.Hud;
import td.ui.paint.RoleColors;
import td.ui.sheet.TooltipSpot;
import td.ui.tower.TowerBodyLooks;
import td.util.ThreadConfined;
import td.world.GameWorld;

import javax.swing.JComponent;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.io.Serial;
import java.util.List;
import java.util.Optional;

/**
 * How the round out goes: what fell, how close each lane's enemies came, what the kills paid and which towers dealt the
 * damage. Every figure keeps its place as it grows, and a type of tower its place among the others.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LiveRoundView extends JComponent {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int TITLE_LINE = 24;
    private static final int LINE = 18;
    private static final int CAPTIONS_TOP = TITLE_LINE + 6;
    private static final int ROWS_TOP = CAPTIONS_TOP + LINE;
    private static final int PAID_GAP = 6;
    /** Between the lanes' half and the towers'. */
    private static final int GUTTER = 18;
    private static final int CHEVRON_ROOM = 18;
    private static final int CHEVRON = 7;
    private static final int NAME_ROOM = 56;
    private static final int PERCENT_ROOM = 38;
    private static final int BAR_HEIGHT = 6;
    private static final Font TITLE = Hud.font(Font.BOLD, Hud.TITLE);
    private static final Font BOLD = Hud.font(Font.BOLD, Hud.BODY);

    private final transient LaneChevron chevron = new LaneChevron();
    private transient Optional<GameWorld> world = Optional.empty();
    private transient Optional<Live> live = Optional.empty();
    private int round;
    private int rounds;

    void setGameWorld(GameWorld shown) {
        this.world = Optional.of(shown);
    }

    /** Shows the round out; one that is over stays as it was, for whoever hides this. */
    void show(WaveSheet sheet) {
        if (sheet.live().isEmpty() || sheet.live().equals(this.live) && sheet.stage().round() == this.round) {
            return;
        }
        this.live = sheet.live();
        this.round = sheet.stage().round();
        this.rounds = sheet.table().rows().size();
        repaint();
    }

    private int half() {
        return (getWidth() - GUTTER) / 2;
    }

    private int paidTop(Live now) {
        return ROWS_TOP + now.closest().size() * LINE + PAID_GAP;
    }

    /** What is under {@code point}, and what it means. */
    Optional<TooltipSpot> spotAt(Point point) {
        return this.live.map(now -> {
            if (point.y < CAPTIONS_TOP) {
                return spot("This round", "Enemies killed and leaked, of all that came so far: the fight may bring more than the scripts hold.",
                        new Rectangle(0, 0, getWidth(), CAPTIONS_TOP));
            }
            if (point.x > this.half()) {
                return spot("Damage this round", "What each type of tower dealt since the round was sent, of what all of them did.",
                        new Rectangle(this.half() + GUTTER, CAPTIONS_TOP, this.half(), LINE + Math.max(1, now.damage().size()) * LINE));
            }
            int paidTop = this.paidTop(now);
            if (point.y < paidTop) {
                return spot("Closest to the end", "How far along its lane the furthest enemy came so far. One that leaked went all the way.",
                        new Rectangle(0, CAPTIONS_TOP, this.half(), paidTop - PAID_GAP - CAPTIONS_TOP));
            }
            return spot("Paid so far", "What the round's kills paid, of what it should pay in all if it has a number.",
                    new Rectangle(0, paidTop, this.half(), 3 * LINE));
        }).filter(spot -> spot.bounds().contains(point));
    }

    private static TooltipSpot spot(String name, String what, Rectangle bounds) {
        return new TooltipSpot(NamedTooltip.of(name, what), bounds);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        this.live.ifPresent(now -> {
            this.paintHead(g2, now);
            this.paintLanes(g2, now);
            this.paintPaid(g2, now);
            this.paintDamage(g2, now);
        });
        g2.dispose();
    }

    private void paintHead(Graphics2D g2, Live now) {
        String title = "Now: Round " + this.round;
        left(g2, title, TITLE, Hud.FOREGROUND, 0, 0, TITLE_LINE);
        left(g2, "/" + this.rounds, Hud.BODY_FONT, Hud.TEXT_DIM, g2.getFontMetrics(TITLE).stringWidth(title) + 6, 0, TITLE_LINE);
        String leaked = LiveRoundText.leaked(now.fallen());
        right(g2, leaked, Hud.BODY_FONT, now.fallen().leaks() > 0 ? Hud.SHORT : Hud.FOREGROUND, getWidth(), 0, TITLE_LINE);
        right(g2, LiveRoundText.killed(now.fallen()), Hud.BODY_FONT, Hud.FOREGROUND,
                getWidth() - g2.getFontMetrics(Hud.BODY_FONT).stringWidth(leaked), 0, TITLE_LINE);
    }

    private void paintLanes(Graphics2D g2, Live now) {
        left(g2, "Closest to the end", Hud.CAPTION_FONT, Hud.TEXT_DIM, 0, CAPTIONS_TOP, LINE);
        // One lane alone needs no telling from the others.
        int from = now.closest().size() > 1 ? CHEVRON_ROOM : 0;
        for (int lane = 0; lane < now.closest().size(); lane++) {
            int top = ROWS_TOP + lane * LINE;
            int reached = now.closest().get(lane);
            PathColor color = this.colorOf(lane);
            if (from > 0) {
                this.chevron.paint(g2, color, CHEVRON_ROOM / 3f, top + LINE / 2f, CHEVRON);
            }
            Rectangle track = new Rectangle(from, top, this.half() - PERCENT_ROOM - from, LINE);
            paintBar(g2, track, (double) reached / LiveRoundText.WHOLE_LANE, Hud.colorOf(color));
            boolean leaked = reached >= LiveRoundText.WHOLE_LANE;
            right(g2, LiveRoundText.closest(reached), Hud.BODY_FONT, leaked ? Hud.SHORT : Hud.FOREGROUND, this.half(), top, LINE);
        }
    }

    /** Of the lanes of the round shown: it stays on the sheet after its end, when other lanes may be in play. */
    private PathColor colorOf(int lane) {
        return this.world.map(GameWorld::level).map(level -> level.lanesAt(this.round - 1)).filter(lanes -> lane < lanes.size())
                .map(lanes -> lanes.get(lane).color()).orElse(PathColor.DEFAULT);
    }

    private void paintPaid(Graphics2D g2, Live now) {
        int top = this.paidTop(now);
        boolean last = this.round == this.rounds;
        left(g2, "Paid so far", Hud.CAPTION_FONT, Hud.TEXT_DIM, 0, top, LINE);
        String paid = TermNumbers.number(now.paid().soFar());
        left(g2, paid, BOLD, Hud.FOREGROUND, 0, top + LINE, LINE);
        left(g2, LiveRoundText.should(now.paid()), Hud.BODY_FONT, Hud.FOREGROUND, g2.getFontMetrics(BOLD).stringWidth(paid), top + LINE, LINE);
        left(g2, LiveRoundText.payNote(now, last), Hud.BODY_FONT, Hud.TEXT_DIM, 0, top + 2 * LINE, LINE);
    }

    private void paintDamage(Graphics2D g2, Live now) {
        int x = this.half() + GUTTER;
        left(g2, "Damage this round", Hud.CAPTION_FONT, Hud.TEXT_DIM, x, CAPTIONS_TOP, LINE);
        List<Dealt> types = now.damage();
        if (types.isEmpty()) {
            left(g2, "No tower stands", Hud.BODY_FONT, Hud.TEXT_DIM, x, ROWS_TOP, LINE);
        }
        int top = ROWS_TOP;
        for (Dealt type : types) {
            Color ink = type.damage() > 0 ? Hud.FOREGROUND : Hud.TEXT_DIM;
            left(g2, type.type().displayName(), Hud.BODY_FONT, ink, x, top, LINE);
            Rectangle track = new Rectangle(x + NAME_ROOM, top, getWidth() - PERCENT_ROOM - x - NAME_ROOM, LINE);
            paintBar(g2, track, LiveRoundText.share(now, type), RoleColors.colorFor(TowerBodyLooks.bodyPaletteFor(type.type())));
            right(g2, LiveRoundText.shareText(now, type), Hud.BODY_FONT, ink, getWidth(), top, LINE);
            top += LINE;
        }
    }

    /** Across the middle of {@code line}, filled from the left. */
    private static void paintBar(Graphics2D g2, Rectangle line, double share, Color color) {
        int y = line.y + (line.height - BAR_HEIGHT) / 2;
        g2.setColor(Hud.FILL_HOVER);
        g2.fillRoundRect(line.x, y, line.width, BAR_HEIGHT, BAR_HEIGHT, BAR_HEIGHT);
        int filled = (int) Math.round(line.width * share);
        if (share > 0) {
            g2.setColor(color);
            g2.fillRoundRect(line.x, y, Math.max(BAR_HEIGHT / 2, filled), BAR_HEIGHT, BAR_HEIGHT, BAR_HEIGHT);
        }
    }

    private static void left(Graphics2D g2, String text, Font font, Color ink, int x, int top, int height) {
        g2.setFont(font);
        g2.setColor(ink);
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(text, x, top + (height - metrics.getAscent() - metrics.getDescent()) / 2 + metrics.getAscent());
    }

    /** Ends at {@code x}. */
    private static void right(Graphics2D g2, String text, Font font, Color ink, int x, int top, int height) {
        left(g2, text, font, ink, x - g2.getFontMetrics(font).stringWidth(text), top, height);
    }
}
