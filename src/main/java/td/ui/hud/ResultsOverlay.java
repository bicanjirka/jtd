package td.ui.hud;

import td.ui.control.ControlFace;
import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.ui.paint.Easing;
import td.ui.paint.Hud;
import td.ui.paint.MomentLength;
import td.util.ThreadConfined;

import javax.swing.JPanel;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.io.Serial;
import java.util.Optional;

/**
 * The results of a level that is over, laid over the board's whole room: a flat veil with the card at its centre, which
 * fade in together, or, while the player has lifted them to look at the board, one button that brings them back. It
 * takes no click of its own, so one beside the card reaches the board beneath.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class ResultsOverlay extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    /** How much of the board the veil hides. */
    private static final float VEIL = 0.5f;
    private static final int BUTTON_TOP = 12;
    private static final double NANOS = 1e9;

    private final ResultsCard card = new ResultsCard();
    private final HudButton bringBack = new HudButton("Results");

    /** Whether the results have come, shown or lifted. */
    private boolean come = false;
    private long shownAt = 0L;
    private boolean fading = false;

    public ResultsOverlay() {
        super(null);
        this.setOpaque(false);
        this.setVisible(false);
        this.bringBack.setFace(ControlFace.button().withChip(GameKey.CANCEL.chip()));
        this.bringBack.addActionListener(_ -> this.toggle());
        this.add(this.card);
        this.add(this.bringBack);
    }

    /** What the card's first button runs: the last wave sent, played again. */
    public void onPlayAgain(Runnable run) {
        this.card.onPlayAgain(run);
    }

    public void onRestartLevel(Runnable run) {
        this.card.onRestartLevel(run);
    }

    public void onBackToMenu(Runnable run) {
        this.card.onBackToMenu(run);
    }

    /** Fades the veil and the card in, the card saying {@code text}. */
    void show(ResultsSheetText text) {
        this.card.show(text);
        this.come = true;
        this.shownAt = System.nanoTime();
        this.fading = true;
        this.lift(false);
        this.setVisible(true);
    }

    /** Whether the results have come, lifted or not. */
    public boolean haveCome() {
        return this.come;
    }

    /** Lifts the sheet off the board, or brings it back; nothing before the results have come. */
    public void toggle() {
        if (this.come) {
            this.lift(this.card.isVisible());
        }
    }

    /** Takes everything away, for a level that is not over. */
    public void reset() {
        this.come = false;
        this.setVisible(false);
    }

    private void lift(boolean lifted) {
        this.card.setVisible(!lifted);
        this.bringBack.setVisible(lifted);
        this.repaint();
    }

    /**
     * What the next repaint of the board must take in besides the board, for the card may reach past its edges: the
     * card while it fades in, the repaint that finds it whole included; after that nothing.
     */
    Optional<Rectangle> nextFadeStep() {
        if (!this.fading) {
            return Optional.empty();
        }
        this.fading = this.strength() < 1;
        return Optional.of(this.card.getBounds());
    }

    /** How much of the veil and the card is there by now, on the wall clock: a paused game shows them too. */
    private float strength() {
        return (float) Easing.inOut((System.nanoTime() - this.shownAt) / NANOS / MomentLength.SHORT.seconds());
    }

    @Override
    public void doLayout() {
        this.card.setBounds(Math.max(0, (this.getWidth() - ResultsCard.WIDTH) / 2),
                Math.max(0, (this.getHeight() - ResultsCard.HEIGHT) / 2), ResultsCard.WIDTH, ResultsCard.HEIGHT);
        Dimension button = this.bringBack.getPreferredSize();
        this.bringBack.setBounds((this.getWidth() - button.width) / 2, BUTTON_TOP, button.width, button.height);
    }

    /** The veil, left out under the card once that hides all of it. */
    @Override
    protected void paintComponent(Graphics g) {
        if (!this.card.isVisible()) {
            return;
        }
        float strength = this.strength();
        g.setColor(veil(strength));
        if (strength < 1) {
            g.fillRect(0, 0, this.getWidth(), this.getHeight());
            return;
        }
        Rectangle hole = this.card.getBounds();
        int right = hole.x + hole.width;
        int below = hole.y + hole.height;
        g.fillRect(0, 0, this.getWidth(), hole.y);
        g.fillRect(0, below, this.getWidth(), this.getHeight() - below);
        g.fillRect(0, hole.y, hole.x, hole.height);
        g.fillRect(right, hole.y, this.getWidth() - right, hole.height);
    }

    private static Color veil(float strength) {
        return Hud.withAlpha(Hud.BACKGROUND, VEIL * strength);
    }

    @Override
    protected void paintChildren(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        if (this.card.isVisible()) {
            g2.setComposite(AlphaComposite.SrcOver.derive(this.strength()));
        }
        super.paintChildren(g2);
        g2.dispose();
    }
}
