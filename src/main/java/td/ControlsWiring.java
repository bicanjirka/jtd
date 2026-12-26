package td;

import td.ui.board.BoardRenderer;
import td.ui.hud.PanelHeader;
import td.ui.hud.SettingsPanel;
import td.ui.hud.SoundSwitches;
import td.util.ThreadConfined;
import td.util.TickSpeed;

/**
 * What the header's buttons and the settings do: the pace, the way out of a level, what the board shows and how the game
 * sounds. A setting starts at what the player chose last and keeps what they choose next.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class ControlsWiring {

    /**
     * Wires {@code header} and {@code panel} for as long as the window lives.
     *
     * @param toMenu       asks for the way back to the menu
     * @param restartWave  asks for the last wave sent to be put back
     * @param releaseFocus gives the keys back to the board
     */
    ControlsWiring(PanelHeader header, SettingsPanel panel, TransportControl transport, BoardRenderer board,
            GameSound sound, PlayerSettings settings, Runnable toMenu, Runnable restartWave, Runnable releaseFocus) {
        header.onPause(transport::pausePressed);
        header.onPlay(() -> transport.playAt(TickSpeed.NORMAL));
        header.onFast(() -> transport.playAt(TickSpeed.FAST));
        header.onSuperFast(() -> transport.playAt(TickSpeed.SUPER_FAST));
        header.onMenu(toMenu);
        header.onRestart(restartWave);
        wireViews(panel, board, settings);
        wireSound(panel.sound(), sound);
        panel.onReleaseFocus(releaseFocus);
    }

    private static void wireViews(SettingsPanel panel, BoardRenderer board, PlayerSettings settings) {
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

    private static void wireSound(SoundSwitches switches, GameSound sound) {
        switches.onMute(sound::toggleMuted);
        switches.onMusicVolume(sound::setMusicVolume);
        switches.onEffectsVolume(sound::setEffectsVolume);
        switches.onVolumeSettled(sound::keepChoice);
        switches.showVolumes(sound.musicVolume(), sound.effectsVolume());
        sound.onMuted(switches::showMuted);
    }
}
