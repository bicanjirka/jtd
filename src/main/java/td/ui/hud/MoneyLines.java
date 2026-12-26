package td.ui.hud;

import td.dev.MoneyCheck;
import td.ui.control.HudControls;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipSpot;
import td.util.ThreadConfined;

import javax.swing.JComponent;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;

/**
 * What the player has, in towers and in hand, beside what the rounds before have paid: in figures and as a bar, whose
 * track is all they could have had. The line of the cheats that are on is always kept free.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class MoneyLines extends JComponent {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int LINE = 16;
    private static final int BAR_TOP = LINE + 3;
    private static final int BAR_HEIGHT = 6;
    private static final int PARTS_TOP = BAR_TOP + BAR_HEIGHT + 3;
    private static final int CHEATS_TOP = PARTS_TOP + LINE;
    private static final Font BOLD = Hud.font(Font.BOLD, Hud.BODY);

    private transient MoneyCheck money = MoneyCheck.none();

    void show(MoneyCheck now) {
        if (!now.equals(this.money)) {
            this.money = now;
            repaint();
        }
    }

    TooltipSpot spot() {
        List<String> said = new ArrayList<>();
        said.add("What the towers cost and the cash in hand, of all a player could have by now: the starting credits and what every"
                + " round before paid with no leak. The bar shows the towers light and the cash darker.");
        if (this.money.estimated()) {
            said.add("~ is an estimate: a round without a number was not played with no leak yet.");
        }
        if (!this.money.cheats().isEmpty()) {
            said.add("Cheats of the dev panel that are on: " + String.join(", ", this.money.cheats()) + ".");
        }
        return PanelParts.spot(this, NamedTooltip.of("Money", said));
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(0, CHEATS_TOP + LINE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(BOLD);
        FontMetrics bold = g2.getFontMetrics();
        int baseline = bold.getAscent();
        g2.setColor(Hud.FOREGROUND);
        String have = WavePanelText.have(this.money);
        g2.drawString(have, 0, baseline);
        g2.setFont(Hud.BODY_FONT);
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(WavePanelText.could(this.money), bold.stringWidth(have), baseline);
        String difference = WavePanelText.difference(this.money);
        g2.drawString(difference, getWidth() - metrics.stringWidth(difference), baseline);
        this.paintBar(g2);
        g2.setColor(Hud.TEXT_DIM);
        g2.drawString(WavePanelText.where(this.money), 0, PARTS_TOP + metrics.getAscent());
        g2.drawString(HudControls.fitted(WavePanelText.cheats(this.money), getWidth(), metrics), 0, CHEATS_TOP + metrics.getAscent());
        g2.dispose();
    }

    private void paintBar(Graphics2D g2) {
        Rectangle track = new Rectangle(0, BAR_TOP, getWidth(), BAR_HEIGHT);
        g2.setColor(Hud.FILL_HOVER);
        g2.fill(track);
        double all = Math.max(1, Math.max(this.money.have(), this.money.could()));
        int towers = (int) Math.round(track.width * this.money.inTowers() / all);
        int have = (int) Math.round(track.width * this.money.have() / all);
        g2.setColor(Hud.BORDER_IDLE);
        g2.fillRect(track.x, track.y, have, track.height);
        g2.setColor(Hud.TEXT_DIM);
        g2.fillRect(track.x, track.y, towers, track.height);
    }
}
