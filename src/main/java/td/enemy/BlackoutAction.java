package td.enemy;

/**
 * Puts out every tower that lights others, one built later too, but for a share of them in each phase of its caster's
 * fight after the first, the nearest to it: one of {@code parts} in the second, two in the third and so on. They stay
 * dark while it lives and is on its way.
 */
public record BlackoutAction(int parts) implements AbilityAction {

    @Override
    public boolean appliesEffects() {
        return false;
    }
}
