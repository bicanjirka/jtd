package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.ui.board.BoardRenderer;
import td.ui.hud.GameScreen;
import td.ui.hud.PanelHeader;
import td.ui.hud.SettingsPanel;
import td.ui.hud.SideBar;
import td.ui.hud.SoundSwitches;
import td.ui.number.DamageNumberTuning;
import td.ui.number.TuningReading;
import td.util.ThreadConfined;
import td.util.TickSpeed;

/**
 * What the player's controls round the board do: the pace, the ways out of a level, what the board shows and how the game
 * sounds. A setting starts at what the player chose last and keeps what they choose next.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ControlsWiring {

    private static final Logger LOG = LoggerFactory.getLogger(ControlsWiring.class);
    /** The system property that sets the damage numbers' knobs for a run, to try others without a build. */
    private static final String NUMBERS = "jtd.numbers";

    /**
     * What the ways out of a level ask for; each asks the player first where it should.
     *
     * @param toMenu       the way back to the level select
     * @param restartWave  the last wave sent put back
     * @param restartLevel the level again from its first wave
     */
    record Ways(Runnable toMenu, Runnable restartWave, Runnable restartLevel) {
    }

    /**
     * Wires the header, the bar and the settings of {@code screen} for as long as the window lives.
     *
     * @param releaseFocus gives the keys back to the board
     */
    ControlsWiring(GameScreen screen, TransportControl transport, BoardRenderer board, GameSound sound,
            PlayerSettings settings, Ways ways, Runnable releaseFocus) {
        PanelHeader header = screen.header();
        header.onPause(transport::pausePressed);
        header.onPlay(() -> transport.playAt(TickSpeed.NORMAL));
        header.onFast(() -> transport.playAt(TickSpeed.FAST));
        header.onSuperFast(() -> transport.playAt(TickSpeed.SUPER_FAST));
        SettingsPanel panel = screen.settings();
        panel.onLeave(ways.restartLevel(), ways.toMenu());
        panel.onPause(transport::pausePressed);
        panel.onReleaseFocus(releaseFocus);
        SideBar bar = screen.bar();
        bar.onRestart(ways.restartWave());
        wireViews(panel, board, settings);
        wireSound(panel.sound(), bar, sound);
    }

    private static void wireViews(SettingsPanel panel, BoardRenderer board, PlayerSettings settings) {
        board.damageNumbers().setTuning(numbersOfThisRun());
        panel.damageNumbers().onChoice(mode -> {
            board.damageNumbers().setMode(mode);
            settings.keep(PlayerSettings.DAMAGE_NUMBERS, mode.word());
        });
        panel.damageNumbers().restore(settings.kept(PlayerSettings.DAMAGE_NUMBERS));
        panel.boardReadouts().onChoice(readouts -> {
            board.setReadouts(readouts);
            settings.keep(PlayerSettings.BOARD_READOUTS, readouts.word());
        });
        panel.boardReadouts().restore(settings.kept(PlayerSettings.BOARD_READOUTS));
    }

    private static DamageNumberTuning numbersOfThisRun() {
        DamageNumberTuning defaults = DamageNumberTuning.defaults();
        return switch (defaults.reading(System.getProperty(NUMBERS, ""))) {
            case TuningReading.Read read -> read.tuning();
            case TuningReading.Refused refused -> {
                LOG.warn("{} changes nothing: {}. Its knobs:\n{}", NUMBERS, refused.problem(), defaults.listing());
                yield defaults;
            }
        };
    }

    private static void wireSound(SoundSwitches switches, SideBar bar, GameSound sound) {
        switches.onMute(sound::toggleMuted);
        bar.onMute(sound::toggleMuted);
        switches.onMusicVolume(sound::setMusicVolume);
        switches.onEffectsVolume(sound::setEffectsVolume);
        switches.onVolumeSettled(sound::keepChoice);
        switches.showVolumes(sound.musicVolume(), sound.effectsVolume());
        sound.onMuted(muted -> {
            switches.showMuted(muted);
            bar.showMuted(muted);
        });
    }
}
