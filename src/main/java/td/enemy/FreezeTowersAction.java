package td.enemy;

/** Freezes towers: for a while they neither turn nor act. */
public sealed interface FreezeTowersAction extends AbilityAction permits FreezeAttackersAction, FreezeNearAction,
        CutAttackersAction {

    /** How long they stay frozen. */
    int ticks();

    @Override
    default boolean appliesEffects() {
        return false;
    }
}
