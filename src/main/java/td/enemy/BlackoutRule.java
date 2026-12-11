package td.enemy;

import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

import java.util.Optional;

/**
 * Puts out every tower that lights others, one built later too, but for a share of them in each phase of its enemy's
 * fight after the first, the nearest to it: one of {@code parts} in the second, two in the third and so on. They stay
 * dark while it lives and is on its way.
 */
public record BlackoutRule(int parts) implements EnemyMechanic {

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobBlackout(this.parts);
    }

    @Override
    public Optional<AbilityEntry> entry() {
        return Optional.of(new AbilityEntry(AbilityTerm.BLACKOUT, TermText.of("as it enters and as each later phase begins: keeps every"
                + " Beacon dark, which then gives nothing, but for " + TermNumbers.percent(1f / this.parts)
                + " of them more in each phase after the first, the nearest to it; all light again once it is gone")));
    }
}
