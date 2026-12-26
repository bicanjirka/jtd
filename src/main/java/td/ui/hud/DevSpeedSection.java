package td.ui.hud;

import td.ui.control.HudButton;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

import java.awt.event.KeyEvent;
import java.util.function.IntConsumer;

import static td.ui.hud.DevShortcuts.alt;
import static td.ui.hud.DevShortcuts.altShift;
import static td.ui.hud.PanelParts.button;
import static td.ui.hud.PanelParts.label;
import static td.ui.hud.PanelParts.row;

/** The dev panel's Speed section: one tick at a time, and the game's speed dialled by ticks per second. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevSpeedSection {

    private final JLabel speed = label("");
    private final JComponent component;

    private Runnable onStep = () -> {
    };
    private IntConsumer onNudgeSpeed = _ -> {
    };

    DevSpeedSection(DevShortcuts shortcuts) {
        HudButton step = button("Step", () -> this.onStep.run());
        HudButton slowerByFive = button("-5", () -> this.onNudgeSpeed.accept(-5));
        HudButton slower = button("-1", () -> this.onNudgeSpeed.accept(-1));
        HudButton faster = button("+1", () -> this.onNudgeSpeed.accept(1));
        HudButton fasterByFive = button("+5", () -> this.onNudgeSpeed.accept(5));
        // Sized for the widest rate, so the buttons after it stay put as the digits change.
        this.speed.setText("0000 ticks/s");
        this.speed.setPreferredSize(this.speed.getPreferredSize());
        this.speed.setMaximumSize(this.speed.getPreferredSize());
        this.speed.setHorizontalAlignment(SwingConstants.CENTER);
        this.component = row(step, slowerByFive, slower, this.speed, faster, fasterByFive);

        shortcuts.bind("Speed", alt(KeyEvent.VK_T), "step one tick", step);
        shortcuts.bind("Speed", altShift(KeyEvent.VK_COMMA), "5 ticks/s slower", slowerByFive);
        shortcuts.bind("Speed", alt(KeyEvent.VK_COMMA), "1 tick/s slower", slower);
        shortcuts.bind("Speed", alt(KeyEvent.VK_PERIOD), "1 tick/s faster", faster);
        shortcuts.bind("Speed", altShift(KeyEvent.VK_PERIOD), "5 ticks/s faster", fasterByFive);
    }

    JComponent component() {
        return this.component;
    }

    void onStep(Runnable listener) {
        this.onStep = listener;
    }

    /** Called with how many ticks per second faster the game should run; negative slows it. */
    void onNudgeSpeed(IntConsumer listener) {
        this.onNudgeSpeed = listener;
    }

    /** The game's live speed; 0 while paused. */
    void showTicksPerSecond(int ticksPerSecond) {
        this.speed.setText(ticksPerSecond + " ticks/s");
    }
}
