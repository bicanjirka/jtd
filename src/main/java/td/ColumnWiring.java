package td;

import td.dev.WaveSheet;
import td.ui.hud.DevMode;
import td.ui.hud.GameScreen;
import td.ui.hud.PanelWaves;
import td.ui.hud.SideColumn;
import td.util.ThreadConfined;

/**
 * What the developer's column left of the board does: the wave panel shows the {@link WaveSession}'s sheet and asks it for
 * all the player does there. Whether the column is there at all is the menu's Dev switch, which starts at what the player
 * chose last and keeps what they choose next.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ColumnWiring {

    private final SideColumn column;
    private final WaveSession session;
    private final Runnable releaseFocus;

    /**
     * Wires the column of {@code screen} for as long as the window lives.
     *
     * @param toggleDevPanel opens or closes the dev panel
     * @param startAgain     asks for the last wave sent to be put back
     * @param releaseFocus   gives the keys back to the board
     */
    ColumnWiring(GameScreen screen, WaveSession session, TransportControl transport, PlayerSettings settings,
            Runnable toggleDevPanel, Runnable startAgain, Runnable releaseFocus) {
        this.column = screen.column();
        this.session = session;
        this.releaseFocus = releaseFocus;
        this.column.onIcons(toggleDevPanel, this::toggleWaves);
        this.wire(this.column.waves(), transport, startAgain);
        screen.levelSelect().dev().onChoice(mode -> {
            settings.keep(PlayerSettings.DEV, mode.word());
            session.setDev(mode == DevMode.ON);
            this.column.setVisible(mode == DevMode.ON);
        });
        screen.levelSelect().dev().restore(settings.kept(PlayerSettings.DEV));
    }

    private void wire(PanelWaves waves, TransportControl transport, Runnable startAgain) {
        waves.onTypedRound(this.session::typed);
        waves.onTypedCredits(this.session::typedStartingCredits);
        waves.onApplyRound((round, to) -> {
            boolean settled = this.session.applyRound(round, to);
            this.show();
            return settled;
        });
        waves.onApplyCredits(credits -> {
            boolean settled = this.session.applyStartingCredits(credits);
            this.show();
            return settled;
        });
        waves.onDrop(() -> {
            this.session.dropEdit();
            this.show();
        });
        waves.onOpenRound(round -> this.done(() -> this.session.openRound(round)));
        waves.onGoBack(round -> this.done(() -> this.session.goBack(round)));
        waves.onJump(round -> this.done(() -> this.session.jumpTo(round)));
        waves.onStartAgain(() -> this.done(startAgain));
        waves.onUndo(round -> this.done(() -> this.session.undo(round)));
        waves.onSend(() -> this.done(() -> transport.playAt(transport.playSpeed())));
        waves.onReleaseFocus(this.releaseFocus);
    }

    /** With every render pulse. */
    void pulse() {
        this.session.pulse();
        this.show();
    }

    /** Opens or closes the wave panel of the level in play. What is typed in it is applied before it closes. */
    void toggleWaves() {
        if (!this.session.isOpen()) {
            return;
        }
        this.done(this.session::settle);
        this.column.toggleWaves();
        this.show();
    }

    /** Has something done that no field is typed in for; the board gets the keys back from one. */
    private void done(Runnable action) {
        action.run();
        this.show();
        if (this.column.holdsFocus()) {
            this.releaseFocus.run();
        }
    }

    private void show() {
        if (this.column.areWavesOpen()) {
            WaveSheet sheet = this.session.sheet();
            this.column.waves().show(sheet);
        }
    }
}
