package td.enemy;

/** Every other valid enemy within {@code radiusCells} cells. */
public record RadiusTarget(float radiusCells) implements EffectTarget {
}
