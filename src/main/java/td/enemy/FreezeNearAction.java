package td.enemy;

/** Freezes every tower within {@code radiusCells} of its caster: for a while they neither turn nor act. */
public record FreezeNearAction(float radiusCells, int ticks) implements AbilityAction {

    @Override
    public boolean appliesEffects() {
        return false;
    }
}
