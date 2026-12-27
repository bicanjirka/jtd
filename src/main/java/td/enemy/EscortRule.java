package td.enemy;

import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

import java.util.List;
import java.util.Optional;

/**
 * Through the first phase of its fight its mob takes {@code bare} less of every hit, damage over time as much as any, and
 * {@code each} less again for every one of {@code guards} that lives. It calls them once, as soon as its lane has room on
 * the board for the last of them, each to its post by its {@link AttendRule}: that comes with its walk, not as a cast, so
 * nothing that holds or silences it keeps them off.
 */
public record EscortRule(SpawnEnemiesAction guards, float bare, float each) implements EnemyMechanic {

    public EscortRule {
        if (bare < 0f || each < 0f || bare + each * guards.shape().members() >= 1f) {
            throw new IllegalArgumentException("An escort lets something through: " + bare + " and " + each + " each");
        }
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new MobEscort(this, definition.fight().mechanic(AttendRule.class).orElseThrow().places());
    }

    /** They walk with it, and the second phase of its fight begins once they are gone. */
    @Override
    public boolean fits(EnemyDefinition definition) {
        List<Phases.Phase> later = definition.fight().phases().later();
        return !later.isEmpty() && later.getFirst().mark().equals(new Phases.Mark.OnceCalledGone())
                && definition.fight().mechanic(AttendRule.class)
                .filter(attend -> attend.kinId().equals(this.guards.definitionId())).isPresent();
    }

    @Override
    public List<String> brings() {
        return List.of(this.guards.definitionId());
    }

    @Override
    public Optional<AbilityEntry> entry() {
        return Optional.of(new AbilityEntry(AbilityTerm.FORMATION, TermText.of("once, as soon as its lane has room for the last of them,"
                + " whatever holds it: calls " + this.guards.shape().members() + " guards to their places by it, each with "
                + TermNumbers.percent(this.guards.shape().healthMultiplier()) + " of its full health, who pay nothing; once the last of"
                + " them is gone, killed or got through, phase 2 of its fight begins")));
    }

    /** How much of each hit gets through while {@code living} of its guards live. */
    float letsThrough(int living) {
        return 1f - this.bare - this.each * living;
    }

    TermText said() {
        return TermText.of("through phase 1 of its fight it carries a great shield: it takes " + TermNumbers.percent(this.bare)
                + " less from every hit but true damage, damage over time as much as any, and " + TermNumbers.percent(this.each)
                + " less again for each of its " + this.guards.shape().members() + " guards that lives");
    }
}
