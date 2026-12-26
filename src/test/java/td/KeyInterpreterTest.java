package td;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import td.key.Key;
import td.key.Modifiers;
import td.key.Phase;
import td.key.Shortcut;
import td.tower.TowerFactory;
import td.util.TickSpeed;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class KeyInterpreterTest {

    private static final Modifiers BARE = new Modifiers(false, false, false);
    private static final KeyContext PLAYING = KeyContext.of(false, KeyContext.Level.PLAYING, false, false);
    private static final KeyContext PLACING = KeyContext.of(false, KeyContext.Level.PLAYING, false, true);
    private static final KeyContext ASKING_WHILE_PLACING = KeyContext.of(false, KeyContext.Level.PLAYING, true, true);

    private static final KeyInterpreter.DevKeys SHOWS = new KeyInterpreter.DevKeys(true, true);
    private static final KeyInterpreter.DevKeys HIDDEN = new KeyInterpreter.DevKeys(true, false);

    private static KeyContext at(KeyContext.Level level) {
        return KeyContext.of(false, level, false, false);
    }

    private static Map<Key, KeyCommand> everyKeyPressedIn(KeyContext context) {
        return Arrays.stream(Key.values())
                .collect(Collectors.toMap(Function.identity(), key -> KeyInterpreter.pressed(key, BARE, context)));
    }

    @Test
    void noGameKeyWorksBehindAnOpenQuestion() {
        Map<Key, KeyCommand> pressed = everyKeyPressedIn(ASKING_WHILE_PLACING);

        assertThat(pressed.values()).containsOnly(KeyCommand.Act.PASS);
    }

    @Test
    void aWonLevelTakesNoSpeedAndPauseBringsItsResultsWhileTheyAreStillToCome() {
        Map<Key, KeyCommand> ending = everyKeyPressedIn(at(KeyContext.Level.ENDING));
        Map<Key, KeyCommand> won = everyKeyPressedIn(at(KeyContext.Level.WON));

        assertThat(ending).containsEntry(Key.PAUSE, KeyCommand.Act.SKIP_ENDING);
        assertThat(won).containsEntry(Key.PAUSE, KeyCommand.Act.PASS);
        assertThat(List.of(ending, won)).allSatisfy(pressed -> assertThat(pressed)
                .containsEntry(Key.PLAY, KeyCommand.Act.PASS)
                .containsEntry(Key.FAST, KeyCommand.Act.PASS)
                .containsEntry(Key.SUPER_FAST, KeyCommand.Act.PASS));
    }

    @Test
    void aLostLevelIsPausedAndPlayedOnAsInPlay() {
        Map<Key, KeyCommand> lost = everyKeyPressedIn(at(KeyContext.Level.LOST));

        assertThat(lost).containsEntry(Key.PAUSE, KeyCommand.Act.PAUSE)
                .containsEntry(Key.PLAY, new KeyCommand.Play(TickSpeed.NORMAL))
                .containsEntry(Key.FAST, new KeyCommand.Play(TickSpeed.FAST))
                .containsEntry(Key.SUPER_FAST, new KeyCommand.Play(TickSpeed.SUPER_FAST));
    }

    @ParameterizedTest
    @EnumSource(names = {"ENDING", "WON", "LOST"})
    void onceTheLevelIsOverTheMenuTheRetryTheRestartAndTheViewKeysWorkAndNothingIsBoughtSoldOrPlaced(KeyContext.Level over) {
        Map<Key, KeyCommand> pressed = everyKeyPressedIn(at(over));
        KeyCommand tierKey = KeyInterpreter.typed('a', BARE, at(over));
        KeyCommand towerKey = KeyInterpreter.typed(TowerFactory.Type.values()[0].placementKey, BARE, at(over));

        assertThat(pressed).containsEntry(Key.MENU, KeyCommand.Act.RETURN_TO_MENU)
                .containsEntry(Key.RESTART, KeyCommand.Act.RESTART_WAVE)
                .containsEntry(Key.RESTART_LEVEL, KeyCommand.Act.RESTART_LEVEL)
                .containsEntry(Key.NUMBERS, KeyCommand.Act.CYCLE_DAMAGE_NUMBERS)
                .containsEntry(Key.BOARD_READOUTS, KeyCommand.Act.CYCLE_READOUTS)
                .containsEntry(Key.SELL, KeyCommand.Act.PASS);
        assertThat(tierKey).isEqualTo(KeyCommand.Act.PASS);
        assertThat(towerKey).isEqualTo(KeyCommand.Act.PASS);
    }

    @Test
    void aLevelInPlayIsNotRestartedByItsKey() {
        KeyCommand pressed = KeyInterpreter.pressed(Key.RESTART_LEVEL, BARE, PLAYING);

        assertThat(pressed).isEqualTo(KeyCommand.Act.PASS);
    }

    @Test
    void escapeLiftsOrBringsBackTheResultsOnceTheyCanHaveCome() {
        KeyCommand ending = KeyInterpreter.pressed(Key.CANCEL, BARE, at(KeyContext.Level.ENDING));
        KeyCommand won = KeyInterpreter.pressed(Key.CANCEL, BARE, at(KeyContext.Level.WON));
        KeyCommand lost = KeyInterpreter.pressed(Key.CANCEL, BARE, at(KeyContext.Level.LOST));

        assertThat(ending).isEqualTo(KeyCommand.Act.PASS);
        assertThat(won).isEqualTo(KeyCommand.Act.TOGGLE_RESULTS);
        assertThat(lost).isEqualTo(KeyCommand.Act.TOGGLE_RESULTS);
    }

    @Test
    void escapeCancelsOnlyAPlacementInProgress() {
        KeyCommand placing = KeyInterpreter.pressed(Key.CANCEL, BARE, PLACING);
        KeyCommand notPlacing = KeyInterpreter.pressed(Key.CANCEL, BARE, PLAYING);

        assertThat(placing).isEqualTo(KeyCommand.Act.CANCEL_PLACING);
        assertThat(notPlacing).isEqualTo(KeyCommand.Act.PASS);
    }

    @Test
    void whilePlacingTheTransportKeysStillRunTheGame() {
        KeyCommand pause = KeyInterpreter.pressed(Key.PAUSE, BARE, PLACING);
        KeyCommand fast = KeyInterpreter.pressed(Key.FAST, BARE, PLACING);

        assertThat(pause).isEqualTo(KeyCommand.Act.PAUSE);
        assertThat(fast).isEqualTo(new KeyCommand.Play(TickSpeed.FAST));
    }

    @Test
    void eachTiersLetterBuysItsSinglesADigitDoesNothingAndEveryTowersKeyStartsPlacingIt() {
        String letters = "asdfg";
        for (int tier = 0; tier < letters.length(); tier++) {
            assertThat(KeyInterpreter.typed(letters.charAt(tier), BARE, PLAYING)).isEqualTo(new KeyCommand.BuySingles(tier));
        }
        for (char digit = '0'; digit <= '9'; digit++) {
            assertThat(KeyInterpreter.typed(digit, BARE, PLAYING)).isEqualTo(KeyCommand.Act.PASS);
        }
        assertThat(TowerFactory.Type.values()).allSatisfy(type ->
                assertThat(KeyInterpreter.typed(type.placementKey, BARE, PLAYING))
                        .isEqualTo(new KeyCommand.PlaceTower(type)));
    }

    @Test
    void onTheMenuATypedKeyGoesToTheLevelSelect() {
        KeyContext menu = KeyContext.of(true, KeyContext.Level.NONE, false, false);

        KeyCommand typed = KeyInterpreter.typed('2', BARE, menu);

        assertThat(typed).isEqualTo(new KeyCommand.StartLevel('2'));
    }

    @Test
    void theNumbersKeyCyclesTheNumbersAndWithAltItIsNotTheGames() {
        Modifiers alt = new Modifiers(true, false, false);
        KeyContext menu = KeyContext.of(true, KeyContext.Level.NONE, false, false);

        KeyCommand playing = KeyInterpreter.pressed(Key.NUMBERS, BARE, PLAYING);
        KeyCommand withAlt = KeyInterpreter.pressed(Key.NUMBERS, alt, PLAYING);
        KeyCommand onTheMenu = KeyInterpreter.pressed(Key.NUMBERS, BARE, menu);

        assertThat(playing).isEqualTo(KeyCommand.Act.CYCLE_DAMAGE_NUMBERS);
        assertThat(withAlt).isEqualTo(KeyCommand.Act.PASS);
        assertThat(onTheMenu).isEqualTo(KeyCommand.Act.PASS);
    }

    @Test
    void aKeyHeldWithAltOrCtrlIsNoBareShortcut() {
        Modifiers alt = new Modifiers(true, false, false);
        Modifiers ctrl = new Modifiers(false, true, false);
        Modifiers meta = new Modifiers(false, false, true);

        assertThat(KeyInterpreter.typed('a', alt, PLAYING)).isEqualTo(KeyCommand.Act.PASS);
        assertThat(KeyInterpreter.typed('a', ctrl, PLAYING)).isEqualTo(KeyCommand.Act.PASS);
        assertThat(KeyInterpreter.pressed(Key.PAUSE, alt, PLAYING)).isEqualTo(KeyCommand.Act.PASS);
        assertThat(KeyInterpreter.pressed(Key.PAUSE, ctrl, PLAYING)).isEqualTo(KeyCommand.Act.PASS);
        assertThat(KeyInterpreter.pressed(Key.PAUSE, meta, PLAYING)).isEqualTo(KeyCommand.Act.PASS);
    }

    @Test
    void whileTheDevPanelShowsAltAloneRevealsItsChipsAndUsesUpThePressAndTheRelease() {
        KeyCommand press = KeyInterpreter.shortcut(Shortcut.ALT, Phase.PRESSED, true, SHOWS);
        KeyCommand release = KeyInterpreter.shortcut(Shortcut.ALT, Phase.RELEASED, true, SHOWS);
        KeyCommand hidden = KeyInterpreter.shortcut(Shortcut.ALT, Phase.RELEASED, true, HIDDEN);

        assertThat(press).isEqualTo(KeyCommand.Act.SHOW_DEV_CHIPS);
        assertThat(release).isEqualTo(KeyCommand.Act.HIDE_DEV_CHIPS);
        assertThat(hidden).isEqualTo(KeyCommand.Act.PASS);
    }

    @Test
    void theDevPanelsChordTogglesItOnlyAsItIsPressedInTheFocusedWindow() {
        KeyCommand pressed = KeyInterpreter.shortcut(Shortcut.DEV_PANEL, Phase.PRESSED, true, HIDDEN);
        KeyCommand released = KeyInterpreter.shortcut(Shortcut.DEV_PANEL, Phase.RELEASED, true, SHOWS);
        KeyCommand unfocused = KeyInterpreter.shortcut(Shortcut.DEV_PANEL, Phase.PRESSED, false, SHOWS);

        assertThat(pressed).isEqualTo(KeyCommand.Act.TOGGLE_DEV_PANEL);
        assertThat(released).isEqualTo(KeyCommand.Act.PASS);
        assertThat(unfocused).isEqualTo(KeyCommand.Act.PASS);
    }

    @ParameterizedTest
    @EnumSource
    void withDevOffNoShortcutOfADeveloperIsAnswered(Shortcut key) {
        KeyInterpreter.DevKeys off = new KeyInterpreter.DevKeys(false, true);

        for (Phase phase : Phase.values()) {
            assertThat(KeyInterpreter.shortcut(key, phase, true, off)).isEqualTo(KeyCommand.Act.PASS);
        }
    }

    @Test
    void anyOtherKeyPressedIsOfferedToTheDevPanelsOwnShortcuts() {
        KeyCommand pressed = KeyInterpreter.shortcut(Shortcut.OTHER, Phase.PRESSED, true, SHOWS);
        KeyCommand typed = KeyInterpreter.shortcut(Shortcut.OTHER, Phase.TYPED, true, SHOWS);

        assertThat(pressed).isEqualTo(KeyCommand.Act.OFFER_TO_DEV_PANEL);
        assertThat(typed).isEqualTo(KeyCommand.Act.PASS);
    }

    @Test
    void aSpellKeyGoesDownOnlyInALevelInPlayWithNoModifierAndAlwaysComesUp() {
        Modifiers ctrl = new Modifiers(false, true, false);
        KeyContext menu = KeyContext.of(true, KeyContext.Level.NONE, false, false);

        KeyCommand inPlay = KeyInterpreter.spell(4, Phase.PRESSED, BARE, PLAYING);
        KeyCommand withCtrl = KeyInterpreter.spell(4, Phase.PRESSED, ctrl, PLAYING);
        KeyCommand onTheMenu = KeyInterpreter.spell(4, Phase.PRESSED, BARE, menu);
        KeyCommand won = KeyInterpreter.spell(4, Phase.PRESSED, BARE, at(KeyContext.Level.WON));
        KeyCommand letGoOnTheMenu = KeyInterpreter.spell(4, Phase.RELEASED, BARE, menu);

        assertThat(inPlay).isEqualTo(new KeyCommand.SpellKey(4, Phase.PRESSED));
        assertThat(List.of(withCtrl, onTheMenu, won)).containsOnly(KeyCommand.Act.PASS);
        assertThat(letGoOnTheMenu).isEqualTo(new KeyCommand.SpellKey(4, Phase.RELEASED));
    }

    @Test
    void escPutsTheSpellInHandDownBeforeItEndsPlacing() {
        KeyCommand esc = KeyInterpreter.pressed(Key.CANCEL, BARE, PLACING.withAiming(true));

        assertThat(esc).isEqualTo(KeyCommand.Act.CANCEL_AIM);
    }
}
