package td.sound.scene;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * A boss's fight, for the music that follows it.
 *
 * @param force  how far it has grown beyond how it began, which is 0
 * @param voices who of it still has a part, in the order of {@link FightVoice}
 */
public record Fight(FightStage stage, int force, Set<FightVoice> voices) {

    public Fight {
        // Set.copyOf would put them in another order each time the program runs.
        EnumSet<FightVoice> ordered = EnumSet.noneOf(FightVoice.class);
        ordered.addAll(voices);
        voices = Collections.unmodifiableSet(ordered);
    }
}
