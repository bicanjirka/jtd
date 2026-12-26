package td.ui.hud;

import td.ui.control.ControlFace;
import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.ui.number.DamageNumberMode;
import td.ui.render.BoardReadouts;
import td.ui.render.SheetTooltip;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import java.awt.Color;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;

/**
 * The header's switches of what the player sees and hears beside the game itself, after the speed buttons: the damage
 * numbers, the board readouts and the sound. Each reports its choice; what a choice does stays with the owner.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class ViewSwitches {

    private final ModeSwitch<DamageNumberMode> numbers = new ModeSwitch<>(ControlFace.button().withChip(GameKey.NUMBERS.chip()),
            List.of(DamageNumberMode.AUTO, DamageNumberMode.ALL, DamageNumberMode.OFF), DamageNumberMode.AUTO,
            ViewSwitches::numbersText, DamageNumberMode::named);
    private final ModeSwitch<BoardReadouts> readouts = new ModeSwitch<>(ControlFace.button().withChip(GameKey.BOARD_READOUTS.chip()),
            List.of(BoardReadouts.values()), BoardReadouts.ON, ViewSwitches::readoutsText, BoardReadouts::named);
    private final SoundSwitches sound = new SoundSwitches();

    ViewSwitches() {
    }

    private static String numbersText(DamageNumberMode mode) {
        return switch (mode) {
            case OFF -> "Dmg Off";
            case AUTO -> "Dmg Auto";
            case ALL -> "Dmg All";
        };
    }

    private static String readoutsText(BoardReadouts mode) {
        return switch (mode) {
            case ON -> "Signs On";
            case SELECTED_ONLY -> "Signs Sel";
            case OFF -> "Signs Off";
        };
    }

    /** The damage numbers' switch. */
    public ModeSwitch<DamageNumberMode> damageNumbers() {
        return this.numbers;
    }

    /** The board readouts' switch. */
    public ModeSwitch<BoardReadouts> boardReadouts() {
        return this.readouts;
    }

    /** The sound's button, and what it opens. */
    public SoundSwitches sound() {
        return this.sound;
    }

    /** The buttons, in the order they stand. */
    List<HudButton> buttons() {
        return List.of(this.numbers.button(), this.readouts.button(), this.sound.button());
    }

    /** The loaded level's colour, for what shows a setting by being lit. */
    void setVoice(Color voice) {
        this.sound.setVoice(voice);
    }

    /** Each button's hover is a tooltip of what it switches, made by {@code tooltip} from a name and what it does. */
    void watch(TooltipLayer tooltips, BiFunction<String, String, Optional<SheetTooltip>> tooltip) {
        tooltips.watchButton(this.numbers.button(), () -> tooltip.apply("Damage numbers",
                "Off, Auto or All. Auto shows fewer as the board fills; All shows every hit."));
        tooltips.watchButton(this.readouts.button(), () -> tooltip.apply("Board readouts",
                "The signs at the enemies' feet and the gauges at the towers': on, the selected ones only, or off."));
        this.sound.watch(tooltips, () -> tooltip.apply("Sound",
                "Opens the mute and two volumes: the music's, and everything else's."));
    }
}
