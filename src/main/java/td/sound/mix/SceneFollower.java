package td.sound.mix;

import td.sound.scene.Cue;
import td.sound.scene.CueKind;
import td.sound.scene.Ending;
import td.sound.scene.Situation;
import td.sound.scene.SoundScene;
import td.sound.scene.Sounding;
import td.util.ThreadConfined;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;

/**
 * Compares each scene with the one before. What sounds once starts as it appears or as its number rises, and never for
 * what a game already held in its first scene; what loops follows whether it is listed, asked anew at every block, since
 * its sample may come late. It knows no audio: whether a sample is loaded and what a voice does, it is told.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class SceneFollower {

    /** After so long without a new scene nobody describes the game any more: it does so while it is paused too. */
    private static final int STALE_AFTER = Sample.framesIn(2);
    private static final Cue[] CUES = Cue.values();

    /** What is to be done about a loop. */
    enum LoopStep {
        /** Nothing: it sounds and is listed, or neither, or fades as it should. */
        NONE,
        /** It is listed and its sample is not there. */
        WANT,
        BEGIN,
        /** It is listed again before it has faded. */
        RETURN,
        FADE
    }

    private final CueRules rules;
    /** Which of what stands came up while its game was heard, so that a loop among it begins with its start sound. */
    private final Set<Cue> cameUp = EnumSet.noneOf(Cue.class);
    /** What the last scene lists that stands and does not just sound once, each as its first source has it. */
    private Map<Cue, Sounding> standing = new EnumMap<>(Cue.class);
    /** The map of the scene before, for the next one to fill, so that none is made. */
    private Map<Cue, Sounding> spare = new EnumMap<>(Cue.class);
    private SoundScene last = SoundScene.silent(0);
    /** Where the game was last told to stand; nowhere at first. */
    private Situation stands = Situation.menu().withEnding(Ending.LOST);
    /** Whether a scene of the last one's game was heard that was not silent. */
    private boolean gameHeard;
    private boolean anotherGame;
    private int framesSinceNew;

    SceneFollower(CueRules rules) {
        this.rules = rules;
    }

    /**
     * Takes in the scene that holds for the next {@code frames} frames, the same object for as long as there is no new
     * one, and adds to {@code starts} what starts with it, in the order of the scene.
     */
    void follow(SoundScene scene, int frames, List<Sounding> starts) {
        this.anotherGame = false;
        if (scene == this.last) {
            this.framesSinceNew = Math.min(this.framesSinceNew + frames, STALE_AFTER);
            if (this.isStale()) {
                this.cameUp.clear();
                this.endWhatNobodyDescribes();
            }
            return;
        }
        this.framesSinceNew = 0;
        this.anotherGame = scene.game() != this.last.game();
        this.gameHeard &= !this.anotherGame;
        this.addStarts(scene, starts);
        this.takeStanding(scene);
        this.last = scene;
        // A game's silent scene stands for a moment before its first real one, and nobody is sure to read it.
        this.gameHeard |= !scene.silent();
        if (!scene.silent()) {
            this.stands = scene.situation();
        }
    }

    /** The menu is told of only while something moves in it, so it stands without a word. */
    private void endWhatNobodyDescribes() {
        if (!this.isInMenu() && this.stands.ending() == Ending.NONE) {
            this.stands = this.stands.withEnding(Ending.LOST);
        }
    }

    /**
     * Where the game stands, for the music: while a silent scene holds, still where it stood before, so that a game put back
     * or left is no gap; and as one that is over once nobody describes it any more.
     */
    Situation stands() {
        return this.stands;
    }

    private void addStarts(SoundScene scene, List<Sounding> starts) {
        for (int i = 0; i < scene.soundings().size(); i++) {
            Sounding sounding = scene.soundings().get(i);
            if (sounding.cue().kind().isStarted()
                    && (this.gameHeard ? this.isNew(sounding, i) : this.rules.ruleOf(sounding.cue()).neverRestored())) {
                starts.add(sounding);
            }
        }
    }

    private void takeStanding(SoundScene scene) {
        Map<Cue, Sounding> before = this.standing;
        this.standing = this.spare;
        this.spare = before;
        this.standing.clear();
        for (int i = 0; i < scene.soundings().size(); i++) {
            Sounding sounding = scene.soundings().get(i);
            if (sounding.cue().kind() != CueKind.ONCE) {
                this.standing.putIfAbsent(sounding.cue(), sounding);
            }
        }
        for (Cue cue : CUES) {
            if (!this.gameHeard || !this.standing.containsKey(cue)) {
                this.cameUp.remove(cue);
            } else if (!before.containsKey(cue)) {
                this.cameUp.add(cue);
            }
        }
    }

    /**
     * Whether the last scene lacks it, or has it with a lower number or none; what is held and has no number is under way. A scene lists a cue and source once, so the look
     * may begin anywhere: it begins at {@code place}, where the new scene has it, since scenes mostly keep their order.
     */
    private boolean isNew(Sounding sounding, int place) {
        List<Sounding> before = this.last.soundings();
        for (int i = 0; i < before.size(); i++) {
            Sounding held = before.get((place + i) % before.size());
            if (held.cue() == sounding.cue() && held.source().equals(sounding.source())) {
                return isHigher(sounding.number(), held.number());
            }
        }
        return sounding.cue().kind() != CueKind.HELD || sounding.number().isPresent();
    }

    private static boolean isHigher(OptionalLong number, OptionalLong before) {
        return number.isPresent() && (before.isEmpty() || number.getAsLong() > before.getAsLong());
    }

    /** Whether this block's scene is the first of another game than the block's before. */
    boolean isAnotherGame() {
        return this.anotherGame;
    }

    /** Whether the scene that holds now is of the menu. */
    boolean isInMenu() {
        return this.last.isOfMenu();
    }

    /** What to do about {@code loop}, whose sample is {@code loaded} or not and whose voice does {@code voice}. */
    LoopStep stepOf(Cue loop, boolean loaded, Voice.State voice) {
        boolean wanted = this.standing.containsKey(loop) && !this.isStale();
        return switch (voice) {
            case OVER -> {
                if (!wanted) {
                    yield LoopStep.NONE;
                }
                yield loaded ? LoopStep.BEGIN : LoopStep.WANT;
            }
            case SOUNDS -> wanted ? LoopStep.NONE : LoopStep.FADE;
            case FADES -> wanted ? LoopStep.RETURN : LoopStep.NONE;
        };
    }

    /** Whether {@code loop}, as it begins, begins in the game that is heard, and was not found there. */
    boolean isHeardToBegin(Cue loop) {
        return this.cameUp.contains(loop);
    }

    /** Whether a loop that fades from this block on ends in the game that is heard, and is not only heard no more. */
    boolean isHeardToEnd() {
        return !this.anotherGame && !this.isStale();
    }

    /** Whether the scene that holds now lists {@code cue}, of any kind and from any source. */
    boolean isListed(Cue cue) {
        for (int i = 0; i < this.last.soundings().size(); i++) {
            if (this.last.soundings().get(i).cue() == cue) {
                return !this.isStale();
            }
        }
        return false;
    }

    /** The first source that has {@code cue}, which is listed and does not just sound once. */
    Sounding firstOf(Cue cue) {
        return this.standing.get(cue);
    }

    /** How far across the board {@code loop} is: the mean of its sources that have a place, or the middle. */
    double acrossOf(Cue loop) {
        double sum = 0;
        int placed = 0;
        for (int i = 0; i < this.last.soundings().size(); i++) {
            Sounding sounding = this.last.soundings().get(i);
            if (sounding.cue() == loop && sounding.across().isPresent()) {
                sum += sounding.across().getAsDouble();
                placed++;
            }
        }
        return placed == 0 ? Voice.MIDDLE : sum / placed;
    }

    /** Whether the scenes have stopped coming. */
    boolean isStale() {
        return this.framesSinceNew >= STALE_AFTER;
    }
}
