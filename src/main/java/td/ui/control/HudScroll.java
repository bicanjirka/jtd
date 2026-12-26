package td.ui.control;

import td.ui.paint.Hud;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.plaf.basic.BasicScrollBarUI;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/** Scrolls what is taller than its room up and down, by the wheel or a slim bar at its right that shows only then. */
public final class HudScroll {

    /** The room the bar takes at the right. */
    public static final int BAR_WIDTH = 8;
    private static final int WHEEL_STEP = 16;
    private static final int LEAST_THUMB = 24;

    private HudScroll() {
    }

    public static JScrollPane around(JComponent content) {
        JScrollPane pane = new JScrollPane(content, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setBorder(null);
        pane.setBackground(Hud.BACKGROUND);
        pane.getViewport().setBackground(Hud.BACKGROUND);
        pane.setFocusable(false);
        JScrollBar bar = pane.getVerticalScrollBar();
        bar.setUI(new SlimBar());
        bar.setPreferredSize(new Dimension(BAR_WIDTH, 0));
        bar.setBackground(Hud.BACKGROUND);
        bar.setUnitIncrement(WHEEL_STEP);
        bar.setFocusable(false);
        return pane;
    }

    /** A thumb alone: no arrows and no track. */
    private static final class SlimBar extends BasicScrollBarUI {

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return noButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return noButton();
        }

        private static JButton noButton() {
            JButton none = new HudButton("");
            none.setPreferredSize(new Dimension(0, 0));
            return none;
        }

        @Override
        protected Dimension getMinimumThumbSize() {
            return new Dimension(BAR_WIDTH, LEAST_THUMB);
        }

        @Override
        protected void paintTrack(Graphics g, JComponent bar, Rectangle track) {
            g.setColor(Hud.BACKGROUND);
            g.fillRect(track.x, track.y, track.width, track.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent bar, Rectangle thumb) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(this.isDragging || this.isThumbRollover() ? Hud.BORDER_HOVER : Hud.BORDER_IDLE);
            float width = BAR_WIDTH - 4f;
            g2.fill(new RoundRectangle2D.Float(thumb.x + 2f, thumb.y, width, thumb.height, width, width));
            g2.dispose();
        }
    }
}
