package td.enemy;

import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.List;

/**
 * One mob's abilities and the state each keeps between ticks: each tick it draws each one's moment, then fires each
 * whose trigger holds, in the order the definition lists them. While anything is observed, what they put on others is
 * named after the mob.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobAbilities {

    private final List<Ability> abilities;
    private final List<AbilityState> states;

    MobAbilities(List<Ability> abilities) {
        this.abilities = abilities;
        this.states = abilities.stream().map(a -> AbilityState.forTrigger(a.trigger())).toList();
    }

    /** Evaluates every ability of {@code caster} at {@code gameTime}. */
    void evaluate(DefinedEnemyMob caster, GameWorld world, int gameTime) {
        EnemyObservation observation = world.enemyObservation();
        if (observation.anyObserved() && !this.abilities.isEmpty()) {
            observation.during("#" + caster.id(), () -> this.evaluateEach(caster, world, gameTime));
        } else {
            this.evaluateEach(caster, world, gameTime);
        }
    }

    private void evaluateEach(DefinedEnemyMob caster, GameWorld world, int gameTime) {
        for (int i = 0; i < this.abilities.size(); i++) {
            Ability ability = this.abilities.get(i);
            AbilityState state = this.states.get(i);
            state.drawMoment(ability.trigger(), world.random());
            MobAbilityContext context = new MobAbilityContext(caster, world, gameTime, state.source());
            if (AbilityEvaluator.shouldFire(ability.trigger(), state, context)) {
                AbilityEvaluator.execute(ability.action(), context);
            }
        }
    }
}
