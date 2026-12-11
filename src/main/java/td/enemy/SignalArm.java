package td.enemy;

/** What one arm of a {@link SignalAction} may do: nothing that brings others onto the board or signals itself. */
public sealed interface SignalArm extends AbilityAction permits ApplyEffectAction, CleanseAction {
}
