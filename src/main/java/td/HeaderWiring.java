package td;

import td.ui.board.BoardRenderer;
import td.ui.hud.PanelHeader;
import td.ui.hud.SoundSwitches;
import td.ui.hud.ViewSwitches;
import td.util.ThreadConfined;
import td.util.TickSpeed;

/**
 * What the header's buttons and switches do: the pace, the way out of a level, what the board shows and how the game
 * sounds. A switch starts at what the player chose last and keeps what they choose next.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class HeaderWiring {

    /**
     * Wires {@code header} for as long as the window lives.
     *
     * @param toMenu       asks for the way back to the menu
     * @param restartWave  asks for the last wave sent to be put back
     * @param releaseFocus gives the keys back to the board
     */
    HeaderWiring(PanelHeader header, TransportControl transport, BoardRenderer board, GameSound sound,
            PlayerSettings settings, Runnable toMenu, Runnable restartWave, Runnable releaseFocus) {
        header.onPause(transport::pausePressed);
        header.onPlay(() -> transport.playAt(TickSpeed.NORMAL));
        header.onFast(() -> transport.playAt(TickSpeed.FAST));
        header.onSuperFast(() -> transport.playAt(TickSpeed.SUPER_FAST));
        header.onMenu(toMenu);
        header.onRestart(restartWave);
        wireViews(header.switches(), board, settings);
        wireSound(header.switches().sound(), sound, releaseFocus);
    }

    private static void wireViews(ViewSwitches switches, BoardRenderer board, PlayerSettings settings) {
        switches.damageNumbers().onChoice(mode -> {
            board.damageNumbers().setMode(mode);
            settings.keep(PlayerSettings.DAMAGE_NUMBERS, mode.word());
        });
        switches.damageNumbers().restore(settings.kept(PlayerSettings.DAMAGE_NUMBERS));
        switches.boardReadouts().onChoice(readouts -> {
            board.setReadouts(readouts);
            settings.keep(PlayerSettings.BOARD_READOUTS, readouts.word());
        });
        switches.boardReadouts().restore(settings.kept(PlayerSettings.BOARD_READOUTS));
    }

    private static void wireSound(SoundSwitches switches, GameSound sound, Runnable releaseFocus) {
        switches.onMute(sound::toggleMuted);
        switches.onMusicVolume(sound::setMusicVolume);
        switches.onEffectsVolume(sound::setEffectsVolume);
        switches.onVolumeSettled(sound::keepChoice);
        switches.onReleaseFocus(releaseFocus);
        switches.showVolumes(sound.musicVolume(), sound.effectsVolume());
        sound.onMuted(switches::showMuted);
    }
}
