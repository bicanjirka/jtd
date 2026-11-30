package td.ui.upgrade;

import td.tower.upgrade.UpgradeTier;
import td.ui.control.GameKey;
import td.ui.paint.Hud;
import td.ui.upgrade.UpgradeTreeLayout.Band;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Paints a tier's band: its ground, its numeral strip with the key chip that buys the tier's singles, and a locked
 * tier's gate line in the gap under it.
 */
final class TierBandPainter {

    private static final Color FOREGROUND = new Color(234, 234, 239);
    private static final Color DIM = new Color(169, 169, 172);
    private static final Color SHORT = Hud.SHORT;
    private static final Color BAND_LINE = new Color(42, 42, 44);
    private static final Color LOCKED_STRIP = new Color(21, 21, 23);
    private static final Color TRACK = new Color(42, 42, 44);
    private static final Font SMALL_NUMERAL_FONT = Hud.font(Font.BOLD, Hud.CAPTION);
    /** The key chip at the foot of a numeral strip: its height, and its gap to the strip's bottom. */
    private static final float CHIP_HEIGHT = Hud.CHIP_SIZE;
    private static final float CHIP_BOTTOM = 5f;

    private final Color tower;

    TierBandPainter(Color tower) {
        this.tower = tower;
    }

    /** The numeral strip of {@code band}: a click on it buys the tier's singles. */
    static Rectangle2D.Float stripBox(Band band) {
        return new Rectangle2D.Float(UpgradeTreeLayout.BAND_X, band.top(), UpgradeTreeLayout.NUMERAL_WIDTH,
                band.bottom() - band.top());
    }

    /** The gap under {@code band}, where its gate line runs: hovering it tells the gate's numbers. */
    static Rectangle2D.Float gateBox(Band band) {
        return new Rectangle2D.Float(UpgradeTreeLayout.BAND_X, band.bottom(),
                UpgradeTreeLayout.WIDTH - 2 * UpgradeTreeLayout.BAND_X, UpgradeTreeLayout.GAP);
    }

    /** The band's ground and its numeral strip: the numeral, and at its foot the key chip that buys its singles. */
    void paintBand(Graphics2D g, Band band, boolean open, TierFloor floor) {
        float left = UpgradeTreeLayout.BAND_X;
        float right = UpgradeTreeLayout.WIDTH - UpgradeTreeLayout.BAND_X;
        float height = band.bottom() - band.top();
        boolean hovered = switch (floor) {
            case TierFloor.Singles singles -> singles.hovered();
            case TierFloor.Gate _, TierFloor.Bought _, TierFloor.Empty _ -> false;
        };
        Color edge = open ? Hud.mix(this.tower, UpgradeTreeInk.BAND_FILL, 0.55f) : BAND_LINE;
        Shape ground = new RoundRectangle2D.Float(left + 0.5f, band.top() + 0.5f, right - left - 1f, height - 1f, 8f,
                8f);
        g.setColor(UpgradeTreeInk.BAND_FILL);
        g.fill(ground);
        Color strip = open ? Hud.mix(this.tower, UpgradeTreeInk.BAND_FILL, 0.82f) : LOCKED_STRIP;
        g.setColor(hovered ? Hud.mix(strip, UpgradeTreeInk.WHITE, 0.1f) : strip);
        g.fill(new RoundRectangle2D.Float(left + 0.5f, band.top() + 0.5f, UpgradeTreeLayout.NUMERAL_WIDTH,
                height - 1f, 7f, 7f));
        g.setStroke(new BasicStroke(1f));
        g.setColor(edge);
        g.draw(ground);
        float numeralEdge = left + UpgradeTreeLayout.NUMERAL_WIDTH + 0.5f;
        g.draw(new Line2D.Float(numeralEdge, band.top(), numeralEdge, band.bottom()));
        String numeral = UpgradeTier.numeralOf(band.tier());
        float centre = left + UpgradeTreeLayout.NUMERAL_WIDTH / 2;
        g.setColor(open ? this.tower : UpgradeTreeInk.GLOSS);
        UpgradeTreeInk.centred(g, numeral, numeral.length() > 2 ? SMALL_NUMERAL_FONT : UpgradeTreeInk.NUMERAL_FONT,
                centre, band.top() + (height - CHIP_HEIGHT - CHIP_BOTTOM) / 2 + 5.5f);
        this.paintKeyChip(g, band, floor, centre, hovered);
    }

    /** A locked tier's gate in the gap under its band: a track across, filled as far as the tower's XP has come. */
    static void paintGate(Graphics2D g, Band band, TierFloor.Gate gate) {
        float y = band.gateY();
        float left = UpgradeTreeLayout.BAND_X + 2f;
        float right = UpgradeTreeLayout.WIDTH - UpgradeTreeLayout.BAND_X - 2f;
        float share = gate.needed() == 0 ? 1f : Math.min(1f, gate.xp() / (float) gate.needed());
        g.setColor(TRACK);
        g.fill(new RoundRectangle2D.Float(left, y - 1f, right - left, 2f, 2f, 2f));
        g.setColor(DIM);
        g.fill(new RoundRectangle2D.Float(left, y - 1f, (right - left) * share, 2f, 2f, 2f));
    }

    /**
     * The tier's digit key in the one chip: plain while it buys singles (red ink when the credits cover none), a tick
     * in the tower's colour once they are all owned, disabled while the tier is locked, and absent when there is
     * nothing to buy.
     */
    private void paintKeyChip(Graphics2D g, Band band, TierFloor floor, float centre, boolean hovered) {
        String key = String.valueOf(GameKey.singlesKey(band.tier()));
        Color border;
        Color ink;
        switch (floor) {
            case TierFloor.Gate _ -> {
                border = Hud.BORDER_DISABLED;
                ink = Hud.TEXT_DISABLED;
            }
            case TierFloor.Singles singles -> {
                border = hovered ? Hud.BORDER_HOVER : Hud.CHIP_BORDER;
                ink = singles.shortOfCash() ? SHORT : FOREGROUND;
            }
            case TierFloor.Bought _ -> {
                border = this.tower;
                ink = this.tower;
                key = "✓";
            }
            case TierFloor.Empty _ -> {
                return;
            }
        }
        Hud.paintChipCentred(g, key, Math.round(centre), band.bottom() - CHIP_BOTTOM - CHIP_HEIGHT, border, ink);
    }
}
