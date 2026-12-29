package td.ui.hud;

import td.term.TermText;
import td.ui.render.InfoSheet;
import td.ui.render.Palette;
import td.ui.render.SheetLine;
import td.ui.sheet.ConfirmPopup;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.util.TickSpeed;

import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.SwingUtilities;

import java.awt.Rectangle;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Asks over the board the two questions that undo play, abandoning the level and restarting a wave, and pauses the
 * game while one is open.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class LevelQuestions {

    private final JLayeredPane layer;
    private final JComponent board;
    private final TooltipLayer tooltips;
    private final Supplier<TickSpeed> speed;
    private final Consumer<TickSpeed> setSpeed;

    private Optional<ConfirmPopup> openQuestion = Optional.empty();

    /**
     * @param board    what the question opens over the middle of
     * @param speed    the speed the game runs at
     * @param setSpeed changes it
     */
    public LevelQuestions(JLayeredPane layer, JComponent board, TooltipLayer tooltips, Supplier<TickSpeed> speed,
            Consumer<TickSpeed> setSpeed) {
        this.layer = layer;
        this.board = board;
        this.tooltips = tooltips;
        this.speed = speed;
        this.setSpeed = setSpeed;
    }

    /** Whether a question is open now. */
    public boolean isOpen() {
        return this.openQuestion.filter(ConfirmPopup::isOpen).isPresent();
    }

    /** Closes the open question, if there is one, as its Cancel would: what it asked about is settled. */
    public void cancel() {
        this.openQuestion.ifPresent(ConfirmPopup::cancel);
    }

    /** Pauses while the question is open, runs {@code abandon} on its confirming, and restores the speed on Cancel. */
    public void askToAbandonLevel(Runnable abandon) {
        this.ask(new InfoSheet(List.of(
                new SheetLine.Title(SheetLine.Glyph.CROSS, Palette.UPGRADE_GATE_UNMET, "Level select", ""),
                new SheetLine.Prose(TermText.of("Abandon this level and go to the level select?")))),
                "Abandon", _ -> abandon.run());
    }

    /** Pauses while the question is open, runs {@code restart} on its confirming, and restores the speed on Cancel. */
    public void askToRestartLevel(Runnable restart) {
        this.ask(new InfoSheet(List.of(
                new SheetLine.Title(SheetLine.Glyph.CROSS, Palette.UPGRADE_GATE_UNMET, "Restart level", ""),
                new SheetLine.Prose(TermText.of("Start this level again from its first round? All you built is lost.")))),
                "Restart", _ -> restart.run());
    }

    /** Asks whether to put wave {@code wave} back as it was sent; confirming hands {@code restart} the speed it had. */
    public void askToRestartWave(int wave, Consumer<TickSpeed> restart) {
        this.ask(new InfoSheet(List.of(
                new SheetLine.Title(SheetLine.Glyph.CHEVRON, Palette.TERM_STATUS_WAVE, "Restart round " + wave, ""),
                new SheetLine.Prose(TermText.of("Put the game back as it was when round " + wave
                        + " was sent? What was bought since is refunded.")))),
                "Restart", restart);
    }

    /**
     * Pauses while {@code question} is open over the board. Confirming runs {@code onConfirm} with the speed the game
     * had; Cancel plays on at it.
     */
    private void ask(InfoSheet question, String confirm, Consumer<TickSpeed> onConfirm) {
        TickSpeed previousSpeed = this.speed.get();
        this.setSpeed.accept(TickSpeed.PAUSED);
        this.tooltips.closeAll();
        this.openQuestion = Optional.of(ConfirmPopup.open(this.layer, this.tooltips.glyphs(), this.boardCentre(), question, confirm,
                ConfirmPopup.IRREVERSIBLE, () -> onConfirm.accept(previousSpeed),
                () -> this.setSpeed.accept(previousSpeed)));
    }

    private Rectangle boardCentre() {
        Rectangle at = SwingUtilities.convertRectangle(this.board.getParent(), this.board.getBounds(), this.layer);
        return new Rectangle((int) at.getCenterX(), (int) at.getCenterY() - 60, 1, 1);
    }
}
