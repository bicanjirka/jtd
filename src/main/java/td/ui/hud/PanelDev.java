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
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import java.awt.BorderLayout;
import java.awt.Insets;
import java.io.Serial;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The developer's panel (Ctrl+Shift+D) for playtesting: set the economy, spawn any wave script,
 * dial the game speed by ticks per second, push the selected tower or enemy about,
 * show the cell grid and try the sounds. Its sections stand one under another, each a component of its own, and scroll
 * where the window is lower than they are; the Sound section, the tallest, is folded away until asked for. Board changes go to
 * {@link DevControls}; changes to the level's lifecycle, and the sounds, go up through the {@code onX} setters.
 * <p>
 * Every control has an Alt shortcut ({@link DevShortcuts}), which {@link #runShortcut} runs for the frame; holding
 * Alt shows each one's chip ({@link #revealChips}).
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class PanelDev extends JPanel implements CellReadout {

    @Serial
    private static final long serialVersionUID = 1L;

    private final DevShortcuts shortcuts = new DevShortcuts();
    private final LiveControls live = new LiveControls();
    private final DevEconomySection economy;
    private final DevLevelSection level;
    private final DevSpeedSection speed;
    private final DevSpawnSection spawn;
    private final DevSelectedSection selected;
    private final DevBoardSection board;
    private final DevNumbersSection numbers;
    private final DevSoundSection sound;
    private final DevStatusSection status;
    private final SectionColumn sections;
    private final JComponent sounds;

    private DevControls dev;

    public PanelDev() {
        super(new BorderLayout());
        setBackground(Hud.BACKGROUND);
        setBorder(HudControls.panelBorder("Dev"));

        Supplier<DevControls> controls = () -> this.dev;
        Consumer<String> says = this::showMessage;
        this.economy = new DevEconomySection(controls, this.shortcuts, this.live, says);
        this.level = new DevLevelSection(controls, this.shortcuts, this.live, says);
        this.speed = new DevSpeedSection(this.shortcuts);
        this.spawn = new DevSpawnSection(controls, this.shortcuts, this.live, says);
        this.selected = new DevSelectedSection(controls, this.shortcuts, this.live, says);
        this.board = new DevBoardSection(this.shortcuts);
        this.numbers = new DevNumbersSection(this.shortcuts, says);
        this.status = new DevStatusSection(this.shortcuts, this::showSounds);
        this.sound = new DevSoundSection(this.shortcuts, says, this.status::showSounds);
        Insets frame = this.getInsets();
        this.sections = new SectionColumn(SideColumn.PANEL_WIDTH - frame.left - frame.right - 2 * PanelParts.MARGIN);
        this.sections.add("Economy", this.economy.component());
        this.sections.add("Level", this.level.component());
        this.sections.add("Speed", this.speed.component());
        this.sections.add("Spawn", this.spawn.component());
        this.sections.add("Selected", this.selected.selectedName(), this.selected.component());
        this.sections.add("Board", this.board.component());
        this.sections.add("Damage numbers", this.numbers.component());
        this.sounds = this.sections.add("Sound", this.sound.component());
        this.sounds.setVisible(false);
        this.add(this.sections.component(), BorderLayout.CENTER);
        this.add(this.status.component(), BorderLayout.SOUTH);

        this.refresh();
    }

    /** The layer every tooltip of the panel opens on. */
    public void setTooltips(TooltipLayer tooltips) {
        this.spawn.setTooltips(tooltips);
        this.selected.setTooltips(tooltips);
        this.status.setTooltips(tooltips);
    }

    public void setGameWorld(GameWorld world, DevControls dev) {
        this.dev = dev;
        this.spawn.setGameWorld(world);
        this.refresh();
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

    /** Called as the cell grid is switched on or off. */
    public void onCellGrid(Runnable listener) {
        this.board.onCellGrid(listener);
    }

    /** Called with text for the info pane: the help, or a wave script's whole problem. */
    public void onInfoText(Consumer<String> listener) {
        this.status.onInfoText(listener);
        this.spawn.onInfoText(listener);
        this.numbers.onInfoText(listener);
    }

    /** Called with the damage numbers' tuning the Damage numbers' knobs are set to; it lasts the run only. */
    public void onNumbersTuning(Consumer<DamageNumberTuning> listener) {
        this.numbers.onTuning(listener);
    }

    /**
     * What the Sound section offers and shows.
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

    /** Called with whether the Sound section shows, as it comes and goes. */
    public void onWatchSounds(Consumer<Boolean> listener) {
        this.sound.onWatch(listener);
    }

    /** Called when Esc leaves a field, so the board's keys work again. */
    public void onReleaseFocus(Runnable listener) {
        this.shortcuts.onReleaseFocus(listener);
    }

    /** Whether one of this panel's fields, or a list it opened, has the keyboard focus. */
    public boolean holdsFocus() {
        return PanelWaves.holdsFocus(this) || this.spawn.holdsFocus()
                || this.selected.holdsFocus() || this.sound.holdsFocus();
    }

    public boolean isCellGridOn() {
        return this.board.isCellGridOn();
    }

    /** Reads the installed level again, whose paths are the ones the path picker offers, and how the game stands. */
    public void refresh() {
        this.spawn.refresh();
        this.showState();
    }

    private void showState() {
        if (this.dev != null) {
            this.live.refresh();
            this.status.showReport(this.dev.report());
        }
    }

    public void showMessage(String message) {
        this.status.showMessage(message);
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
        this.showState();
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

    /** Hiding the section under its open list takes the list down too, by giving the keys back to the board. */
    private void showSounds(boolean shown) {
        if (!shown && this.sound.holdsFocus()) {
            this.shortcuts.releaseFocus();
        }
        this.sections.show(this.sounds, shown);
    }
}
