package td.enemy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.damage.DamageType;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyInspection.ShareState;
import td.fixtures.EnemyClock;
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
    private static final float SHIELD_SHARE = 0.2f;
    private static final Damage LETHAL = Damage.physical(Integer.MAX_VALUE / 2);

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private DefinedEnemyMob master;
    private final EnemyClock clock = EnemyClock.over(this.world);

    @BeforeEach
    void sendTwoInAMastersPlace() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("standIn").withBaseSpeed(2 * SPEED));
        this.master = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("master").withHealthAndPrice(HEALTH, 0)
                .withBaseSpeed(SPEED).withAbilities(List.of(new Ability(AbilityTerm.GUARD, new PeriodicTrigger(PERIOD),
                        new SendInPlaceAction(new SpawnEnemiesAction("standIn",
                                new AbilitySpawnShape(2, 0).withCastersHealth(THEIR_SHARE), false), 1f, SHIELD_SHARE)))));
        this.clock.tick(PERIOD);
    }

    @Test
    void aSenderIsBackOnlyOnceTheLastOfThoseInItsPlaceHasEnded() {
        this.kill(this.others().getFirst());
        this.clock.tick(1);
        boolean backBesideTheLast = this.master.validTarget();

        this.kill(this.others().getFirst());
        this.clock.tick(1);

        assertThat(backBesideTheLast).isFalse();
        assertThat(this.master.validTarget()).isTrue();
    }

    @Test
    void aSenderComesBackWhereTheLastOfThoseInItsPlaceEndedAndHasWalkedTheWayThere() {
        double leftAt = this.master.getX();
        DefinedEnemyMob behind = this.others().getFirst();
        this.kill(this.others().getLast());
        this.clock.tick(3 * PERIOD);

        this.kill(behind);
        this.clock.tick(1);

        assertThat(this.master.getX()).isCloseTo(behind.getX(), within((double) SPEED));
        assertThat(this.master.walkedWithin((leftAt + behind.getX()) / 2, 0, 1)).isTrue();
        assertThat(this.master.walkedWithin(leftAt / 2, 0, 1)).isTrue();
    }

    @Test
    void itsShieldTakesTheTypeThatHurtThemMoreAndHoldsItsWholeShareHoweverMixedTheDamage() {
        List<DefinedEnemyMob> others = this.others();

        others.forEach(other -> other.doDamage(Damage.physical(other.getHealth() * 2 / 5)));
        others.forEach(other -> other.doDamage(Damage.magic(LETHAL.amount())));
        this.clock.tick(1);

        assertThat(this.shields()).singleElement().satisfies(shield -> {
            assertThat(shield.restrictedTo()).isEqualTo(Optional.of(DamageType.MAGIC));
            assertThat(shield.max()).isEqualTo(HEALTH * SHIELD_SHARE, within(0.5f));
        });
    }

    @Test
    void asMuchOfBothTypesLeavesItWithoutAShield() {
        List<DefinedEnemyMob> others = this.others();

        others.getFirst().doDamage(LETHAL);
        others.getLast().doDamage(Damage.magic(LETHAL.amount()));
        this.clock.tick(1);

        assertThat(this.shields()).isEmpty();
    }

    @Test
    void theNextOfThemCountFromNothing() {
        this.others().forEach(this::kill);
        this.clock.tick(PERIOD);

        this.others().forEach(other -> other.doDamage(Damage.magic(LETHAL.amount())));
        this.clock.tick(1);

        assertThat(this.shields()).singleElement().satisfies(shield -> {
            assertThat(shield.restrictedTo()).isEqualTo(Optional.of(DamageType.MAGIC));
            assertThat(shield.max()).isEqualTo(HEALTH * SHIELD_SHARE, within(0.5f));
        });
    }

    @Test
    void nothingOnItRunsWhileItIsAway() {
        this.others().forEach(this::kill);
        this.clock.tick(1);
        this.master.applyEffect(Effect.priority(3 * PERIOD, DamageSink.none()));
        this.clock.tick(PERIOD - 1);

        this.clock.tick(10 * PERIOD);
        this.others().forEach(this::kill);
        this.clock.tick(1);

        assertThat(this.master.hasEffect(EffectKind.PRIORITY)).isTrue();
    }

    private List<DefinedEnemyMob> others() {
        return this.master.life().errand().sent().stream().filter(other -> !other.isDead()).toList();
    }

    private List<ShareState> shields() {
        return this.master.inspect().effects().stream().filter(effect -> effect.kind() == EffectKind.SHIELD)
                .flatMap(effect -> effect.shares().stream()).toList();
    }

    private void kill(DefinedEnemyMob other) {
        other.doDamage(LETHAL);
    }
}
