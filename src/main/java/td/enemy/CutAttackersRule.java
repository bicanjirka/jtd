package td.enemy;

import td.stat.EnemyStat;
import td.stat.TowerFreeze;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;
import td.world.LoadedLevel;

/**
 * Cuts off the towers that hurt its enemy most: one for each {@code agilityPerTower} of agility it has, at most
 * {@code most}.
 */
public record CutAttackersRule(float agilityPerTower, int most, int ticks) implements CastMechanic {

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return MobGrudge.countingAlways();
    }

    @Override
    public boolean cast(MobAbilityContext cast) {
        DefinedEnemyMob caster = cast.caster();
        caster.mechanics().find(MobGrudge.class).ifPresent(grudge ->
                grudge.hold(grudge.worst(this.towersAt(caster.stats().value(EnemyStat.AGILITY))), cast.world(),
                        TowerFreeze.cutting(caster.getX(), caster.getY(), cast.gameTime(), cast.gameTime() + this.ticks)));
        return true;
    }

    private int towersAt(float agility) {
        return (int) this.towersFor(agility);
    }

    /** How many towers {@code agility} cuts off, and what share of one more it has. */
    public float towersFor(float agility) {
        return Math.clamp(agility / this.agilityPerTower, 0f, this.most);
    }

    @Override
    public CastFamily family() {
        return CastFamily.HEX;
    }

    @Override
    public boolean appliesEffects() {
        return false;
    }

    @Override
    public TermText says(AbilityText.Words words) {
        return TermText.of("cuts off the towers that hurt it most, one for each " + TermNumbers.number(this.agilityPerTower) + " ")
                .plus(EnemyStat.AGILITY).plus(" it has, up to " + this.most + ", for "
                        + TermNumbers.seconds(this.ticks / TickRate.TICKS_PER_SECOND) + "; a tower cut off neither turns nor acts");
    }
}
