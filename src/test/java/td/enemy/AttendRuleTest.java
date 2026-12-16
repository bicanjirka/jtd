package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** A slow caller ahead on a straight lane, and a faster body of its kin it marches on from where the lane begins. */
class AttendRuleTest {

    private static final float CALLER_SPEED = 2f;
    private static final float KIN_SPEED = 6f;
    private static final float FIRST_CELLS = 1f;
    private static final double AHEAD = 300;
    private static final int CAUGHT_UP = 150;
    private static final int LATER = 100;
    private static final int TICKS = 10;
    private static final float REACH_CELLS = 50f;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final AttendRule rule = new AttendRule("kin", new RetinuePlaces.File(FIRST_CELLS, 0.5f));
    private final DefinedEnemyMob caller;
    private int time;

    AttendRuleTest() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("kin").withBaseSpeed(KIN_SPEED)
                .withAbilities(List.of(new Ability(AbilityTerm.MEND, new PeriodicTrigger(TICKS),
                        new ApplyEffectAction(new HealTemplate(1f, LATER), new RadiusTarget(REACH_CELLS))))));
        this.caller = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caller").withBaseSpeed(CALLER_SPEED)
                .withMechanics(List.of(this.rule))
                .withAbilities(List.of(
                        new Ability(AbilityTerm.GUARD, new OnceTrigger(1), MarchAction.of("kin", List.of(Rank.GRUNT), 1, 1)))));
        this.caller.jumpToDistance(AHEAD);
    }

    @Test
    void aFasterBodyComesUpToItsSlotAndThenStaysThereBehindItsCaller() {
        DefinedEnemyMob kin = this.marched();
        this.tick(CAUGHT_UP);
        double gap = this.gap(kin);

        this.tick(LATER);

        assertThat(gap).isCloseTo(FIRST_CELLS * BoardFixtures.SCALE, within((double) KIN_SPEED));
        assertThat(this.gap(kin)).isCloseTo(gap, within((double) CALLER_SPEED));
    }

    @Test
    void itStandsWhenItsCallerStands() {
        DefinedEnemyMob kin = this.marched();
        this.tick(CAUGHT_UP);
        this.caller.applyEffect(Effect.freeze(100, DamageSink.none()));
        this.tick(1);
        double at = kin.motion().distance();

        this.tick(TICKS);

        assertThat(kin.motion().distance()).isEqualTo(at);
    }

    @Test
    void onceItsCallerLiesDeadItWalksAtItsOwnPaceAgain() {
        DefinedEnemyMob kin = this.marched();
        this.tick(CAUGHT_UP);
        this.caller.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        this.tick(1);
        double at = kin.motion().distance();

        this.tick(TICKS);

        assertThat(kin.motion().distance() - at).isCloseTo(KIN_SPEED * TICKS, within(1e-3));
    }

    @Test
    void whatItsRetinueSpreadsReachesOthersNearButNeverTheCaller() {
        DefinedEnemyMob other = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("other"));
        other.jumpToDistance(AHEAD);
        this.marched();

        this.tick(CAUGHT_UP);

        assertThat(other.hasEffect(EffectKind.HEAL)).isTrue();
        assertThat(this.caller.hasEffect(EffectKind.HEAL)).isFalse();
    }

    private DefinedEnemyMob marched() {
        this.tick(1);
        return Arrays.stream(this.world.enemies().getEnemies()).map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED))
                .filter(mob -> mob.definition().id().equals("kin")).findFirst().orElseThrow();
    }

    private double gap(DefinedEnemyMob kin) {
        return this.caller.motion().distance() - kin.motion().distance();
    }

    private void tick(int ticks) {
        EnemyFixtures.tickEnemies(this.world, this.time + 1, this.time + ticks);
        this.time += ticks;
    }
}
