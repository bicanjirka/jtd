package td.enemy;

/**
 * For one that crosses its lanes in stretches ({@link HauntedWay}): where it lost less than {@code enough} of its full
 * health on the one it leaves, that stays misty, and it heals by its full health divided by how many it haunts.
 */
public record MistAction(float enough) implements RestoringAction {

    @Override
    public EffectTarget target() {
        return new SelfTarget();
    }

    /** It is a boss's, whose heals no hex turns. */
    @Override
    public boolean appliesEffects() {
        return false;
    }
}
