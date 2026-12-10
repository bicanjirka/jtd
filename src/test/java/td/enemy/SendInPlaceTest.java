package td.enemy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.damage.DamageType;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyInspection.ShareState;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** A mob that sends others in its place: what it is while it is away, and how it comes back. */
class SendInPlaceTest {

    private static final int HEALTH = 1000;
    private static final int PERIOD = 10;
    private static final float SPEED = 2f;
    private static final float THEIR_SHARE = 0.1f;
    private static final int THEIR_HEALTH = Math.round(HEALTH * THEIR_SHARE);
    private static final float SHIELD_SHARE = 0.2f;
    private static final Damage LETHAL = Damage.physical(Integer.MAX_VALUE / 2);

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private DefinedEnemyMob master;
    private int time;

    @BeforeEach
    void aMasterOfTwo() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("standIn").withBaseSpeed(2 * SPEED));
        this.master = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("master").withHealthAndPrice(HEALTH, 0)
                .withBaseSpeed(SPEED).withAbilities(List.of(new Ability(AbilityTerm.GUARD, new PeriodicTrigger(PERIOD),
                        new SendInPlaceAction(new SpawnEnemiesAction("standIn",
                                new AbilitySpawnShape(2, 0).withCastersHealth(THEIR_SHARE), false), 1f, SHIELD_SHARE)))));
        this.tick(PERIOD);
    }

    @Test
    void whileItIsAwayNothingReachesItUntilTheLastOfThoseInItsPlaceHasEnded() {
        this.master.doDamage(LETHAL);
        this.master.applyEffect(Effect.priority(PERIOD, DamageSink.none()));
        boolean targetWhileAway = this.master.validTarget();
        boolean markedWhileAway = this.master.hasEffect(EffectKind.PRIORITY);
        this.kill(this.others().getFirst());
        this.tick(1);
        boolean targetBesideTheLast = this.master.validTarget();

        this.kill(this.others().getFirst());
        this.tick(1);

        assertThat(List.of(targetWhileAway, markedWhileAway, targetBesideTheLast)).containsOnly(false);
        assertThat(this.master.validTarget()).isTrue();
        assertThat(this.master.getHealthFraction()).isEqualTo(1f);
    }

    @Test
    void itComesBackWhereTheLastOfThemEndedAndHasWalkedTheWayThere() {
        double leftAt = this.master.getX();
        DefinedEnemyMob behind = this.others().getFirst();
        this.kill(this.others().getLast());
        this.tick(3 * PERIOD);

        this.kill(behind);
        this.tick(1);

        assertThat(this.master.getX()).isCloseTo(behind.getX(), within((double) SPEED));
        assertThat(this.master.walkedWithin((leftAt + behind.getX()) / 2, 0, 1)).isTrue();
        assertThat(this.master.walkedWithin(leftAt / 2, 0, 1)).isTrue();
    }

    @Test
    void itsShieldTakesTheTypeThatHurtThemMoreAndHoldsTheShareThatWasOneSided() {
        List<DefinedEnemyMob> others = this.others();

        others.getFirst().doDamage(Damage.magic(LETHAL.amount()));
        others.getLast().doDamage(Damage.physical(others.getLast().getHealth() / 2));
        others.getLast().doDamage(Damage.magic(LETHAL.amount()));
        this.tick(1);

        float oneSided = (1.5f * THEIR_HEALTH - 0.5f * THEIR_HEALTH) / (2f * THEIR_HEALTH);
        assertThat(this.shields()).singleElement().satisfies(shield -> {
            assertThat(shield.restrictedTo()).isEqualTo(Optional.of(DamageType.MAGIC));
            assertThat(shield.max()).isEqualTo(HEALTH * SHIELD_SHARE * oneSided, within(0.5f));
        });
    }

    @Test
    void asMuchOfBothTypesLeavesItWithoutAShield() {
        List<DefinedEnemyMob> others = this.others();

        others.getFirst().doDamage(LETHAL);
        others.getLast().doDamage(Damage.magic(LETHAL.amount()));
        this.tick(1);

        assertThat(this.shields()).isEmpty();
    }

    @Test
    void theNextOfThemCountFromNothing() {
        this.others().forEach(this::kill);
        this.tick(PERIOD);

        this.others().forEach(other -> other.doDamage(Damage.magic(LETHAL.amount())));
        this.tick(1);

        assertThat(this.shields()).singleElement().satisfies(shield -> {
            assertThat(shield.restrictedTo()).isEqualTo(Optional.of(DamageType.MAGIC));
            assertThat(shield.max()).isEqualTo(HEALTH * SHIELD_SHARE, within(0.5f));
        });
    }

    @Test
    void nothingOnItRunsWhileItIsAway() {
        this.others().forEach(this::kill);
        this.tick(1);
        this.master.applyEffect(Effect.priority(3 * PERIOD, DamageSink.none()));
        this.tick(PERIOD - 1);

        this.tick(10 * PERIOD);
        this.others().forEach(this::kill);
        this.tick(1);

        assertThat(this.master.hasEffect(EffectKind.PRIORITY)).isTrue();
    }

    private List<DefinedEnemyMob> others() {
        return this.master.appearance().errand().sent().stream().filter(other -> !other.isDead()).toList();
    }

    private List<ShareState> shields() {
        return this.master.inspect().effects().stream().filter(effect -> effect.kind() == EffectKind.SHIELD)
                .flatMap(effect -> effect.shares().stream()).toList();
    }

    private void kill(DefinedEnemyMob other) {
        other.doDamage(LETHAL);
    }

    private void tick(int ticks) {
        EnemyFixtures.tickEnemies(this.world, this.time + 1, this.time + ticks);
        this.time += ticks;
    }
}
