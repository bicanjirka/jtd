package td.enemy;

import td.damage.DamageMix;
import td.util.GameStartupException;

import java.util.stream.Stream;

/** What an enemy's parts ask of each other, which no part can tell by itself. */
final class DefinitionCheck {

    private DefinitionCheck() {
    }

    /**
     * @throws GameStartupException where {@code definition} waits for a phase its fight never comes to, or has a
     * mechanic or sets one off that it lacks what it takes for
     */
    static void check(EnemyDefinition definition) {
        int last = definition.fight().phases().later().size();
        Stream.concat(definition.traitsFor(DamageMix.none()).stream()
                                .filter(PhaseBound.class::isInstance).map(PhaseBound.class::cast), definition.abilities().stream())
                .filter(bound -> bound.namedPhase() > last)
                .forEach(bound -> {
                    throw new GameStartupException("Enemy '" + definition.id() + "' comes to phase " + last + " at most: " + bound);
                });
        definition.fight().mechanics().stream().filter(mechanic -> !mechanic.fits(definition)).forEach(mechanic -> {
            throw new GameStartupException("Enemy '" + definition.id() + "' has not all it takes for " + mechanic);
        });
        definition.abilities().stream().map(Ability::action)
                .filter(MechanicAction.class::isInstance).map(MechanicAction.class::cast).map(MechanicAction::mechanic)
                .filter(mechanic -> !definition.fight().mechanics().contains(mechanic))
                .forEach(mechanic -> {
                    throw new GameStartupException("Enemy '" + definition.id() + "' sets off a mechanic it does not list: " + mechanic);
                });
    }
}
