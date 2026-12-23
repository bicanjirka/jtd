package td.ui.hud;

import td.economy.StatusTerm;
import td.ui.control.GameKey;
import td.ui.paint.Hud;
import td.ui.paint.RoleColors;
import td.ui.paint.TermIconPainter;
import td.ui.render.InfoSheet;
import td.ui.render.Palette;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.ui.sheet.TermLooks;
import td.ui.sheet.TooltipSpot;
import td.util.ThreadConfined;

import javax.swing.JComponent;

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
import java.io.Serial;
import java.util.Optional;

/**
 * The Waves panel's one line of words: which round it shows, the Boss it sends and what it pays, and at the right the
 * prompt to send it or how many enemies the round in play has left. Tells when the pointer rests on that count.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class WaveHeading extends JComponent {
    @Serial
    private static final long serialVersionUID = 1L;

    private static final int HEIGHT = 22;
    private static final Font TITLE_FONT = Hud.font(Font.BOLD, Hud.TITLE);
    private static final String SEND = "Send it";
    private static final int GAP = 8;
    private static final int ICON = 14;
    private static final int ICON_GAP = 3;

    private transient Optional<WavesReadout.Round> round = Optional.empty();
    private boolean sendable = false;
    private String left = "";
    private boolean pointed = false;
    private transient Runnable onPointed = () -> {
    };

    WaveHeading() {
        MouseAdapter pointer = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                WaveHeading.this.point(WaveHeading.this.leftBounds().contains(event.getPoint()));
            }

            @Override
            public void mouseExited(MouseEvent event) {
                WaveHeading.this.point(false);
            }
        };
        addMouseListener(pointer);
        addMouseMotionListener(pointer);
    }

    /** What to do when the pointer comes to rest on the count of enemies left, and when it leaves it. */
    void onPointed(Runnable changed) {
        this.onPointed = changed;
    }

    /** Whether the pointer is on the count of enemies left. */
    boolean isLeftPointed() {
        return this.pointed && !this.left.isEmpty();
    }

    void show(Optional<WavesReadout.Round> shown, boolean maySend) {
        this.round = shown;
        this.sendable = maySend;
        repaint();
    }

    /** {@code text} says how many enemies the round in play has left; empty while none is. */
    void showLeft(String text) {
        if (!text.equals(this.left)) {
            this.left = text;
            repaint();
        }
    }

    /** The tooltip of what the round pays, when {@code point} is on it. */
    Optional<TooltipSpot> spotAt(Point point) {
        return this.round.filter(shown -> !shown.pay().isEmpty()).flatMap(shown -> {
            Rectangle pay = new Rectangle(this.payX(shown), 0,
                    ICON + ICON_GAP + getFontMetrics(Hud.BODY_FONT).stringWidth(shown.pay()), HEIGHT);
            return pay.contains(point)
                    ? Optional.of(new TooltipSpot(new SheetTooltip(TooltipKey.of("round-pay", Integer.toString(shown.number())),
                            new InfoSheet(shown.payLines())), pay))
                    : Optional.empty();
        });
    }

    private void point(boolean on) {
        if (on != this.pointed) {
            this.pointed = on;
            repaint();
            this.onPointed.run();
        }
    }

    private int chipRoom() {
        return Hud.chipRoom(this, GameKey.PAUSE.chip()) - Hud.CHIP_INSET - Hud.CHIP_GAP;
    }

    private Rectangle leftBounds() {
        int wide = getFontMetrics(Hud.BODY_FONT).stringWidth(this.left);
        return new Rectangle(getWidth() - wide, 0, wide, HEIGHT);
    }

    private int suffixX(WavesReadout.Round shown) {
        return getFontMetrics(TITLE_FONT).stringWidth(shown.title()) + 1;
    }

    private int bossX(WavesReadout.Round shown) {
        return this.suffixX(shown) + getFontMetrics(Hud.BODY_FONT).stringWidth(shown.suffix()) + GAP;
    }

    private int payX(WavesReadout.Round shown) {
        int boss = getFontMetrics(Hud.BODY_FONT).stringWidth(this.bossFitting(shown));
        return this.bossX(shown) + (boss > 0 ? boss + GAP : 0);
    }

    /** The Boss's name, or nothing where the line has no room for it: the enemy under it carries its name too. */
    private String bossFitting(WavesReadout.Round shown) {
        FontMetrics metrics = getFontMetrics(Hud.BODY_FONT);
        int pay = shown.pay().isEmpty() ? 0 : GAP + ICON + ICON_GAP + metrics.stringWidth(shown.pay());
        int right = this.sendable ? metrics.stringWidth(SEND) + ICON_GAP + this.chipRoom() : metrics.stringWidth(this.left);
        int room = getWidth() - this.bossX(shown) - pay - right - GAP;
        return metrics.stringWidth(shown.bosses()) <= room ? shown.bosses() : "";
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(0, HEIGHT);
    }

    @Override
    public Dimension getMinimumSize() {
        return this.getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(Hud.BACKGROUND);
        g2.fillRect(0, 0, getWidth(), getHeight());
        FontMetrics title = getFontMetrics(TITLE_FONT);
        int baseline = (HEIGHT - title.getAscent() - title.getDescent()) / 2 + title.getAscent();
        this.round.ifPresent(shown -> this.paintRound(g2, shown, baseline));
        g2.setFont(Hud.BODY_FONT);
        if (this.sendable) {
            int chip = getWidth() - this.chipRoom();
            g2.setColor(Hud.FOREGROUND);
            g2.drawString(SEND, chip - ICON_GAP - g2.getFontMetrics().stringWidth(SEND), baseline);
            Hud.paintChip(g2, GameKey.PAUSE.chip(), chip, (HEIGHT - Hud.CHIP_SIZE) / 2f, Hud.CHIP_BORDER, Hud.FOREGROUND);
        } else {
            g2.setColor(this.pointed ? Hud.FOREGROUND : Hud.TEXT_DIM);
            Rectangle at = this.leftBounds();
            g2.drawString(this.left, at.x, baseline);
            // Dotted, as a word that says more when pointed at.
            for (int x = at.x; x < at.x + at.width; x += 3) {
                g2.fillRect(x, baseline + 3, 1, 1);
            }
        }
        g2.dispose();
    }

    private void paintRound(Graphics2D g2, WavesReadout.Round shown, int baseline) {
        g2.setFont(TITLE_FONT);
        g2.setColor(Hud.FOREGROUND);
        g2.drawString(shown.title(), 0, baseline);
        g2.setFont(Hud.BODY_FONT);
        g2.setColor(Hud.TEXT_DIM);
        g2.drawString(shown.suffix(), this.suffixX(shown), baseline);
        g2.setColor(RoleColors.colorFor(Palette.ROUND_SKULL_BOSS));
        g2.drawString(this.bossFitting(shown), this.bossX(shown), baseline);
        if (!shown.pay().isEmpty()) {
            int x = this.payX(shown);
            Graphics2D icon = (Graphics2D) g2.create();
            icon.translate(x, (HEIGHT - ICON) / 2);
            TermIconPainter.paint(icon, TermLooks.faceOf(StatusTerm.CASH), ICON);
            icon.dispose();
            g2.setColor(Hud.TEXT_DIM);
            g2.drawString(shown.pay(), x + ICON + ICON_GAP, baseline);
        }
    }
}
