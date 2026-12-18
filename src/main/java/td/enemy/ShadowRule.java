package td.enemy;

import td.enemy.MobMoments.Moment;
import td.term.TermNumbers;
import td.term.TermText;
import td.world.LoadedLevel;

/**
 * A {@link RunShadow} for its enemy to chase, which sets off {@code aheadCells} ahead of it as each lap after the first
 * begins. Set off as it is caught, it heals its enemy.
 *
 * @param most the share of its full health that heals, were the shadow caught as it set off; worth what its spirit makes it
 */
public record ShadowRule(float aheadCells, float most) implements CastMechanic {

    /** Each time it catches its shadow. */
    public MomentTrigger caught() {
        return new MomentTrigger(Moment.SHADOW_CAUGHT, "once on each lap after the first, if it catches its shadow, which sets off "
                + TermNumbers.cells(this.aheadCells) + " ahead of it and runs at its own unhurt pace", false);
    }

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return new RunShadow(this.aheadCells);
    }

    @Override
    public boolean cast(MobAbilityContext cast) {
        cast.caster().mechanics().find(RunShadow.class).ifPresent(shadow -> cast.caster().mend(this.most * shadow.leftWhenCaught(), "shadow"));
        return true;
    }

    @Override
    public CastFamily family() {
        return CastFamily.HEAL;
    }

    /** It heals at once, by no effect. */
    @Override
    public boolean appliesEffects() {
        return false;
    }

    @Override
    public TermText says(AbilityText.Words words) {
        return TermText.of("heals by up to " + TermNumbers.percent(this.most)
                + " of its full health, less the further its shadow had run");
    }
}
