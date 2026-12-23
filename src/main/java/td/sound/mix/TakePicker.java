package td.sound.mix;

import td.sound.scene.Cue;
import td.sound.scene.Sounding;
import td.util.ThreadConfined;

import java.util.EnumSet;
import java.util.Set;

/** Picks the take that a cue plays, by its rule and by the one it played last. */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class TakePicker {

    private final CueRules rules;
    private final Set<Cue> played = EnumSet.noneOf(Cue.class);
    /** The take that each cue of {@link #played} played last, by its ordinal. */
    private final int[] lastTakes = new int[Cue.values().length];

    TakePicker(CueRules rules) {
        this.rules = rules;
    }

    /** Which of {@code takes} takes {@code sounding} is to play, the first being 0; the same until {@link #played(Cue, int)}. */
    int takeOf(Sounding sounding, int takes) {
        Cue cue = sounding.cue();
        CueRule rule = this.rules.ruleOf(cue);
        return this.played.contains(cue) ? rule.nextTakeOf(sounding, takes, this.lastTakes[cue.ordinal()])
                : rule.firstTakeOf(sounding, takes);
    }

    /** The take {@code take} of {@code cue} has a voice, so it is not the next one again. */
    void played(Cue cue, int take) {
        this.played.add(cue);
        this.lastTakes[cue.ordinal()] = take;
    }
}
