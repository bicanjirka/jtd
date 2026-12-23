package td.ui.hud;

import td.ui.control.ControlFace;
import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.ui.control.HudSlider;
import td.ui.control.HudToggleButton;
import td.ui.control.KeyBinder;
import td.ui.paint.Hud;
import td.ui.render.SheetTooltip;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.JLabel;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.util.List;
import java.util.Optional;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * What the player sets of the sound: a header button that says whether it is off, and under it, once opened, the mute
 * and the volumes of the music and of everything else. It reports what is pressed and moved and shows what it is told;
 * whether the sound is off is the owner's to know.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class SoundSwitches {

    private static final String SOUND = "Sound";
    private static final String SOUND_OFF = "Sound Off";
    private static final int LEAST = 0;
    private static final int MOST = 100;
    private static final int GAP = 8;

    private final HudButton button = new HudButton(SOUND_OFF);
    private final SoundPanel panel = new SoundPanel(this.button);
    private final HudToggleButton mute = new HudToggleButton();
    private final Volume music = new Volume("Music");
    private final Volume effects = new Volume("Effects");

    private Runnable onMute = () -> {
    };
    private Runnable closeTooltips = () -> {
    };

    /** A volume and its name. */
    private record Volume(JLabel caption, HudSlider slider) {

        private Volume(String name) {
            this(new JLabel(name), new HudSlider(LEAST, MOST));
            this.caption.setFont(Hud.LABEL_FONT);
            this.slider.setBackground(Hud.RAISED);
        }

        /** Dimmed, not disabled: it can be set while the sound is off. */
        private void setDimmed(boolean dimmed) {
            this.caption.setForeground(dimmed ? Hud.TEXT_DISABLED : Hud.FOREGROUND);
            this.slider.setDimmed(dimmed);
        }
    }

    SoundSwitches() {
        // Held at its widest text, so the row never moves as the sound goes off.
        Dimension size = this.button.getPreferredSize();
        this.button.setPreferredSize(size);
        this.button.setMinimumSize(size);
        this.button.setText(SOUND);
        this.button.addActionListener(_ -> this.toggle());
        this.mute.setText("Mute");
        this.mute.setFace(ControlFace.button().withChip(GameKey.SOUND.chip()));
        this.mute.addActionListener(_ -> this.onMute.run());
        // The game's own keys rest while the panel has the focus, but the one its chip names works there too.
        KeyBinder.bind(this.panel, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, GameKey.SOUND, () -> this.onMute.run());
        this.layOut();
    }

    private void toggle() {
        this.closeTooltips.run();
        this.panel.toggle();
    }

    private void layOut() {
        GridBagConstraints at = new GridBagConstraints();
        at.anchor = GridBagConstraints.WEST;
        at.gridwidth = 2;
        this.panel.add(this.mute, at);
        at.gridwidth = 1;
        at.gridy = 1;
        for (Volume volume : List.of(this.music, this.effects)) {
            at.insets = new Insets(GAP / 2, 0, 0, GAP / 2);
            this.panel.add(volume.caption(), at);
            at.insets = new Insets(GAP / 2, 0, 0, 0);
            this.panel.add(volume.slider(), at);
            at.gridy++;
        }
    }

    /** The button's hover is {@code tooltip}, but for while the panel is open: it would lie over the panel. */
    void watch(TooltipLayer tooltips, Supplier<Optional<SheetTooltip>> tooltip) {
        this.closeTooltips = tooltips::closeAll;
        tooltips.watchButton(this.button, () -> this.isOpen() ? Optional.empty() : tooltip.get());
    }

    HudButton button() {
        return this.button;
    }

    /** Whether the panel is open, and so has the keys. */
    public boolean isOpen() {
        return this.panel.isOpen();
    }

    /** Called when the player asks for the sound to go off, or to come back. */
    public void onMute(Runnable listener) {
        this.onMute = listener;
    }

    /** Called with each new volume of the music, those on the way of a drag included. */
    public void onMusicVolume(IntConsumer listener) {
        this.music.slider().onMove(listener);
    }

    /** Called with each new volume of everything but the music, those on the way of a drag included. */
    public void onEffectsVolume(IntConsumer listener) {
        this.effects.slider().onMove(listener);
    }

    /** Called once a volume is let go of: for what is not worth doing on the way. */
    public void onVolumeSettled(Runnable listener) {
        this.music.slider().onSettle(_ -> listener.run());
        this.effects.slider().onSettle(_ -> listener.run());
    }

    /** Called when the panel closes and gives the keys back, so the board's keys work again. */
    public void onReleaseFocus(Runnable listener) {
        this.panel.onReleaseFocus(listener);
    }

    public void showMuted(boolean muted) {
        this.button.setText(muted ? SOUND_OFF : SOUND);
        this.mute.setSelected(muted);
        this.music.setDimmed(muted);
        this.effects.setDimmed(muted);
    }

    public void showVolumes(int musicVolume, int effectsVolume) {
        this.music.slider().setValue(musicVolume);
        this.effects.slider().setValue(effectsVolume);
    }

    /** The loaded level's colour, on what is lit. */
    void setVoice(Color voice) {
        this.mute.setFace(this.mute.face().withSelectedColor(voice));
        this.music.slider().setAccent(voice);
        this.effects.slider().setAccent(voice);
    }
}
