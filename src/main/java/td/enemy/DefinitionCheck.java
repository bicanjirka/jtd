package td.enemy;

import td.damage.DamageMix;
import td.util.GameStartupException;

import java.util.stream.Stream;

/** What an enemy's parts ask of each other, which no part can tell by itself. */
final class DefinitionCheck {

    private DefinitionCheck() {
    }

    /**
     * @throws GameStartupException where {@code definition} waits for a phase its fight never comes to, or recovers by the
     * stretches of a course that has none
     */
    static void check(EnemyDefinition definition) {
        int last = definition.phases().later().size();
        Stream.concat(definition.traitsFor(DamageMix.none()).stream(), definition.abilities().stream().map(Ability::trigger))
                .filter(PhaseBound.class::isInstance).map(PhaseBound.class::cast)
                .filter(bound -> bound.namedPhase() > last)
                .forEach(bound -> {
                    throw new GameStartupException("Enemy '" + definition.id() + "' comes to phase " + last + " at most: " + bound);
                });
        if (!definition.way().haunts() && definition.abilities().stream().map(Ability::action).anyMatch(MistAction.class::isInstance)) {
            throw new GameStartupException("Enemy '" + definition.id() + "' heals by stretches, but haunts none");
        }
    }
}
