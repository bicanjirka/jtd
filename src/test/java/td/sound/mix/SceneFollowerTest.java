package td.sound.mix;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import td.sound.mix.SceneFollower.LoopStep;
import td.sound.scene.Cue;
import td.sound.scene.CueKind;
import td.sound.scene.Ending;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.util.TickSpeed;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SceneFollowerTest {

    private static final int BLOCK = 441;
    private static final int A_MINUTE = Sample.framesIn(60);
    /** What sounds once and is taken as heard with a game put back. */
    private static final Cue ONCE = cueOf(CueKind.ONCE, 0);
    /** What sounds once and no game put back can hold. */
    private static final Cue NEW_IN_EACH_GAME = cueOf(CueKind.ONCE, 1);
    private static final Cue HELD = cueOf(CueKind.HELD, 0);
    private static final Cue LOOP = cueOf(CueKind.LOOP, 0);
    private static final SoundSource SOMEONE = new SoundSource.Enemy(1);
    private static final SoundSource ANOTHER = new SoundSource.Enemy(2);

    private final SceneFollower follower = new SceneFollower(CueRules.of(Arrays.stream(Cue.values())
            .map(cue -> new CueRules.Row(cue, ruleFor(cue))).toArray(CueRules.Row[]::new)));

    @Test
    void whatSoundsOnceStartsAsItAppears() {
        this.startsOf(scene(1));

        assertThat(this.startsOf(scene(1, happened(3), happened(ANOTHER, 1)))).containsExactly(happened(3), happened(ANOTHER, 1));
        assertThat(this.startsOf(scene(1, happened(3), happened(ANOTHER, 1), stands(ONCE)))).containsExactly(stands(ONCE));
    }

    @ParameterizedTest
    @CsvSource({"4, 5, true", "4, 9, true", "4, 4, false", "4, 3, false"})
    void whatIsListedAlreadyStartsAgainOnlyAsItsNumberRises(long before, long now, boolean starts) {
        this.startsOf(scene(1));
        this.startsOf(scene(1, happened(before)));

        assertThat(this.startsOf(scene(1, happened(now)))).hasSize(starts ? 1 : 0);
    }

    @Test
    void whatStandsWithoutANumberStartsOnce() {
        this.startsOf(scene(1));
        this.startsOf(scene(1, stands(ONCE)));

        assertThat(this.startsOf(scene(1, stands(ONCE)))).isEmpty();
    }

    @Test
    void whatIsHeldNeverStartsFromItsMiddle() {
        Sounding underWay = Sounding.stands(HELD, SOMEONE);
        this.startsOf(scene(1));

        assertThat(this.startsOf(scene(1, underWay))).isEmpty();
        assertThat(this.startsOf(scene(1, Sounding.happened(HELD, SOMEONE, 5)))).containsExactly(Sounding.happened(HELD, SOMEONE, 5));
        assertThat(this.startsOf(scene(1, underWay))).isEmpty();
        assertThat(this.startsOf(scene(1, Sounding.happened(HELD, SOMEONE, 6)))).containsExactly(Sounding.happened(HELD, SOMEONE, 6));
    }

    @Test
    void whatIsListedAlreadyIsKnownInWhateverPlaceItIsListedNow() {
        Sounding third = happened(new SoundSource.Enemy(3), 1);
        this.startsOf(scene(1));
        this.startsOf(scene(1, happened(3), happened(ANOTHER, 1), stands(ONCE)));

        assertThat(this.startsOf(scene(1, third, stands(ONCE), happened(3), happened(ANOTHER, 1)))).containsExactly(third);
        assertThat(this.startsOf(scene(1, happened(ANOTHER, 2), happened(3)))).containsExactly(happened(ANOTHER, 2));
    }

    @Test
    void whatWasGoneStartsWhateverItsNumber() {
        this.startsOf(scene(1));
        this.startsOf(scene(1, happened(4)));
        assertThat(this.startsOf(scene(1))).isEmpty();

        assertThat(this.startsOf(scene(1, happened(2)))).containsExactly(happened(2));
    }

    @Test
    void theSameSceneStartsNothingTwice() {
        SoundScene scene = scene(1, happened(1));
        this.startsOf(scene(1));
        assertThat(this.startsOf(scene)).hasSize(1);

        assertThat(this.startsOf(scene)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"true", "false"})
    void whatAnotherGameHoldsInItsFirstSceneIsHeardAlready(boolean silentSceneBetween) {
        this.startsOf(scene(1));
        this.startsOf(scene(1, happened(4)));

        if (silentSceneBetween) {
            assertThat(this.startsOf(SoundScene.silent(2))).isEmpty();
            assertThat(this.follower.isAnotherGame()).isTrue();
        }
        assertThat(this.startsOf(scene(2, happened(7), stands(ONCE)))).isEmpty();
        assertThat(this.follower.isAnotherGame()).isEqualTo(!silentSceneBetween);

        assertThat(this.startsOf(scene(2, happened(8), stands(ONCE)))).containsExactly(happened(8));
        assertThat(this.follower.isAnotherGame()).isFalse();
    }

    @Test
    void anEmptyPausedGameOnPlainGroundIsHeardSoTheFirstActInItStarts() {
        Situation paused = Situation.at(SoundPlace.MENU).withSpeed(TickSpeed.PAUSED.multiplier());
        this.startsOf(SoundScene.silent(1));
        this.startsOf(SoundScene.of(1, paused, List.of()));

        assertThat(this.startsOf(SoundScene.of(1, paused, List.of(happened(1))))).containsExactly(happened(1));
    }

    @Test
    void aMenuWhereNothingMovesStands() {
        SoundScene menu = SoundScene.ofMenu(Situation.menu(), List.of());
        this.startsOf(menu);

        this.follower.follow(menu, A_MINUTE, new ArrayList<>());

        assertThat(this.follower.stands()).isEqualTo(Situation.menu());
    }

    @Test
    void theMenuStandsUntilTheFirstSceneOfAGame() {
        SoundScene game = SoundScene.of(2, Situation.at(SoundPlace.SIEGE), List.of());
        this.startsOf(SoundScene.ofMenu(Situation.menu(), List.of()));

        this.startsOf(SoundScene.silent(2));
        Situation beforeIt = this.follower.stands();
        this.startsOf(game);

        assertThat(beforeIt).isEqualTo(Situation.menu());
        assertThat(this.follower.stands()).isEqualTo(game.situation());
    }

    @Test
    void aGameNobodyDescribesAnyMoreIsOver() {
        SoundScene game = SoundScene.of(2, Situation.at(SoundPlace.SIEGE), List.of());
        this.startsOf(game);

        this.follower.follow(game, A_MINUTE, new ArrayList<>());

        assertThat(this.follower.stands().ending()).isNotEqualTo(Ending.NONE);
    }

    @ParameterizedTest
    @CsvSource({"true", "false"})
    void whatNoGamePutBackCanHoldStartsEvenInAFirstScene(boolean silentSceneBetween) {
        Sounding inEach = Sounding.happened(NEW_IN_EACH_GAME, SoundSource.game(), 1);
        this.startsOf(scene(1, inEach));

        if (silentSceneBetween) {
            this.startsOf(SoundScene.silent(2));
        }

        assertThat(this.startsOf(scene(2, inEach, happened(1)))).containsExactly(inEach);
        assertThat(this.startsOf(scene(2, inEach, happened(1)))).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "true,  OVER,   true,  BEGIN",
            "true,  OVER,   false, WANT",
            "true,  SOUNDS, true,  NONE",
            "true,  FADES,  true,  RETURN",
            "false, OVER,   true,  NONE",
            "false, OVER,   false, NONE",
            "false, SOUNDS, true,  FADE",
            "false, FADES,  true,  NONE"})
    void aLoopFollowsWhetherItIsListed(boolean listed, Voice.State voice, boolean loaded, LoopStep step) {
        this.startsOf(scene(1));
        this.startsOf(listed ? scene(1, stands(LOOP)) : scene(1));

        assertThat(this.follower.stepOf(LOOP, loaded, voice)).isEqualTo(step);
    }

    @Test
    void aLoopWhoseSampleComesLateBeginsThenWithItsStart() {
        SoundScene scene = scene(1, stands(LOOP));
        this.startsOf(scene(1));
        this.startsOf(scene);
        assertThat(this.follower.stepOf(LOOP, false, Voice.State.OVER)).isEqualTo(LoopStep.WANT);

        this.startsOf(scene);

        assertThat(this.follower.stepOf(LOOP, true, Voice.State.OVER)).isEqualTo(LoopStep.BEGIN);
        assertThat(this.follower.isHeardToBegin(LOOP)).isTrue();
    }

    @Test
    void aLoopFoundInAFirstSceneBeginsWithoutItsStart() {
        this.startsOf(scene(1, stands(LOOP)));
        assertThat(this.follower.isHeardToBegin(LOOP)).isFalse();

        this.startsOf(scene(2, stands(LOOP)));

        assertThat(this.follower.stepOf(LOOP, true, Voice.State.OVER)).isEqualTo(LoopStep.BEGIN);
        assertThat(this.follower.isHeardToBegin(LOOP)).isFalse();
    }

    @Test
    void aLoopHeardOnIntoAnotherGameGoesOnAndOneThatEndsWithItsGameHasNoEnd() {
        this.startsOf(scene(1));
        this.startsOf(scene(1, stands(LOOP)));

        this.startsOf(scene(2, stands(LOOP)));
        assertThat(this.follower.stepOf(LOOP, true, Voice.State.SOUNDS)).isEqualTo(LoopStep.NONE);

        this.startsOf(scene(3));
        assertThat(this.follower.stepOf(LOOP, true, Voice.State.SOUNDS)).isEqualTo(LoopStep.FADE);
        assertThat(this.follower.isHeardToEnd()).isFalse();
    }

    @Test
    void aLoopThatEndsWithinItsGameHasItsEnd() {
        this.startsOf(scene(1));
        this.startsOf(scene(1, stands(LOOP)));

        this.startsOf(scene(1));

        assertThat(this.follower.stepOf(LOOP, true, Voice.State.SOUNDS)).isEqualTo(LoopStep.FADE);
        assertThat(this.follower.isHeardToEnd()).isTrue();
    }

    @Test
    void loopsFadeWhenNoNewSceneComesForTwoSecondsAndReturnWithTheNext() {
        SoundScene scene = scene(1, stands(LOOP), happened(1));
        this.startsOf(scene(1));
        this.startsOf(scene);
        this.follower.follow(scene, 2 * Sample.FRAMES_PER_SECOND - 1, new ArrayList<>());
        assertThat(this.follower.stepOf(LOOP, true, Voice.State.SOUNDS)).isEqualTo(LoopStep.NONE);

        this.follower.follow(scene, 1, new ArrayList<>());
        assertThat(this.follower.stepOf(LOOP, true, Voice.State.SOUNDS)).isEqualTo(LoopStep.FADE);
        assertThat(this.follower.isHeardToEnd()).isFalse();
        assertThat(this.follower.stepOf(LOOP, true, Voice.State.OVER)).isEqualTo(LoopStep.NONE);

        assertThat(this.startsOf(scene(1, stands(LOOP), happened(1)))).isEmpty();
        assertThat(this.follower.stepOf(LOOP, true, Voice.State.OVER)).isEqualTo(LoopStep.BEGIN);
        assertThat(this.follower.isHeardToBegin(LOOP)).isFalse();
    }

    @Test
    void aLoopIsHeardFromTheMeanOfItsPlacesOrFromTheMiddle() {
        this.startsOf(scene(1, stands(LOOP)));
        assertThat(this.follower.acrossOf(LOOP)).isEqualTo(Voice.MIDDLE);

        this.startsOf(scene(1, stands(LOOP), Sounding.stands(LOOP, SOMEONE).at(0.75), Sounding.stands(LOOP, ANOTHER).at(0.25),
                Sounding.stands(LOOP, new SoundSource.Enemy(3)).at(0.125)));
        assertThat(this.follower.acrossOf(LOOP)).isEqualTo(0.375);
    }

    private List<Sounding> startsOf(SoundScene scene) {
        List<Sounding> starts = new ArrayList<>();
        this.follower.follow(scene, BLOCK, starts);
        return starts;
    }

    private static SoundScene scene(int game, Sounding... soundings) {
        return SoundScene.of(game, Situation.at(SoundPlace.MENU), List.of(soundings));
    }

    private static Sounding happened(long number) {
        return happened(SOMEONE, number);
    }

    private static Sounding happened(SoundSource source, long number) {
        return Sounding.happened(ONCE, source, number);
    }

    private static Sounding stands(Cue cue) {
        return Sounding.stands(cue, SoundSource.game());
    }

    private static CueRule ruleFor(Cue cue) {
        if (cue.kind() == CueKind.LOOP) {
            return CueRule.of(CueTier.LOOP);
        }
        CueRule rule = CueRule.of(CueTier.ALWAYS);
        return cue == NEW_IN_EACH_GAME ? rule.withNeverRestored() : rule;
    }

    private static Cue cueOf(CueKind kind, int at) {
        return Arrays.stream(Cue.values()).filter(cue -> cue.kind() == kind).skip(at).findFirst().orElseThrow();
    }
}
