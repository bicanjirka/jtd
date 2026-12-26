package td.ui.hud;

import td.ui.control.ControlFace;
import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.ui.control.HudToggleButton;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.Point;
import java.io.Serial;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * The narrow bar of icons at the left edge of a game. At the top what the player does about the game as a whole: the
 * settings with the ways out of the level, the last wave again, the sound. At the foot the developer's two panels, while
 * they are to be there. The buttons only report.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class SideBar extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    static final int WIDTH = 44;
    private static final int GAP = 4;
    private static final Dimension BUTTON = new Dimension(WIDTH - 2 * GAP, 34);

    private final HudButton menu = button(GameKey.CANCEL, SideIcons::paintMenu);
    private final HudButton restart = button(GameKey.RESTART, SideIcons::paintRestart);
    private final HudButton sound = button(GameKey.SOUND, SideIcons::paintSound);
    private final HudToggleButton waves = tab(SideIcons::paintRounds);
    private final HudToggleButton dev = tab(SideIcons::paintWrench);
    private final JPanel foot = column(this.waves, this.dev);
    private transient Runnable onMenu = () -> {
    };
    private transient Runnable onRestart = () -> {
    };
    private transient Runnable onMute = () -> {
    };
    private transient OptionalInt restartWave = OptionalInt.empty();
    private boolean muted = false;

    SideBar() {
        super(new BorderLayout());
        this.setBackground(Hud.BACKGROUND);
        this.setPreferredSize(new Dimension(WIDTH, 0));
        this.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Hud.BORDER_DISABLED));
        this.add(column(this.menu, this.restart, this.sound), BorderLayout.NORTH);
        this.add(this.foot, BorderLayout.SOUTH);
        this.restart.setEnabled(false);
        this.foot.setVisible(false);
        this.menu.addActionListener(_ -> this.onMenu.run());
        this.restart.addActionListener(_ -> this.onRestart.run());
        this.sound.addActionListener(_ -> this.onMute.run());
    }

    private static HudButton button(GameKey key, Consumer<Graphics2D> icon) {
        HudButton button = new HudButton("");
        button.setFace(ControlFace.button().withChip(key.chip()));
        SideIcons.put(button, button.face(), icon);
        return button;
    }

    private static HudToggleButton tab(Consumer<Graphics2D> icon) {
        HudToggleButton button = new HudToggleButton();
        SideIcons.put(button, button.face(), icon);
        return button;
    }

    private static JPanel column(AbstractButton... buttons) {
        JPanel column = new JPanel(new FlowLayout(FlowLayout.LEFT, GAP, GAP));
        column.setOpaque(false);
        for (Component button : buttons) {
            button.setPreferredSize(BUTTON);
            column.add(button);
        }
        column.setPreferredSize(new Dimension(WIDTH, GAP + buttons.length * (BUTTON.height + GAP)));
        return column;
    }

    /** Where the menu opens: beside the bar, below the header. */
    PopupPanel.Spot menuSpot() {
        return new PopupPanel.Spot(this.menu, new Point(WIDTH, PanelHeader.STRIP_HEIGHT));
    }

    /** Called when the menu is to open, or to close. */
    void onMenu(Runnable listener) {
        this.onMenu = listener;
    }

    public void onRestart(Runnable listener) {
        this.onRestart = listener;
    }

    public void onMute(Runnable listener) {
        this.onMute = listener;
    }

    /** What the developer's icons do. */
    void onIcons(Runnable toggleDevPanel, Runnable toggleWavePanel) {
        this.dev.addActionListener(_ -> toggleDevPanel.run());
        this.waves.addActionListener(_ -> toggleWavePanel.run());
    }

    /** The wave the restart button puts back, or none: it goes dim until a wave has been sent. */
    public void setRestartWave(OptionalInt wave) {
        this.restartWave = wave;
        this.restart.setEnabled(wave.isPresent());
    }

    public void showMuted(boolean off) {
        this.muted = off;
        SideIcons.put(this.sound, this.sound.face(), off ? SideIcons::paintSoundOff : SideIcons::paintSound);
    }

    /** Once a level is over its results have the key that opens the settings in play, so the button shows none. */
    void setLevelEnded(boolean ended) {
        this.menu.setFace(ControlFace.button().withChip(ended ? "" : GameKey.CANCEL.chip()));
        SideIcons.put(this.menu, this.menu.face(), SideIcons::paintMenu);
    }

    /** Whether the developer's icons are there. */
    void showDev(boolean on) {
        this.foot.setVisible(on);
    }

    /** Which of the developer's panels is open. */
    void showOpen(boolean devOpen, boolean wavesOpen) {
        this.dev.setSelected(devOpen);
        this.waves.setSelected(wavesOpen);
    }

    void setVoice(Color voice) {
        List.of(this.dev, this.waves).forEach(tab -> tab.setFace(ControlFace.button().withSelectedColor(voice)));
    }

    /** @param menuOpen whether the menu is open: its button then needs no word on what it opens */
    void setTooltips(TooltipLayer tooltips, BooleanSupplier menuOpen) {
        tooltips.watchButton(this.menu, () -> menuOpen.getAsBoolean() ? Optional.empty()
                : Optional.of(NamedTooltip.of("Menu", "The settings, and the ways out of this level.")));
        tooltips.watchButton(this.restart, () -> Optional.of(this.restartWave.stream()
                .mapToObj(wave -> NamedTooltip.of("Restart wave " + wave, "Back to how it was sent.")).findFirst()
                .orElseGet(() -> NamedTooltip.of("Restart wave", "Puts a wave back as it was sent, once one has been sent."))));
        tooltips.watchButton(this.sound, () -> Optional.of(NamedTooltip.of(this.muted ? "Sound on" : "Mute",
                "The volumes are in the menu.")));
        tooltips.watchButton(this.dev, () -> Optional.of(NamedTooltip.of("Dev panel", "Ctrl+Shift+D opens and closes it.")));
        tooltips.watchButton(this.waves, () -> Optional.of(NamedTooltip.of("Wave panel", "Ctrl+Shift+W opens and closes it.")));
    }
}
