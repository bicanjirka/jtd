package td.enemy;

import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;
import td.world.LoadedLevel;

import java.util.List;
import java.util.Optional;

/**
 * Brings forth, while its mob stands at its {@link StandRule}'s stand, the next of its {@code waves} every
 * {@code everyTicks}, the first the tick after it stands and the last again once past the end; the count waits while its
 * mob winds up a turn of time. As the stand ends, a tick on, the wave then due pours out once more, on the lanes as they
 * run then. It comes with the stand, not as a cast, so nothing that holds or silences its mob stops it. Each wave is shared out evenly over every lane that runs
 * through the place it stands, each part born where that lane passes, walking on with it; they pay nothing.
 *
 * @param waves each wave's squads, the first first
 */
public record HordeRule(List<List<SquadAction>> waves, int everyTicks) implements EnemyMechanic {

    public HordeRule {
        waves = waves.stream().map(List::copyOf).toList();
        if (waves.isEmpty() || waves.stream().anyMatch(List::isEmpty) || everyTicks < 1) {
            throw new IllegalArgumentException("A horde has waves, each of a squad at least, and a pace: " + waves + ", " + everyTicks);
        }
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobHorde(this);
    }

    /** It answers a stand. */
    @Override
    public boolean fits(EnemyDefinition definition) {
        return definition.fight().mechanic(StandRule.class).isPresent();
    }

    @Override
    public List<String> brings() {
        return this.waves.stream().flatMap(List::stream).map(SquadAction::definitionId).distinct().toList();
    }

    @Override
    public Optional<AbilityEntry> entry() {
        return Optional.of(new AbilityEntry(AbilityTerm.HORDE, TermText.of("while it stands at its stand, brings forth the next of its "
                + this.waves.size() + " waves every " + TermNumbers.seconds((float) this.everyTicks / TickRate.TICKS_PER_SECOND)
                + ", each bigger than the last and the last again after that, shared out evenly over the lanes that run"
                + " through its stand and born there, and as it walks again the wave then due pours out once more; nothing that"
                + " holds it stops them, and they pay nothing")));
    }
}
