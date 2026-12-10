package td.enemy;

/** Everything its caster called and that still lives falls with it, killed as by a hit. */
public record FellCalledAction() implements AbilityAction {

    @Override
    public boolean appliesEffects() {
        return false;
    }
}
