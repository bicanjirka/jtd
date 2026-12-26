package td;

import td.dev.WaveSheet;
import td.ui.hud.GameScreen;
import td.ui.hud.PanelDev;
import td.ui.hud.PanelWaves;
import td.ui.hud.SettingsPanel;
import td.ui.hud.SideColumn;
import td.util.ThreadConfined;

import java.util.function.Consumer;

/**
 * What the developer's panels left of the board do: the wave panel shows the {@link WaveSession}'s sheet and asks it for all
 * the player does there, and the dev panel follows the game while it is open. Whether they are there at all is a switch of the
 * settings, which starts at what the player chose last and keeps what they choose next.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ColumnWiring {

    private final SideColumn column;
    private final WaveSession session;
    private final Consumer<Boolean> showCellGrid;
    private final Runnable releaseFocus;
    private final Consumer<String> tell;

    /**
     * Wires the column of {@code screen} for as long as the window lives.
     *
     * @param showCellGrid has the board show the cell grid, or not
     * @param startAgain   asks for the last wave sent to be put back
     * @param releaseFocus gives the keys back to the board
     * @param tell         shows the player a text beside the board
     */
    ColumnWiring(GameScreen screen, WaveSession session, TransportControl transport, PlayerSettings settings,
            Consumer<Boolean> showCellGrid, Runnable startAgain, Runnable releaseFocus, Consumer<String> tell) {
        this.column = screen.column();
        this.session = session;
        this.showCellGrid = showCellGrid;
        this.releaseFocus = releaseFocus;
        this.tell = tell;
        this.column.onIcons(this::toggleDev, this::toggleWaves);
        this.wire(this.column.waves(), transport, startAgain);
        this.column.dev().onCellGrid(this::followCellGrid);
        SettingsPanel panel = screen.settings();
        panel.onDev(on -> {
            settings.keep(PlayerSettings.DEV, on ? PlayerSettings.ON : PlayerSettings.OFF);
            this.setDev(on);
        });
        boolean on = settings.kept(PlayerSettings.DEV).filter(PlayerSettings.ON::equals).isPresent();
        panel.showDev(on);
        this.setDev(on);
    }

    private void setDev(boolean on) {
        this.session.setDev(on).ifPresent(this.tell);
        this.column.setDev(on);
        this.followCellGrid();
    }

    /** The cell grid shows only while the panel that switches it does. */
    private void followCellGrid() {
        this.showCellGrid.accept(this.column.isDevOpen() && this.column.dev().isCellGridOn());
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

    /** With every render pulse, at tick {@code time}. */
    void pulse(int time) {
        this.session.pulse();
        this.show();
        if (this.column.isDevOpen()) {
            this.column.dev().doTick(time);
        }
    }

    /** Opens or closes the dev panel of the level in play. */
    void toggleDev() {
        PanelDev dev = this.column.dev();
        dev.refresh();
        dev.revealChips(false);
        this.toggle(this.column::toggleDev);
    }

    /** Opens or closes the wave panel of the level in play. */
    void toggleWaves() {
        this.toggle(this.column::toggleWaves);
    }

    /** What is typed in the wave panel is applied before it closes, or gives its place to the other. */
    private void toggle(Runnable panel) {
        if (!this.session.isOpen()) {
            return;
        }
        this.done(this.session::settle);
        panel.run();
        this.followCellGrid();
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
