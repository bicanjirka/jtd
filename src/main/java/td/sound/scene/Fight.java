package td.sound.scene;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * A boss's fight, for the music that follows it.
 *
 * @param force  how far it has grown beyond how it began, which is 0
 * @param voices who of it still has a part, in the order of {@link FightVoice}
 * @param unseen whether the boss is there and cannot be seen, which has its music sound from far off
 */
public record Fight(FightTheme theme, FightStage stage, int force, Set<FightVoice> voices, boolean unseen) {

    public Fight {
        // Set.copyOf would put them in another order each time the program runs.
        EnumSet<FightVoice> ordered = EnumSet.noneOf(FightVoice.class);
        ordered.addAll(voices);
        voices = Collections.unmodifiableSet(ordered);
    }

    /** One in plain sight, no part of whose music hangs on who still fights. */
    public static Fight of(FightTheme theme, FightStage stage, int force) {
        return new Fight(theme, stage, force, Set.of(), false);
    }

    public Fight withVoices(Set<FightVoice> next) {
        return new Fight(this.theme, this.stage, this.force, next, this.unseen);
    }

    public Fight withUnseen(boolean next) {
        return new Fight(this.theme, this.stage, this.force, this.voices, next);
    }
}
