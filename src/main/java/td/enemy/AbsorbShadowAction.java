package td.enemy;

/**
 * Heals the caster by {@code most} of its full health, less as much as its {@link RunShadow} had run of its way when it
 * was caught. Like any heal, worth what the caster's spirit makes it.
 */
public record AbsorbShadowAction(float most) implements RestoringAction {

    @Override
    public EffectTarget target() {
        return new SelfTarget();
    }

    /** A boss's heal no hex turns against it. */
    @Override
    public boolean appliesEffects() {
        return false;
    }
}
