package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.SprintTemplate;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Enemies that signal with one arm after another and lose an arm with each phase of their fight. */
class SignalsTest {

    private static final int PERIOD = 10;
    private static final int WIND_UP = 4;
    /** A cast starts the tick its trigger holds and counts that tick as its first. */
    private static final int RELEASED = PERIOD + WIND_UP - 1;

    private static final SignalRule THREE = new SignalRule(List.of(sprint(), sprint(), sprint()));

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("boss")
            .withHealthAndPrice(1000, 1)
            .withMechanics(List.of(THREE))
            .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new PeriodicTrigger(PERIOD),
                    new MechanicAction(THREE)).withCast(CastTime.walking(WIND_UP))))
            .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm())
                    .thenAtHealth(0.25f, BoardMood.calm())));
    private final EnemyClock clock = EnemyClock.over(this.world);

    private static SignalArm sprint() {
        return new ApplyEffectAction(new SprintTemplate(2), BoardTarget.unlessInDaylight());
    }

    private Optional<Integer> lastArm() {
        return this.boss.mechanics().find(MobSignals.class).flatMap(MobSignals::last).map(MobSignals.Sent::arm);
    }

    /** The arms of the next three signals, the first on {@code released}. */
    private List<Optional<Integer>> armsFrom(int released) {
        return List.of(released, released + PERIOD, released + 2 * PERIOD).stream().map(tick -> {
            this.clock.tickTo(tick);
            return this.lastArm();
        }).toList();
    }

    private static List<Optional<Integer>> arms(int... arms) {
        return Arrays.stream(arms).mapToObj(Optional::of).toList();
    }

    @Test
    void theArmsSignalInTurnAndBeginAnew() {
        List<Optional<Integer>> firstRound = this.armsFrom(RELEASED);

        this.clock.tickTo(RELEASED + 3 * PERIOD);

        assertThat(firstRound).isEqualTo(arms(0, 1, 2));
        assertThat(this.lastArm()).contains(0);
    }

    @Test
    void theTurnPassesOverAnArmItLost() {
        this.clock.tickTo(1);
        this.boss.doDamage(Damage.physical(this.boss.getHealth() * 6 / 10));

        assertThat(this.armsFrom(RELEASED)).isEqualTo(arms(1, 2, 1));
    }

    @Test
    void aSignalWhoseCastIsBrokenIsLostAndTheNextArmTakesItsTurn() {
        this.clock.tickTo(PERIOD);
        this.boss.applyEffect(Effect.dazed(2, DamageSink.none()));
        this.clock.tickTo(RELEASED);
        Optional<Integer> broken = this.lastArm();

        this.clock.tickTo(RELEASED + 2 * PERIOD);

        assertThat(broken).isEmpty();
        assertThat(this.lastArm()).contains(1);
    }

    @Test
    void anArmLostWhileItSignalsSendsNothing() {
        this.clock.tickTo(PERIOD);
        this.boss.doDamage(Damage.physical(this.boss.getHealth() * 6 / 10));

        this.clock.tickTo(RELEASED);

        assertThat(this.lastArm()).isEmpty();
    }

    @Test
    void aSignalReachesItsCasterAndEveryEnemyOnTheBoard() {
        DefinedEnemyMob far = EnemyFixtures.plainMob(this.world, 100, 1);
        far.shoveAlong(far.distanceToExit() / 2);

        this.clock.tickTo(RELEASED);

        assertThat(List.of(this.boss, far)).allMatch(mob -> mob.hasEffect(EffectKind.SPRINTING));
    }

    @Test
    void aSignalOutOfDaylightReachesItsCasterAlone() {
        DefinedEnemyMob other = EnemyFixtures.plainMob(this.world, 100, 1);
        this.world.daylight().add(this.boss.getX(), this.boss.getY(), 1000f);

        this.clock.tickTo(RELEASED);

        assertThat(this.boss.hasEffect(EffectKind.SPRINTING)).isTrue();
        assertThat(other.hasEffect(EffectKind.SPRINTING)).isFalse();
    }

    @Test
    void aSquadComesToWhereItsCallersLaneBeginsAfterItsWarningAndPaysNothing() {
        int warned = 5;
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("recruit").withHealthAndPrice(7, 9));
        DefinedEnemyMob caller = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caller")
                .withHealthAndPrice(1000, 1).withAbilities(List.of(new Ability(AbilityTerm.REINFORCE, new PeriodicTrigger(2),
                        new SquadAction("recruit", Rank.GRUNT, 2, 0.1f, warned)))));
        caller.shoveAlong(50);

        this.clock.tickTo(2);
        List<DefinedEnemyMob> squad = caller.life().calledBodies();
        this.clock.tickTo(2 + warned - 1);
        boolean early = squad.stream().anyMatch(DefinedEnemyMob::validTarget);
        this.clock.tickTo(2 + warned + 1);

        assertThat(early).isFalse();
        assertThat(squad).hasSize(2).allMatch(body -> body.credits() == 0 && body.getMaxHealthPoints() == 100);
        assertThat(squad.getFirst().validTarget()).isTrue();
        assertThat(squad.getFirst().pathShare()).isLessThan(caller.pathShare());
    }
}
