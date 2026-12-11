package td.enemy;

import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

import java.util.Optional;

/**
 * For one that crosses its lanes in stretches ({@link HauntedWay}): where it lost less than {@code enough} of its full
 * health on the one it leaves, that stays misty, and it heals by its full health divided by how many it haunts.
 */
public record HauntRule(float enough) implements EnemyMechanic {

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobHaunt(definition.fight().way().stretchesOn(level, pathIndex), this.enough);
    }

    @Override
    public boolean fits(EnemyDefinition definition) {
        return definition.fight().way().haunts();
    }

    @Override
    public Optional<AbilityEntry> entry() {
        return Optional.of(new AbilityEntry(AbilityTerm.MIST, TermText.of("each time it steps off the board: if it lost less than "
                + TermNumbers.percent(this.enough) + " of its full health on the stretch it leaves, heals its full health divided"
                + " by the stretches it haunts, and that stretch stays in mist")));
    }
}
