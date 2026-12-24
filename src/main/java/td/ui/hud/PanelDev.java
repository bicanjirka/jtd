package td.ui.hud;

import td.dev.CellReadout;
import td.dev.DevControls;
import td.ui.control.HudControls;
import td.ui.number.DamageNumberTuning;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.world.GameWorld;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.io.Serial;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The hidden dev panel (Ctrl+Shift+D) for playtesting: set the economy, spawn any wave script,
 * move through the level, dial the game speed by ticks per second, push the selected tower or enemy about,
 * show the cell grid and try the sounds. It lays out one row per section, each a component of its own; the Sound row,
 * the tallest, is folded away until asked for, so the window fits a small screen. Board changes go to
 * {@link DevControls}; changes to the level's lifecycle, and the sounds, go up through the {@code onX} setters.
 * <p>
 * Every control has an Alt shortcut ({@link DevShortcuts}), which {@link #runShortcut} runs for the frame; holding
 * Alt shows each one's chip ({@link #revealChips}).
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class PanelDev extends JPanel implements CellReadout {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Space between sections. */
    private static final int ROW_GAP = 3;

    private final DevShortcuts shortcuts = new DevShortcuts();
    private final DevEconomySection economy;
    private final DevLevelSection level;
    private final DevSpeedSection speed;
    private final DevSpawnSection spawn;
    private final DevSelectedSection selected;
    private final DevBoardSection board;
    private final DevNumbersSection numbers;
    private final DevSoundSection sound;
    private final JLabel soundCaption;

    private DevControls dev;
    private Runnable onHeightChange = () -> {
    };

    public PanelDev() {
        setLayout(new GridBagLayout());
        setBackground(Hud.BACKGROUND);
        setBorder(HudControls.panelBorder("Dev · ctrl+shift+d · alt+h help"));

        Supplier<DevControls> controls = () -> this.dev;
        Consumer<String> status = this::showMessage;
        this.economy = new DevEconomySection(controls, this.shortcuts, status);
        this.level = new DevLevelSection(controls, this.shortcuts, status);
        this.speed = new DevSpeedSection(this.shortcuts);
        this.spawn = new DevSpawnSection(controls, this.shortcuts, status);
        this.selected = new DevSelectedSection(controls, this.shortcuts, status);
        this.board = new DevBoardSection(this.shortcuts);
        this.numbers = new DevNumbersSection(this.shortcuts, status);
        this.sound = new DevSoundSection(this.shortcuts, status, this.board::showSoundRow);
        this.section(0, "Economy", this.economy.component());
        this.section(1, "Level", this.level.component());
        this.section(2, "Speed", this.speed.component());
        this.section(3, "Spawn", this.spawn.component());
        this.section(4, "Selected", this.selected.component());
        this.section(5, "Board", this.board.component());
        this.section(6, "Numbers", this.numbers.component());
        this.soundCaption = this.section(7, "Sound", this.sound.component());
        this.showSoundRow(false);
        this.board.onSoundRow(this::showSoundRow);

        this.refresh();
    }

    /** The layer the preview enemies' tooltips, and those of the effects and buffs to choose from, open on. */
    public void setTooltips(TooltipLayer tooltips) {
        this.spawn.setTooltips(tooltips);
        this.selected.setTooltips(tooltips);
    }

    public void setGameWorld(GameWorld world, DevControls dev) {
        this.dev = dev;
        this.spawn.setGameWorld(world);
        this.refresh();
    }

    /** Called when a row comes or goes, so the window can make room for the panel again. */
    public void onHeightChange(Runnable listener) {
        this.onHeightChange = listener;
    }

    public void onSkipWave(Runnable listener) {
        this.level.onSkipWave(listener);
    }

    public void onJumpToWave(IntConsumer listener) {
        this.level.onJumpToWave(listener);
    }

    public void onRestart(Runnable listener) {
        this.level.onRestart(listener);
    }

    public void onStep(Runnable listener) {
        this.speed.onStep(listener);
    }

    /** Called with how many ticks per second faster the game should run; negative slows it. */
    public void onNudgeSpeed(IntConsumer listener) {
        this.speed.onNudgeSpeed(listener);
    }

    public void onResetTower(Runnable listener) {
        this.selected.onResetTower(listener);
    }

    public void onSaveGame(Runnable listener) {
        this.level.onSaveGame(listener);
    }

    public void onLoadGame(Runnable listener) {
        this.level.onLoadGame(listener);
    }

    /** Called with whether the cell grid should show. */
    public void onCellGrid(Consumer<Boolean> listener) {
        this.board.onCellGrid(listener);
    }

    /** Called with text for the info pane: the help, or a wave script's whole problem. */
    public void onInfoText(Consumer<String> listener) {
        this.board.onInfoText(listener);
        this.spawn.onInfoText(listener);
        this.numbers.onInfoText(listener);
    }

    /** Called with the damage numbers' tuning the Numbers row's knobs are set to; it lasts the run only. */
    public void onNumbersTuning(Consumer<DamageNumberTuning> listener) {
        this.numbers.onTuning(listener);
    }

    /**
     * What the Sound row offers and shows.
     *
     * @param names the sounds to choose from
     * @param last  who knows the last sounds
     * @param late  how many blocks of sound came too late
     */
    public void setSounds(List<String> names, HeardSound.Source last, IntSupplier late) {
        this.sound.setSounds(names, last, late);
    }

    /** Called with the name of a sound to play. */
    public void onPlaySound(Consumer<String> listener) {
        this.sound.onPlay(listener);
    }

    /** Called to have the sounds' files read again. */
    public void onReloadSounds(Runnable listener) {
        this.sound.onReload(listener);
    }

    /** Called with whether the Sound row shows, as it comes and goes. */
    public void onWatchSounds(Consumer<Boolean> listener) {
        this.sound.onWatch(listener);
    }

    /** Called when Esc leaves a field, so the board's keys work again. */
    public void onReleaseFocus(Runnable listener) {
        this.shortcuts.onReleaseFocus(listener);
    }

    /** Whether one of this panel's fields, or a list it opened, has the keyboard focus. */
    public boolean holdsFocus() {
        Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        return (owner != null && SwingUtilities.isDescendingFrom(owner, this)) || this.spawn.holdsFocus()
                || this.selected.holdsFocus() || this.sound.holdsFocus();
    }

    public boolean isCellGridOn() {
        return this.board.isCellGridOn();
    }

    /** Reads the installed level again: its paths are the ones the path picker offers. */
    public void refresh() {
        this.spawn.refresh();
    }

    public void showMessage(String message) {
        this.board.showMessage(message);
    }

    @Override
    public void showPointerCell(int cellX, int cellY) {
        this.board.showPointerCell(cellX, cellY);
    }

    @Override
    public void clearPointerCell() {
        this.board.clearPointerCell();
    }

    @Override
    public void showClickedCell(int cellX, int cellY) {
        this.board.showClickedCell(cellX, cellY);
    }

    /** The game's live speed; 0 while paused. */
    public void showTicksPerSecond(int ticksPerSecond) {
        this.speed.showTicksPerSecond(ticksPerSecond);
    }

    /** Animates the wave preview on the render pulse, and shows what the game loop has done since the last one. */
    public void doTick(int gameTime) {
        this.spawn.doTick(gameTime);
        this.selected.refresh();
        this.sound.refresh();
        if (this.dev != null) {
            this.board.showReport(this.dev.report());
        }
    }

    /**
     * Runs the control bound to {@code stroke}, if any. Only while the panel shows, so a hidden
     * panel takes no keys.
     *
     * @return whether a control ran
     */
    public boolean runShortcut(KeyStroke stroke) {
        return this.isShowing() && this.shortcuts.run(stroke);
    }

    /**
     * Shows every control's Alt chip while {@code revealed}, drawn over the controls so nothing moves; hidden, the
     * Enter chip comes back on the button of a focused field.
     */
    public void revealChips(boolean revealed) {
        this.shortcuts.reveal(revealed);
    }

    /** Hiding the row under its open list takes the list down too, by giving the keys back to the board. */
    private void showSoundRow(boolean shown) {
        if (!shown && this.sound.holdsFocus()) {
            this.shortcuts.releaseFocus();
        }
        this.soundCaption.setVisible(shown);
        this.sound.component().setVisible(shown);
        this.onHeightChange.run();
    }

    /**
     * One row of the panel: a muted caption naming the section, then its controls.
     *
     * @return the caption
     */
    private JLabel section(int y, String caption, JComponent content) {
        JLabel title = DevParts.label(caption);
        title.setForeground(DevParts.MUTED);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(y == 0 ? 0 : ROW_GAP, 2, 0, DevParts.CONTROL_GAP - 4);
        add(title, c);
        c = new GridBagConstraints();
        c.gridx = 1;
        c.gridy = y;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(y == 0 ? 0 : ROW_GAP, 0, 0, 0);
        add(content, c);
        return title;
    }
}
