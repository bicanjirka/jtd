package td.ui.hud;

import td.ui.control.HudSlider;
import td.ui.control.HudSwitch;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.JLabel;

import java.awt.Color;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * What the player sets of the sound: whether there is any, and the volumes of the music and of everything else. It
 * reports what is pressed and moved and shows what it is told; whether the sound is off is the owner's to know.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class SoundSwitches {

    private static final int LEAST = 0;
    private static final int MOST = 100;

    private final HudSwitch heard = new HudSwitch("Sound");
    private final Volume music = new Volume("Music");
    private final Volume effects = new Volume("Effects");

    private Runnable onMute = () -> {
    };

    /** A volume and its name. */
    record Volume(JLabel caption, HudSlider slider) {

        private Volume(String name) {
            this(PanelParts.label(name), new HudSlider(LEAST, MOST));
            this.slider.setBackground(Hud.RAISED);
        }

        /** Dimmed, not disabled: it can be set while the sound is off. */
        private void setDimmed(boolean dimmed) {
            this.caption.setForeground(dimmed ? Hud.TEXT_DISABLED : Hud.FOREGROUND);
            this.slider.setDimmed(dimmed);
        }
    }

    SoundSwitches() {
        this.heard.setBackground(Hud.RAISED);
        this.heard.setSelected(true);
        this.heard.addActionListener(_ -> this.onMute.run());
    }

    /** The switch that is on while the game is heard. */
    JComponent heard() {
        return this.heard;
    }

    List<Volume> volumes() {
        return List.of(this.music, this.effects);
    }

    /** Called when the player asks for the sound to go off, or to come back. */
    public void onMute(Runnable listener) {
        this.onMute = listener;
    }

    /** What the switch and its key do. */
    void toggle() {
        this.onMute.run();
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

    public void showMuted(boolean muted) {
        this.heard.setSelected(!muted);
        this.music.setDimmed(muted);
        this.effects.setDimmed(muted);
    }

    public void showVolumes(int musicVolume, int effectsVolume) {
        this.music.slider().setValue(musicVolume);
        this.effects.slider().setValue(effectsVolume);
    }

    /** The loaded level's colour, on what is lit. */
    void setVoice(Color voice) {
        this.heard.setAccent(voice);
        this.music.slider().setAccent(voice);
        this.effects.slider().setAccent(voice);
    }
}
