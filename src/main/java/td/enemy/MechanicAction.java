package td.enemy;

/** Sets off {@code mechanic}, which its caster's definition lists too. */
public record MechanicAction(CastMechanic mechanic) implements AbilityAction {

    @Override
    public boolean appliesEffects() {
        return this.mechanic.appliesEffects();
    }

    @Override
    public void calledFor(DefinedEnemyMob caster) {
        this.mechanic.calledFor(caster);
    }
}
