package td.ui.hud;

import td.ui.control.ControlFace;
import td.ui.control.ControlFace.Emphasis;
import td.ui.control.GameKey;
import td.ui.control.HudToggleButton;
import td.ui.paint.Hud;
import td.ui.render.SheetTooltip;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.util.TickSpeed;

import javax.swing.JPanel;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.io.Serial;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The buttons that pace the game: pause, and a radio of the speeds. While a round waits, the first one sends it instead. A click
 * only reports, so what it does and which speed is selected stay with the owner.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class SpeedButtons extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int GAP = 6;
    private static final Dimension BUTTON = new Dimension(90, 28);
    private static final String PAUSE = "❚❚";
    private static final String SEND = "Send";
    private static final Font SEND_FONT = Hud.font(Font.BOLD, Hud.BODY);

    private final HudToggleButton pause = button(PAUSE, GameKey.PAUSE);
    private final HudToggleButton play = button("▶", GameKey.PLAY);
    private final HudToggleButton fast = button("▶▶", GameKey.FAST);
    private final HudToggleButton superFast = button("▶▶▶", GameKey.SUPER_FAST);

    private TickSpeed speed = TickSpeed.NORMAL;
    /** The last speed shown that was no pause: what a round sent now is played at. */
    private TickSpeed playSpeed = TickSpeed.NORMAL;
    private transient OptionalInt waiting = OptionalInt.empty();
    private transient Optional<RoundPopup> roundPopup = Optional.empty();
    private transient Runnable onPlay = () -> {
    };
    private transient Runnable onPause = () -> {
    };
    private transient Runnable onFast = () -> {
    };
    private transient Runnable onSuperFast = () -> {
    };

    SpeedButtons() {
        this.setLayout(new GridLayout(1, 0, GAP, 0));
        this.setOpaque(false);
        for (HudToggleButton button : this.all()) {
            button.setPreferredSize(BUTTON);
            this.add(button);
        }
        this.play.addActionListener(_ -> this.pressed(this.onPlay));
        this.pause.addActionListener(_ -> this.pressed(this.onPause));
        this.fast.addActionListener(_ -> this.pressed(this.onFast));
        this.superFast.addActionListener(_ -> this.pressed(this.onSuperFast));
    }

    private static HudToggleButton button(String glyph, GameKey key) {
        HudToggleButton button = new HudToggleButton();
        button.setText(glyph);
        button.setFont(Hud.GLYPH_FONT);
        button.setFace(ControlFace.button().withChip(key.chip()));
        return button;
    }

    private List<HudToggleButton> all() {
        return List.of(this.pause, this.play, this.fast, this.superFast);
    }

    /** A click toggles its button by itself; what is shown goes by the speed, whatever the click did. */
    private void pressed(Runnable action) {
        action.run();
        this.refresh();
    }

    /** Each button's hover says what it does, but Send's gives way to the popup of the round while that opens. */
    void setTooltips(TooltipLayer tooltips) {
        tooltips.watchButton(this.pause, () -> {
            if (this.waiting.isEmpty()) {
                return tooltip("Pause", "Pauses the game, and plays on at the last speed.");
            }
            return this.roundPopup.filter(RoundPopup::isPanelCovered).isPresent() ? Optional.empty()
                    : tooltip(SEND, "Sends the next round, at the speed that is underlined.");
        });
        tooltips.watchButton(this.play, () -> tooltip("Play", "Normal speed. Sends the next round if it is waiting."));
        tooltips.watchButton(this.fast, () -> tooltip("Fast", "Fast speed. Sends the next round if it is waiting."));
        tooltips.watchButton(this.superFast, () -> tooltip("Super fast",
                "The fastest speed. Sends the next round if it is waiting."));
    }

    private static Optional<SheetTooltip> tooltip(String name, String what) {
        return Optional.of(NamedTooltip.of(name, what));
    }

    /** Has {@code popup} open under Send while the panel of the next round is covered. */
    void setRoundPopup(RoundPopup popup) {
        this.roundPopup = Optional.of(popup);
        popup.watch(this.pause, _ -> this.waiting.isPresent() && popup.isPanelCovered()
                ? Optional.of(new RoundPopup.Spot(this.waiting.getAsInt(), new Rectangle(this.pause.getSize()))) : Optional.empty());
    }

    /** The loaded level's colour on the selected speed. */
    void setVoice(Color voice) {
        this.all().forEach(button -> button.setFace(button.face().withSelectedColor(voice)));
    }

    /** Which round, from 0, waits to be sent; empty while none does. */
    void showWaiting(OptionalInt round) {
        if (!round.equals(this.waiting)) {
            this.waiting = round;
            this.refresh();
        }
    }

    /** Shows {@code shown} on its button; on none for a rate between the presets, as the dev panel can dial. */
    public void showSpeed(TickSpeed shown) {
        this.speed = shown;
        if (!shown.isPaused()) {
            this.playSpeed = shown;
        }
        this.refresh();
    }

    /**
     * While a round waits, the first button sends it and stands out, and the speed it will be played at is marked; else the
     * speed shown is the selected one.
     */
    private void refresh() {
        boolean sends = this.waiting.isPresent();
        this.pause.setText(sends ? SEND : PAUSE);
        this.pause.setFont(sends ? SEND_FONT : Hud.GLYPH_FONT);
        this.pause.setFace(this.pause.face().withEmphasis(sends ? Emphasis.AWAITED : Emphasis.NONE));
        this.pause.setSelected(!sends && this.speed.isPaused());
        this.refresh(this.play, TickSpeed.NORMAL);
        this.refresh(this.fast, TickSpeed.FAST);
        this.refresh(this.superFast, TickSpeed.SUPER_FAST);
    }

    private void refresh(HudToggleButton button, TickSpeed preset) {
        boolean sends = this.waiting.isPresent();
        button.setSelected(!sends && this.speed.equals(preset));
        button.setFace(button.face().withEmphasis(sends && this.playSpeed.equals(preset) ? Emphasis.HELD : Emphasis.NONE));
    }

    /** Whether the speed is the player's to choose; if not, the buttons and their chips are dim. */
    public void setSpeedEnabled(boolean enabled) {
        this.all().forEach(button -> button.setEnabled(enabled));
    }

    public void onPlay(Runnable r) {
        this.onPlay = r;
    }

    public void onPause(Runnable r) {
        this.onPause = r;
    }

    public void onFast(Runnable r) {
        this.onFast = r;
    }

    public void onSuperFast(Runnable r) {
        this.onSuperFast = r;
    }
}
