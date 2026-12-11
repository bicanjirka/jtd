package td.enemy;

/**
 * Fires as its caster catches its {@link RunShadow}, which sets off {@code aheadCells} ahead of it as each lap after the
 * first begins.
 */
public record ShadowCaughtTrigger(float aheadCells) implements AbilityTrigger {
}
