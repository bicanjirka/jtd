package td.enemy;

/**
 * Everything its caster called and that still lives falls with it, killed as by a hit. None of them is heard to die: the
 * fall of the caster has to tell of them all.
 */
public record FellCalledAction() implements AbilityAction {

    @Override
    public boolean appliesEffects() {
        return false;
    }
}
