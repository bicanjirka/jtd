package td.sound.mix;

import td.sound.scene.Cue;
import td.sound.scene.CueKind;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.util.ThreadConfined;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Has each loop sound for as long as the scenes list it: one voice a loop, with the start and the end that belong to it. */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class LoopPlayer {

    private final SceneFollower follower;
    private final TakePicker takes;
    private final SoundMixer mixer;
    private final SampleSource samples;
    private final SoundLog log;
    private final Loop[] loops;

    LoopPlayer(CueRules rules, SceneFollower follower, TakePicker takes, SoundMixer mixer, SampleSource samples, SoundLog log) {
        this.follower = follower;
        this.takes = takes;
        this.mixer = mixer;
        this.samples = samples;
        this.log = log;
        this.loops = Arrays.stream(Cue.values()).filter(cue -> cue.kind() == CueKind.LOOP)
                .map(cue -> new Loop(cue, rules.ruleOf(cue))).toArray(Loop[]::new);
    }

    /** A loop, and the one voice it has while it sounds. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Loop {

        private final Cue cue;
        private final CueRule rule;
        private final VoiceHold voice = new VoiceHold();
        /** What it began as. */
        private Sounding sounding;
        private int take;
        /** Where it was heard last, for its end, whose place no scene lists any more. */
        private double across = Voice.MIDDLE;
        /** Whether it was told that no voice is free for it, which is told once and not at every block. */
        private boolean waits;

        Loop(Cue cue, CueRule rule) {
            this.cue = cue;
            this.rule = rule;
            this.sounding = Sounding.stands(cue, SoundSource.game());
        }

        float gainIn(BusLevels.Stand stand) {
            return this.rule.gain() * stand.loopGain(this.rule.bus());
        }

        /** Has it be as loud as {@code stand} leaves it; asked at every block it goes on as it does. */
        void setLevel(BusLevels.Stand stand) {
            this.voice.moveTo(this.gainIn(stand), stand.loopFrames(this.rule.bus()));
        }
    }

    /** Has all but the ambience loaded ahead of its need; that is long and is wanted once it is listed. */
    void wantAllButAmbience() {
        for (Loop loop : this.loops) {
            if (loop.rule.bus() != SoundBus.AMBIENCE) {
                want(loop, this.samples::wantAhead);
            }
        }
    }

    /** The files of the ambience the follower's scene does not list. */
    List<String> filesOfAmbienceElsewhere() {
        return Arrays.stream(this.loops).filter(loop -> loop.rule.bus() == SoundBus.AMBIENCE && this.follower.firstOf(loop.cue) == null)
                .flatMap(loop -> Stream.of(loop.cue.startId(), loop.cue.endId(), loop.cue.id())).toList();
    }

    /**
     * Begins, brings back and fades the loops as the follower's scene lists them, in the block that begins at {@code frame}.
     * One that is silent as the game stands runs on, so it is neither ended nor begun again by that.
     */
    void follow(SoundBank bank, BusLevels.Stand stand, long frame) {
        for (Loop loop : this.loops) {
            List<Sample> loaded = bank.takes(loop.cue.id());
            switch (this.follower.stepOf(loop.cue, !loaded.isEmpty(), loop.voice.state())) {
                case NONE -> loop.waits = false;
                case WANT -> want(loop, this.samples::want);
                case BEGIN -> this.begin(loop, loaded, bank, stand, frame);
                case RETURN -> {
                    loop.setLevel(stand);
                    this.tell(loop, loop.cue.id(), SoundLog.Outcome.PLAYED, frame);
                }
                case FADE -> {
                    loop.voice.letGo(stand.course().fadeOut(loop.rule.bus()));
                    this.tell(loop, loop.cue.id(), SoundLog.Outcome.ENDED, frame);
                    if (this.follower.isHeardToEnd()) {
                        this.playEdge(loop, loop.cue.endId(), bank, stand, frame);
                    }
                }
            }
            if (loop.voice.state() == Voice.State.SOUNDS) {
                loop.across = this.follower.acrossOf(loop.cue);
                loop.voice.placeAt(loop.across);
                loop.setLevel(stand);
            }
        }
    }

    /** The loop itself last, so that its edges are there once it is. */
    private static void want(Loop loop, Consumer<String> by) {
        by.accept(loop.cue.startId());
        by.accept(loop.cue.endId());
        by.accept(loop.cue.id());
    }

    /** Where no voice is free it is asked again at the next block. */
    private void begin(Loop loop, List<Sample> loaded, SoundBank bank, BusLevels.Stand stand, long frame) {
        Sounding first = this.follower.firstOf(loop.cue);
        int take = this.takes.takeOf(first, loaded.size());
        double across = this.follower.acrossOf(loop.cue);
        SoundBus bus = loop.rule.bus();
        if (!this.mixer.loop(loop.voice, loaded.get(take), bus, loop.gainIn(stand), across, 0, bus.fadeIn())) {
            this.leaveWaiting(loop, first, frame);
            return;
        }
        loop.waits = false;
        this.takes.played(loop.cue, take);
        loop.sounding = first;
        loop.take = take;
        loop.across = across;
        this.tell(loop, loop.cue.id(), SoundLog.Outcome.PLAYED, frame);
        if (this.follower.isHeardToBegin(loop.cue)) {
            this.playEdge(loop, loop.cue.startId(), bank, stand, frame);
        }
    }

    private void leaveWaiting(Loop loop, Sounding first, long frame) {
        if (!loop.waits) {
            loop.waits = true;
            this.log.tell(frame, loop.cue.id(), first.source(), SoundLog.Outcome.NO_VOICE);
        }
    }

    /** The start or the end, called {@code name}, that belongs to the take {@code loop} plays, where it has one: as loud as the loop. */
    private void playEdge(Loop loop, String name, SoundBank bank, BusLevels.Stand stand, long frame) {
        List<Sample> edges = bank.takes(name);
        if (edges.isEmpty()) {
            return;
        }
        if (loop.gainIn(stand) == 0) {
            this.tell(loop, name, SoundLog.Outcome.LOOP_SILENT, frame);
            return;
        }
        if (stand.hushed()) {
            this.tell(loop, name, SoundLog.Outcome.HUSHED, frame);
            return;
        }
        Sample edge = edges.get(Math.min(loop.take, edges.size() - 1));
        boolean played = this.mixer.playOnce(edge, loop.rule.bus(), loop.gainIn(stand), loop.across, 1);
        this.tell(loop, name, played ? SoundLog.Outcome.PLAYED : SoundLog.Outcome.NO_VOICE, frame);
    }

    private void tell(Loop loop, String name, SoundLog.Outcome outcome, long frame) {
        this.log.tell(frame, name, loop.sounding.source(), outcome);
    }
}
