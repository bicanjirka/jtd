package td.enemy;

/** Puts out the towers that light others, or lets them light again. */
public sealed interface LightsAction extends AbilityAction permits BlackoutAction, RelightAction {

    @Override
    default boolean appliesEffects() {
        return false;
    }
}
