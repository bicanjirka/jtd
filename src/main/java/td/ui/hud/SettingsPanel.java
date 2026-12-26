package td.ui.hud;

import td.ui.control.GameKey;
import td.ui.control.KeyBinder;
import td.ui.number.DamageNumberMode;
import td.ui.paint.Hud;
import td.ui.render.BoardReadouts;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.JLabel;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.util.List;
import java.util.Optional;

/**
 * The panel of what the player sets: the sound, and what the board shows beside the game itself. A button opens it
 * beside itself, over the board, and the game goes on, so each choice is seen as it is made. It reports the choices; what
 * one does stays with the owner.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class SettingsPanel {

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
    private final JLabel title = PanelParts.label("Settings");
    private Runnable closeTooltips = () -> {
    };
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

    private void section(String caption) {
        this.line(SECTION_GAP, PanelParts.captionLine(caption, new JLabel()));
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

    /** The game's own keys rest while the panel has the focus, but the one a chip names works there too. */
    private void onKey(GameKey key, Runnable action) {
        KeyBinder.bind(this.popup, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, key, action);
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

    /** Whether it is open, and so has the keys. */
    public boolean isOpen() {
        return this.popup.isOpen();
    }

    /** What the button of {@code spot} does. */
    void toggle(PopupPanel.Spot spot) {
        this.closeTooltips.run();
        this.popup.toggle(spot);
    }

    /** Called when it closes and gives the keys back, so the board's keys work again. */
    public void onReleaseFocus(Runnable listener) {
        this.popup.onReleaseFocus(listener);
    }

    /** The loaded level's colour, on what is lit. */
    void setVoice(Color voice) {
        this.sound.setVoice(voice);
        this.numbers.setVoice(voice);
        this.readouts.setVoice(voice);
    }

    void setTooltips(TooltipLayer tooltips) {
        this.closeTooltips = tooltips::closeAll;
        this.numbers.buttons().forEach(button -> tooltips.watchButton(button, () -> Optional.of(NamedTooltip.of("Damage numbers",
                "Off, Auto or All. Auto shows fewer as the board fills; All shows every hit."))));
        this.readouts.buttons().forEach(button -> tooltips.watchButton(button, () -> Optional.of(NamedTooltip.of("Bars and gauges",
                "The signs at the enemies' feet and the gauges at the towers': on, the selected ones only, or off."))));
    }
}
