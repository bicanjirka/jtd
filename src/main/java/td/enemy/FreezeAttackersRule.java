package td.enemy;

import td.stat.TowerFreeze;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;
import td.world.LoadedLevel;

/**
 * Freezes the tower that hurt its enemy most since it last froze any, and one more for each phase of its fight after
 * the first. What hurts it while it casts counts for nothing, so whom a cast picks is settled as it starts.
 */
public record FreezeAttackersRule(int ticks) implements CastMechanic {

    @Override
    public MobMechanic begin(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        return MobGrudge.settledAsItCasts();
    }

    @Override
    public boolean cast(MobAbilityContext cast) {
        DefinedEnemyMob caster = cast.caster();
        caster.mechanics().find(MobGrudge.class).ifPresent(grudge -> grudge.hold(grudge.next(caster), cast.world(),
                TowerFreeze.onPicked(caster.getX(), caster.getY(), cast.gameTime(), cast.gameTime() + this.ticks)));
        return true;
    }

    @Override
    public CastFamily family() {
        return CastFamily.FROST;
    }

    @Override
    public boolean appliesEffects() {
        return false;
    }

    @Override
    public TermText says(AbilityText.Words words) {
        return TermText.of("ices over the tower that hurt it most since the last time, and one more for each phase after the first,"
                + " for " + TermNumbers.seconds(this.ticks / TickRate.TICKS_PER_SECOND) + AbilityText.ICED_OVER);
    }
}
