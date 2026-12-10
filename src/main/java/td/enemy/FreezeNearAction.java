package td.enemy;

/** Freezes every tower within {@code radiusCells} of its caster. */
public record FreezeNearAction(float radiusCells, int ticks) implements FreezeTowersAction {
}
