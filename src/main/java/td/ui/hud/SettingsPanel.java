package td.ui.hud;

import td.ui.control.ControlFace;
import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.ui.control.HudSwitch;
import td.ui.control.KeyBinder;
import td.ui.number.DamageNumberMode;
import td.ui.paint.Hud;
import td.ui.render.BoardReadouts;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The panel of what the player sets, the sound and what the board shows beside the game itself, and in a level of the ways
 * out of it. A button opens it beside itself, over the board, and the game goes on, so each choice is seen as it is made.
 * It reports the choices; what one does stays with the owner.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class SettingsPanel {

    private static final String SETTINGS = "Settings";
    private static final int COLUMNS = 3;
    private static final int LINE_GAP = 8;
    private static final int SECTION_GAP = 16;
    private static final int COLUMN_GAP = 8;
    private static final Font TITLE_FONT = Hud.font(Font.BOLD, Hud.TITLE);

    private final PopupPanel popup = new PopupPanel();
    private final SoundSwitches sound = new SoundSwitches();
    private final ModeSwitch<DamageNumberMode> numbers = new ModeSwitch<>(
            List.of(DamageNumberMode.OFF, DamageNumberMode.AUTO, DamageNumberMode.ALL), DamageNumberMode.AUTO,
            SettingsPanel::numbersText, DamageNumberMode::named);
    private final ModeSwitch<BoardReadouts> readouts = new ModeSwitch<>(List.of(BoardReadouts.values()), BoardReadouts.ON,
            SettingsPanel::readoutsText, BoardReadouts::named);
    private final JLabel title = PanelParts.label(SETTINGS);
    private final HudSwitch dev = new HudSwitch("Developer tools");
    private final HudButton restartLevel = raised("Restart level");
    private final HudButton levelSelect = raised("Level select");
    /** What is there only in a level. */
    private final List<JComponent> levelLines = new ArrayList<>();
    private Runnable closeTooltips = () -> {
    };
    private Consumer<GameKey> onGameKey = _ -> {
    };
    private Runnable onRestartLevel = () -> {
    };
    private Runnable onLevelSelect = () -> {
    };
    private Consumer<Boolean> onDev = _ -> {
    };
    private boolean inLevel = false;
    private int lines = 0;

    SettingsPanel() {
        this.title.setFont(TITLE_FONT);
        this.line(0, this.title);
        this.section("Sound");
        this.line(LINE_GAP, this.sound.heard(), new KeyChip(GameKey.SOUND));
        this.sound.volumes().forEach(volume -> this.line(LINE_GAP, volume.caption(), volume.slider()));
        this.section("On the board");
        this.line(LINE_GAP, PanelParts.label("Damage numbers"), new KeyChip(GameKey.NUMBERS), this.numbers.component());
        this.line(LINE_GAP, PanelParts.label("Bars and gauges"), new KeyChip(GameKey.BOARD_READOUTS), this.readouts.component());
        this.levelLines.add(this.section("This level"));
        this.restartLevel.setFace(ControlFace.button().withChip(GameKey.RESTART_LEVEL.chip()));
        this.levelSelect.setFace(ControlFace.button().withChip(GameKey.MENU.chip()));
        JPanel ways = new JPanel(new GridLayout(1, 0, COLUMN_GAP, 0));
        ways.setOpaque(false);
        ways.add(this.restartLevel);
        ways.add(this.levelSelect);
        this.line(LINE_GAP, ways);
        this.levelLines.add(ways);
        this.dev.setBackground(Hud.RAISED);
        this.line(SECTION_GAP, this.dev);
        this.showLevel(Optional.empty());
        this.restartLevel.addActionListener(_ -> this.closeThen(this.onRestartLevel));
        this.levelSelect.addActionListener(_ -> this.closeThen(this.onLevelSelect));
        this.dev.addActionListener(_ -> this.onDev.accept(this.dev.isSelected()));
        this.onKeyInLevel(GameKey.RESTART_LEVEL, this.restartLevel::doClick);
        this.onKeyInLevel(GameKey.MENU, this.levelSelect::doClick);
        List.of(GameKey.PAUSE, GameKey.PLAY, GameKey.FAST, GameKey.SUPER_FAST)
                .forEach(key -> this.onKeyInLevel(key, () -> this.onGameKey.accept(key)));
        this.onKeyInLevel(GameKey.RESTART, () -> this.closeThen(() -> this.onGameKey.accept(GameKey.RESTART)));
        this.onKey(GameKey.SOUND, this.sound::toggle);
        this.onKey(GameKey.NUMBERS, this.numbers::cycle);
        this.onKey(GameKey.BOARD_READOUTS, this.readouts::cycle);
    }

    private static String numbersText(DamageNumberMode mode) {
        return switch (mode) {
            case OFF -> "Off";
            case AUTO -> "Auto";
            case ALL -> "All";
        };
    }

    private static String readoutsText(BoardReadouts mode) {
        return switch (mode) {
            case ON -> "On";
            case SELECTED_ONLY -> "Selected";
            case OFF -> "Off";
        };
    }

    private static HudButton raised(String text) {
        HudButton button = new HudButton(text);
        button.setBackground(Hud.RAISED);
        return button;
    }

    private JComponent section(String caption) {
        JComponent line = PanelParts.captionLine(caption, new JLabel());
        this.line(SECTION_GAP, line);
        return line;
    }

    /** Adds a line: the first part at the left, the last one at the right, taking the columns that are left. */
    private void line(int gap, JComponent... parts) {
        GridBagConstraints at = new GridBagConstraints();
        at.gridy = this.lines++;
        for (int i = 0; i < parts.length; i++) {
            boolean last = i == parts.length - 1;
            at.gridwidth = last ? COLUMNS - i : 1;
            at.weightx = last ? 1 : 0;
            at.fill = GridBagConstraints.HORIZONTAL;
            at.insets = new Insets(gap, i == 0 ? 0 : COLUMN_GAP, 0, 0);
            this.popup.add(parts[i], at);
        }
    }

    /** The board's keys rest while the panel has the focus, but one that a chip still in sight names works there too. */
    private void onKey(GameKey key, Runnable action) {
        KeyBinder.bind(this.popup, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, key, action);
    }

    private void onKeyInLevel(GameKey key, Runnable action) {
        this.onKey(key, () -> {
            if (this.inLevel) {
                action.run();
            }
        });
    }

    /** The damage numbers' switch. */
    public ModeSwitch<DamageNumberMode> damageNumbers() {
        return this.numbers;
    }

    /** The board readouts' switch. */
    public ModeSwitch<BoardReadouts> boardReadouts() {
        return this.readouts;
    }

    /** The sound's switch and volumes. */
    public SoundSwitches sound() {
        return this.sound;
    }

    /** Called with whether the developer's panels are to be there, as the player switches it. */
    public void onDev(Consumer<Boolean> listener) {
        this.onDev = listener;
    }

    /** Has the switch say whether the developer's panels are there. */
    public void showDev(boolean on) {
        this.dev.setSelected(on);
    }

    /** Whether it is open, and so has the keys. */
    public boolean isOpen() {
        return this.popup.isOpen();
    }

    /** What the button of {@code spot} does. */
    void toggle(PopupPanel.Spot spot) {
        this.closeTooltips.run();
        this.popup.toggle(spot);
    }

    /** The name of the level it is open in, with the ways out of it; none on the level select. */
    void showLevel(Optional<String> name) {
        this.title.setText(name.orElse(SETTINGS));
        this.inLevel = name.isPresent();
        this.levelLines.forEach(line -> line.setVisible(this.inLevel));
    }

    /** What the ways out of the level do, once the panel is out of the way of what they ask. */
    public void onLeave(Runnable restart, Runnable toLevelSelect) {
        this.onRestartLevel = restart;
        this.onLevelSelect = toLevelSelect;
    }

    /**
     * What a key of the header's and the bar's buttons does in a level: those stay in sight and the game goes on behind the
     * panel, so their keys work from there too.
     */
    public void onGameKey(Consumer<GameKey> listener) {
        this.onGameKey = listener;
    }

    private void closeThen(Runnable action) {
        this.popup.takeDown();
        action.run();
    }

    /** Called when it closes and gives the keys back, so the board's keys work again. */
    public void onReleaseFocus(Runnable listener) {
        this.popup.onReleaseFocus(listener);
    }

    /** The loaded level's colour, on what is lit. */
    void setVoice(Color voice) {
        this.dev.setAccent(voice);
        this.sound.setVoice(voice);
        this.numbers.setVoice(voice);
        this.readouts.setVoice(voice);
    }

    void setTooltips(TooltipLayer tooltips) {
        this.closeTooltips = tooltips::closeAll;
        tooltips.watchButton(this.dev, () -> Optional.of(NamedTooltip.of("Developer tools", List.of(
                "For making levels: the wave panel (Ctrl+Shift+W) and the dev panel (Ctrl+Shift+D) can be opened in a game.",
                "Towers sell for all they cost, and Z starts a round again without asking."))));
        this.numbers.buttons().forEach(button -> tooltips.watchButton(button, () -> Optional.of(NamedTooltip.of("Damage numbers",
                "Off, Auto or All. Auto shows fewer as the board fills; All shows every hit."))));
        this.readouts.buttons().forEach(button -> tooltips.watchButton(button, () -> Optional.of(NamedTooltip.of("Bars and gauges",
                "The signs at the enemies' feet and the gauges at the towers': on, the selected ones only, or off."))));
    }
}
