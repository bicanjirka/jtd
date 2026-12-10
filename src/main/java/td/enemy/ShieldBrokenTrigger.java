package td.enemy;

/**
 * Fires each time a hit breaks the last shield on it, if phase {@code phase} of its fight, the first being 0, raised the
 * first of the shields that stood there together.
 */
public record ShieldBrokenTrigger(int phase) implements AbilityTrigger {
}
