package td.sound.mix;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import td.sound.scene.Cue;
import td.sound.scene.CueKind;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class CueAdmissionTest {

    private static final int BLOCK = SoundDesk.BLOCK_FRAMES;
    private static final List<Cue> ONCE = Arrays.stream(Cue.values()).filter(cue -> cue.kind() == CueKind.ONCE).toList();
    private static final int HUSH_BLOCKS = 6;
    private static final Cue HUSHING = ONCE.get(Answered.values().length);
    /** Every other cue is of the crowd. */
    private static final List<Cue> CROWD = ONCE.subList(Answered.values().length + 1, ONCE.size());
    private static final CueRules RULES = CueRules.of(Arrays.stream(Cue.values())
            .map(cue -> new CueRules.Row(cue, ruleFor(cue))).toArray(CueRules.Row[]::new));
    /** Longer than any test, so that nothing makes room by ending. */
    private static final Sample LONG = new Sample(new short[60 * Sample.FRAMES_PER_SECOND], 1);
    private static final SoundBank BANK = SoundBank.empty()
            .with(Arrays.stream(Cue.values()).collect(Collectors.toMap(Cue::id, _ -> List.of(LONG))));

    /** What the crowd's limits never hold back. */
    private enum Answered {
        ALWAYS_HEARD(CueTier.ALWAYS),
        OWN_ACT(CueTier.OWN_ACT);

        private final CueTier tier;

        Answered(CueTier tier) {
            this.tier = tier;
        }

        Cue cue() {
            return ONCE.get(this.ordinal());
        }

        int gapBlocks() {
            return this.tier.gapAt(1) / BLOCK;
        }
    }

    private final SceneFollower follower = new SceneFollower(RULES);
    private final SoundMixer mixer = new SoundMixer(BLOCK);
    private final CueAdmission admission = new CueAdmission(RULES, this.follower, this.mixer, new SoundLog());
    private double speed = 1;
    private int game = 1;
    private int block;

    @ParameterizedTest
    @CsvSource({"1, 1, 1", "1, 3, 1", "7, 1, 1", "24, 2, 1", "26, 1, 1", "1, 1, 100", "7, 2, 100"})
    void afterEachAlwaysHeardStartOneBeginsWithinAGapHoweverManyCome(int blocksBetween, int atOnce, double fast) {
        this.speed = fast;
        Cue cue = Answered.ALWAYS_HEARD.cue();
        int gap = Answered.ALWAYS_HEARD.gapBlocks();
        List<Integer> asked = new ArrayList<>();
        List<Integer> begun = new ArrayList<>();

        for (int at = 0; at < 12 * gap; at++) {
            boolean asks = at < 10 * gap && at % blocksBetween == 0;
            if (asks) {
                asked.add(at);
            }
            if (!this.next(asks ? IntStream.range(0, atOnce).mapToObj(_ -> cue).toArray(Cue[]::new) : new Cue[0]).isEmpty()) {
                begun.add(at);
            }
        }

        assertThat(asked).allSatisfy(at -> assertThat(begun).anyMatch(began -> began >= at && began <= at + gap));
        assertThat(IntStream.range(1, begun.size()).map(i -> begun.get(i) - begun.get(i - 1))).allMatch(between -> between >= gap);
    }

    @ParameterizedTest
    @EnumSource(Answered.class)
    void whatIsAnsweredBeginsAtOnceThoughItsCueHasAllItsVoices(Answered answered) {
        for (int i = 0; i <= 2 * answered.tier.voices(); i++) {
            assertThat(this.next(answered.cue())).containsExactly(answered.cue());
            this.pass(answered.gapBlocks() - 1);
        }
    }

    @ParameterizedTest
    @EnumSource(Answered.class)
    void whatIsAnsweredBeginsAtOnceThoughTheCrowdIsFull(Answered answered) {
        int crowd = this.fillWithCrowd();
        assertThat(crowd).isLessThan(this.mixer.freeVoices());

        assertThat(this.next(CROWD.getLast(), answered.cue())).containsExactly(answered.cue());
    }

    @ParameterizedTest
    @EnumSource(Answered.class)
    void whatIsAnsweredTakesAVoiceOfTheCrowdWhereNoneIsFree(Answered answered) {
        this.fillWithCrowd();
        boolean free = true;
        while (free) {
            free = this.mixer.playOnce(LONG, SoundBus.MUSIC, 1, Voice.MIDDLE, 1);
        }

        assertThat(this.next(CROWD.getLast(), answered.cue())).isEmpty();
        assertThat(this.next(CROWD.getLast())).containsExactly(answered.cue());
    }

    @Test
    void whatIsAnsweredBeginsAsAHushEndsWhetherItFellTogetherWithItOrIntoIt() {
        Cue always = Answered.ALWAYS_HEARD.cue();
        Cue act = Answered.OWN_ACT.cue();

        assertThat(this.next(act, HUSHING)).containsExactly(HUSHING);
        assertThat(this.next(always, CROWD.getFirst())).isEmpty();
        for (int i = 2; i < HUSH_BLOCKS; i++) {
            assertThat(this.next()).isEmpty();
        }

        assertThat(this.next()).containsExactlyInAnyOrder(always, act);
    }

    @Test
    void aHushIsOverWithItsGame() {
        Cue always = Answered.ALWAYS_HEARD.cue();

        assertThat(this.next(HUSHING)).containsExactly(HUSHING);
        this.game++;

        assertThat(this.next(always)).containsExactly(always);
    }

    /** Has the crowd take all the voices it may have, and says how many. */
    private int fillWithCrowd() {
        int before = this.mixer.freeVoices();
        int cue = 0;
        while (!this.next(CROWD.get(cue)).isEmpty()) {
            cue++;
        }
        return before - this.mixer.freeVoices();
    }

    private void pass(int blocks) {
        for (int i = 0; i < blocks; i++) {
            this.next();
        }
    }

    /** Makes one block, in which {@code asked} start, and says which begin with it. */
    private List<Cue> next(Cue... asked) {
        List<Sounding> starts = new ArrayList<>();
        for (Cue cue : asked) {
            starts.add(Sounding.happened(cue, SoundSource.game(), this.block));
        }
        Situation situation = Situation.at(SoundPlace.MENU).withSpeed(this.speed);
        SoundScene scene = SoundScene.of(this.game, situation, List.of());
        this.follower.follow(scene, BLOCK, starts);
        this.admission.admit(starts, scene, BANK, (long) this.block * BLOCK);
        List<Cue> begun = starts.stream().map(Sounding::cue).toList();
        for (Cue cue : begun) {
            VoiceHold hold = this.admission.holdFor(cue, LONG.length());
            assertThat(this.mixer.playOnce(hold, LONG, SoundBus.EFFECTS, 1, Voice.MIDDLE, 1)).isTrue();
        }
        this.mixer.mix(new byte[SoundDesk.BLOCK_BYTES]);
        this.block++;
        return begun;
    }

    private static CueRule ruleFor(Cue cue) {
        if (cue.kind() == CueKind.LOOP) {
            return CueRule.of(CueTier.LOOP);
        }
        if (cue == HUSHING) {
            return CueRule.of(CueTier.ANNOUNCE).withHush(HUSH_BLOCKS * BLOCK);
        }
        return Arrays.stream(Answered.values()).filter(answered -> answered.cue() == cue).findFirst()
                .map(answered -> CueRule.of(answered.tier)).orElse(CueRule.of(CueTier.CROWD_FEW));
    }
}
