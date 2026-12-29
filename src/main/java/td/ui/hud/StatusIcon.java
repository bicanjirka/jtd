package td.ui.hud;

import td.economy.StatusTerm;
import td.ui.paint.Hud;
import td.ui.paint.Pictogram;
import td.ui.paint.PictogramCatalogue;
import td.ui.paint.RoleColors;
import td.ui.paint.TermIconPainter;
import td.ui.render.Palette;
import td.ui.sheet.TermLooks;
import td.util.ThreadConfined;

import javax.swing.JComponent;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.io.Serial;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * One status bar entry: the term's framed face, then what it counts. The round is a skull per round, or as many as there is
 * room for and how many more follow, the current one pulsing and a skull cracking as its round ends; the lives a heart each
 * (a number when there are too many or none, an infinity while a leak takes none), the score and the cash a bold number, the
 * cash against its right edge, with a tag during free build. The pointer over it brightens it, and a flash brightens the face.
 * <p>
 * It keeps the most room it has needed in a level, so a heart lost or a digit less moves none of its neighbours.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class StatusIcon extends JComponent {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Font VALUE_FONT = Hud.font(Font.BOLD, Hud.BODY);
    private static final Font MORE_FONT = Hud.font(Font.BOLD, Hud.CAPTION);
    private static final String WIDEST_MORE = "+99";
    static final int PADDING = 4;
    private static final int GAP = 6;
    private static final int SKULL_SIZE = 18;
    private static final int SKULL_GAP = 4;
    private static final int MORE_GAP = 4;
    private static final int MARK_HEIGHT = 2;
    /** Between the last round of an act and the first of the next, besides the gap of any two. */
    private static final int TURN_ROOM = 12;
    private static final int TURN_HEIGHT = 28;
    private static final float AHEAD_DARKEN = 0.3f;
    private static final long PULSE_PERIOD_MS = 1400;
    private static final float PULSE_LIGHTEN = 0.4f;
    private static final float CRACK_SHAKE_PX = 1.5f;
    private static final float CRACK_SHAKES = 3f;
    private static final float CRACK_POP = 0.3f;
    private static final float GLOW_RADIUS = 0.85f;
    private static final int GLOW_ALPHA = 80;
    /** What a glow, and a skull that shakes, reach beyond the skull. */
    private static final int GLOW_ROOM = 8;
    private static final int HEART_SIZE = 12;
    private static final int HEART_GAP = 2;
    private static final int HOVER_ALPHA = 36;
    private static final int FLASH_ALPHA = 150;
    private static final int ARC = 6;
    private static final Font INFINITY_FONT = Hud.font(Font.BOLD, Hud.HEADING);
    private static final String FREE_TAG = "FREE";
    private static final int FREE_TAG_GAP = 5;
    private static final int FREE_TAG_PADDING = 3;
    private static final int FREE_TAG_HEIGHT = 13;

    private final StatusTerm term;
    private StatusReadout readout = StatusReadout.empty();
    private final RoundCracks cracks = new RoundCracks();
    private RoundStrip rounds = RoundStrip.empty();
    private int widestCount = 0;
    private long nowMillis = 0L;
    private boolean animating = false;
    private float flash = 0f;
    private boolean hovered = false;

    StatusIcon(StatusTerm term) {
        this.term = term;
        this.setOpaque(false);
        this.setFocusable(false);
        this.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                StatusIcon.this.hovered = true;
                StatusIcon.this.repaint();
            }

            @Override
            public void mouseExited(MouseEvent event) {
                StatusIcon.this.hovered = false;
                StatusIcon.this.repaint();
            }
        });
    }

    /** As wide as the most it has shown needs, with room for the figures a level most often reaches. */
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(PADDING * 2 + TermIconPainter.ROW + GAP + this.contentWidth(),
                TermIconPainter.ROW + PADDING * 2);
    }

    /** Only over what it shows: it may be given more room than that. */
    @Override
    public boolean contains(int x, int y) {
        return super.contains(x, y) && x < this.getPreferredSize().width;
    }

    private int contentWidth() {
        int count = Math.max(this.widestCount, this.countWidth());
        return this.readout.cheats().freeBuild() && this.term == StatusTerm.CASH ? count + FREE_TAG_GAP + this.freeTagWidth() : count;
    }

    /** What the count shown now takes. */
    private int countWidth() {
        return switch (this.term) {
            case WAVE -> this.roundNumberWidth() + this.stripWidth();
            case LIVES -> Math.max(this.numberWidth("00"), this.readout.hearts().orElse(0) * (HEART_SIZE + HEART_GAP) - HEART_GAP);
            case SCORE -> this.numberWidth("0000");
            case CASH -> this.numberWidth("000");
        };
    }

    /** The number shown now, or {@code usual} if that is wider. */
    private int numberWidth(String usual) {
        FontMetrics metrics = this.getFontMetrics(VALUE_FONT);
        return Math.max(metrics.stringWidth(usual), metrics.stringWidth(this.readout.value(this.term)));
    }

    private int freeTagWidth() {
        return this.getFontMetrics(Hud.PRICE_FONT).stringWidth(FREE_TAG) + 2 * FREE_TAG_PADDING;
    }

    /** What every round takes, one skull each. */
    private int stripWidth() {
        return this.rounds.count() == 0 ? 0 : this.skullLeft(0, this.rounds.count() - 1) + SKULL_SIZE;
    }

    /** How far right of round {@code first}, the first one shown, the skull of {@code round} stands. */
    private int skullLeft(int first, int round) {
        return (round - first) * (SKULL_SIZE + SKULL_GAP) + this.rounds.acts().turnsBetween(first, round) * TURN_ROOM;
    }

    /** The rounds there is room for: all of them, or some and how many more follow. */
    private RoundStrip.Window shownRounds() {
        int room = this.getWidth() - PADDING * 2 - TermIconPainter.ROW - GAP - this.roundNumberWidth();
        if (this.stripWidth() <= room) {
            return this.rounds.window(this.rounds.count());
        }
        int turns = this.rounds.acts().turnsBetween(0, this.rounds.count()) * TURN_ROOM;
        int skulls = room - turns - MORE_GAP - this.getFontMetrics(MORE_FONT).stringWidth(WIDEST_MORE);
        return this.rounds.window(Math.max(1, (skulls + SKULL_GAP) / (SKULL_SIZE + SKULL_GAP)));
    }

    /** The room the round's number takes before the skulls: as much at the first round as at the last. */
    private int roundNumberWidth() {
        String widest = this.readout.rounds() + "/" + this.readout.rounds();
        return this.getFontMetrics(VALUE_FONT).stringWidth(widest) + GAP;
    }

    /** The round, from 0, whose skull is at {@code point}; empty beside the skulls. */
    OptionalInt roundAt(Point point) {
        if (this.term != StatusTerm.WAVE) {
            return OptionalInt.empty();
        }
        RoundStrip.Window window = this.shownRounds();
        return IntStream.range(window.start(), window.end())
                .filter(round -> this.skullPlace(this.skullLeft(window.start(), round), SKULL_GAP / 2).contains(point)).findFirst();
    }

    /** Where the skull of {@code round} stands, one of those shown. */
    Rectangle placeOf(int round) {
        return this.skullPlace(this.skullLeft(this.shownRounds().start(), round), SKULL_GAP / 2);
    }

    StatusTerm term() {
        return this.term;
    }

    StatusReadout readout() {
        return this.readout;
    }

    float flash() {
        return this.flash;
    }

    void show(StatusReadout next) {
        if (!next.equals(this.readout)) {
            int before = this.contentWidth();
            this.readout = next;
            this.settleWidth(before);
        }
    }

    /** The next strip is a baseline, cracking nothing, and the room the last level needed is given up. */
    void reset() {
        this.cracks.reset();
        this.widestCount = 0;
    }

    void showRounds(RoundStrip next, long nowMillis) {
        if (!next.equals(this.rounds)) {
            int before = this.contentWidth();
            this.cracks.observe(next, nowMillis);
            this.nowMillis = nowMillis;
            this.rounds = next;
            this.settleWidth(before);
        }
    }

    private void settleWidth(int before) {
        this.widestCount = Math.max(this.widestCount, this.countWidth());
        if (this.contentWidth() != before) {
            this.revalidate();
        }
        this.repaint();
    }

    /** Moves the strip's clock on: repaints while a skull cracks, and once more as it settles; a pulse repaints its own skull only. */
    void animate(long nowMillis) {
        this.nowMillis = nowMillis;
        boolean cracking = this.cracks.active(nowMillis);
        int current = this.rounds.states().indexOf(RoundStrip.State.CURRENT);
        if (cracking || this.animating) {
            this.repaint();
        } else if (current >= 0) {
            this.repaint(this.skullPlace(this.skullLeft(this.shownRounds().start(), current), GLOW_ROOM));
        }
        this.animating = cracking;
    }

    /** The skull {@code across} the strip, as high as the strip, with {@code around} at each side. */
    private Rectangle skullPlace(int across, int around) {
        int left = PADDING + TermIconPainter.ROW + GAP + this.roundNumberWidth() + across;
        return new Rectangle(left - around, 0, SKULL_SIZE + 2 * around, this.getHeight());
    }

    /** How brightly the face flashes now, from 0 to 1. */
    void flash(float strength) {
        if (strength != this.flash) {
            this.flash = strength;
            this.repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (this.hovered) {
            g2.setColor(new Color(255, 255, 255, HOVER_ALPHA));
            Dimension lit = this.getPreferredSize();
            g2.fillRoundRect(0, (this.getHeight() - lit.height) / 2, Math.min(this.getWidth(), lit.width), lit.height, ARC, ARC);
        }
        int top = (this.getHeight() - TermIconPainter.ROW) / 2;
        Graphics2D face = (Graphics2D) g2.create();
        face.translate(PADDING, top);
        TermIconPainter.paint(face, TermLooks.faceOf(this.term), TermIconPainter.ROW);
        face.dispose();
        if (this.flash > 0f) {
            g2.setColor(new Color(255, 255, 255, Math.round(FLASH_ALPHA * this.flash)));
            g2.fillRoundRect(PADDING, top, TermIconPainter.ROW, TermIconPainter.ROW, ARC, ARC);
        }
        int x = PADDING + TermIconPainter.ROW + GAP;
        switch (this.term) {
            case WAVE -> this.paintRounds(g2, x);
            case LIVES -> this.paintLives(g2, x);
            case SCORE -> this.paintNumber(g2, x);
            case CASH -> this.paintCash(g2);
        }
        g2.dispose();
    }

    private void paintRounds(Graphics2D g2, int x) {
        RoundStrip.Window window = this.shownRounds();
        int y = (this.getHeight() - SKULL_SIZE - MARK_HEIGHT) / 2 - 1;
        this.paintNumber(g2, x);
        int strip = x + this.roundNumberWidth();
        float pulse = (float) (0.5 - 0.5 * Math.cos(2 * Math.PI * (this.nowMillis % PULSE_PERIOD_MS) / PULSE_PERIOD_MS));
        for (int round = window.start(); round < window.end(); round++) {
            int left = strip + this.skullLeft(window.start(), round);
            if (round > window.start() && this.rounds.acts().turnsAt(round)) {
                this.paintTurn(g2, left - (SKULL_GAP + TURN_ROOM) / 2);
            }
            if (g2.hitClip(left - GLOW_ROOM, 0, SKULL_SIZE + 2 * GLOW_ROOM, this.getHeight())) {
                this.paintSkull(g2, round, left, y, pulse);
            }
            if (this.rounds.stateAt(round) == RoundStrip.State.CURRENT) {
                Color mark = RoleColors.colorFor(Palette.ROUND_CURRENT);
                g2.setColor(new Color(mark.getRed(), mark.getGreen(), mark.getBlue(), Math.round(110 + 145 * pulse)));
                g2.fillRoundRect(left + 1, y + SKULL_SIZE + 2, SKULL_SIZE - 2, MARK_HEIGHT, MARK_HEIGHT, MARK_HEIGHT);
            }
        }
        if (window.hiddenAfter() > 0) {
            g2.setFont(MORE_FONT);
            FontMetrics metrics = g2.getFontMetrics();
            g2.setColor(RoleColors.colorFor(RoundSkulls.kindTone(this.rounds.strongestFrom(window.end()))));
            g2.drawString("+" + window.hiddenAfter(), strip + this.skullLeft(window.start(), window.end() - 1) + SKULL_SIZE + MORE_GAP,
                    (this.getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
        }
    }

    /** Where one act ends and the next begins: a line the strip breaks at. */
    private void paintTurn(Graphics2D g2, int x) {
        g2.setColor(Hud.BORDER_IDLE);
        g2.fillRect(x, (this.getHeight() - TURN_HEIGHT) / 2, 1, TURN_HEIGHT);
    }

    /** One skull: dimmed to come, brightening and dimming while current, and on cracking a white flash that shakes and settles. */
    private void paintSkull(Graphics2D g2, int round, int x, int y, float pulse) {
        RoundStrip.State state = this.rounds.stateAt(round);
        RoundSkulls.Kind kind = this.rounds.kindAt(round);
        Pictogram skull = PictogramCatalogue.of(RoundSkulls.pictogram(kind, state)).orElseThrow();
        Color ink = RoleColors.colorFor(RoundSkulls.tone(kind, state));
        float crack = this.cracks.progress(round, this.nowMillis);
        float centre = SKULL_SIZE / 2f;
        if (kind == RoundSkulls.Kind.BOSS && !state.isOver()) {
            paintGlow(g2, ink, x + centre, y + centre, state == RoundStrip.State.CURRENT ? pulse : 0.5f, SKULL_SIZE);
        }
        switch (state) {
            case AHEAD -> ink = mix(ink, Color.BLACK, AHEAD_DARKEN);
            case CURRENT -> ink = mix(ink, Color.WHITE, PULSE_LIGHTEN * pulse);
            case CLEARED, LEAKED -> ink = mix(Color.WHITE, ink, crack);
        }
        float settle = 1f - crack;
        double shake = Math.sin(crack * Math.PI * 2 * CRACK_SHAKES) * settle * CRACK_SHAKE_PX;
        double pop = 1 + CRACK_POP * settle * settle;
        Graphics2D one = (Graphics2D) g2.create();
        one.translate(x + centre + shake, y + centre);
        double scale = pop * SKULL_SIZE / Pictogram.UNIT;
        one.scale(scale, scale);
        one.translate(-Pictogram.UNIT / 2, -Pictogram.UNIT / 2);
        // The strip sits on the header's black, so a knock-out is black too.
        TermIconPainter.paintLayers(one, skull, ink, Color.BLACK);
        one.dispose();
    }

    private static void paintGlow(Graphics2D g2, Color tone, float cx, float cy, float strength, int size) {
        float radius = size * GLOW_RADIUS;
        Color inner = new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), Math.round(GLOW_ALPHA * (0.5f + strength)));
        Color outer = new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), 0);
        Graphics2D glow = (Graphics2D) g2.create();
        glow.setPaint(new RadialGradientPaint(cx, cy, radius, new float[]{0f, 1f}, new Color[]{inner, outer}));
        glow.fill(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2));
        glow.dispose();
    }

    private static Color mix(Color a, Color b, float t) {
        return new Color(Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private void paintLives(Graphics2D g2, int x) {
        if (this.readout.cheats().livesUnlimited()) {
            this.paintValue(g2, x, INFINITY_FONT, RoleColors.colorFor(Palette.TERM_STATUS_LIVES));
            return;
        }
        this.readout.hearts().ifPresentOrElse(hearts -> this.paintHearts(g2, x, hearts), () -> this.paintNumber(g2, x));
    }

    private void paintHearts(Graphics2D g2, int x, int hearts) {
        Pictogram heart = PictogramCatalogue.of(this.term.key()).orElseThrow();
        g2.setColor(RoleColors.colorFor(Palette.TERM_STATUS_LIVES));
        double y = (this.getHeight() - HEART_SIZE) / 2.0;
        double scale = HEART_SIZE / (double) Pictogram.UNIT;
        for (int i = 0; i < hearts; i++) {
            Graphics2D one = (Graphics2D) g2.create();
            one.translate(x + i * (HEART_SIZE + HEART_GAP), y);
            one.scale(scale, scale);
            heart.layers().forEach(layer -> one.fill(layer.shape()));
            one.dispose();
        }
    }

    private void paintNumber(Graphics2D g2, int x) {
        this.paintValue(g2, x, VALUE_FONT, Hud.FOREGROUND);
    }

    private void paintValue(Graphics2D g2, int x, Font font, Color color) {
        g2.setFont(font);
        FontMetrics metrics = g2.getFontMetrics();
        g2.setColor(color);
        g2.drawString(this.readout.value(this.term), x,
                (this.getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
    }

    private void paintCash(Graphics2D g2) {
        int right = this.getWidth() - PADDING;
        int left = right - this.freeTagWidth();
        boolean free = this.readout.cheats().freeBuild();
        this.paintNumber(g2, (free ? left - FREE_TAG_GAP : right) - this.getFontMetrics(VALUE_FONT).stringWidth(this.readout.value(this.term)));
        if (!free) {
            return;
        }
        int top = (this.getHeight() - FREE_TAG_HEIGHT) / 2;
        g2.setColor(Hud.FOREGROUND);
        g2.fillRoundRect(left, top, this.freeTagWidth(), FREE_TAG_HEIGHT, ARC, ARC);
        g2.setFont(Hud.PRICE_FONT);
        FontMetrics metrics = g2.getFontMetrics();
        g2.setColor(Hud.BACKGROUND);
        g2.drawString(FREE_TAG, left + FREE_TAG_PADDING, top + (FREE_TAG_HEIGHT - metrics.getHeight()) / 2 + metrics.getAscent());
    }
}
