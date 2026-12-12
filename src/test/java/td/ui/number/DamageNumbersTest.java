package td.ui.number;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.DefinedEnemyMob;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.ui.render.DamageNumberDraw;
import td.ui.render.NumberSize;
import td.ui.render.NumberTint;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DamageNumbersTest {

    private static final AttackProfile HIT = AttackProfile.none();
    private static final AttackProfile PERIODIC = AttackProfile.none().asPeriodic();
    private static final double FRAME = 1 / 60.0;

    private final GameWorld world = WorldFixtures.newWorldOnBoard(32, 1001, 1001);
    private final DamageNumbers numbers = new DamageNumbers(this.world.hitFeed());
    private double now;

    private List<DamageNumberDraw> frame() {
        this.now += FRAME;
        return this.numbers.next(this.world.getBoard().scale(), 1.0, this.now);
    }

    private List<DamageNumberDraw> frameAfter(double seconds) {
        this.now += seconds;
        return this.numbers.next(this.world.getBoard().scale(), 1.0, this.now);
    }

    private DefinedEnemyMob watchedMob(int healthPoints) {
        this.numbers.setMode(DamageNumberMode.ALL);
        this.frame();
        return EnemyFixtures.plainMob(this.world, healthPoints, 1);
    }

    private static Damage points(DamageType type, float points) {
        return Damage.of(type, DamageUnits.ofPoints(points));
    }

    @Test
    void theNumberOverAnEnemyIsWhatTheHitWasWorth() {
        DefinedEnemyMob mob = this.watchedMob(1000);

        mob.takeHit(points(DamageType.MAGIC, 37), HIT);

        List<DamageNumberDraw> drawn = this.frame();
        assertThat(drawn).hasSize(1);
        assertThat(drawn.getFirst().value()).isEqualTo(37);
        assertThat(drawn.getFirst().tint()).isEqualTo(NumberTint.MAGIC);
    }

    @Test
    void theKillingBlowsNumberCountsItsOverkill() {
        DefinedEnemyMob mob = this.watchedMob(100);

        mob.takeHit(points(DamageType.PHYSICAL, 150), HIT);

        assertThat(this.frame()).extracting(DamageNumberDraw::value).containsExactly(150);
    }

    @Test
    void aShieldedHitShowsTheShieldsShareInItsOwnSmallerNumber() {
        DefinedEnemyMob mob = this.watchedMob(1000);
        mob.applyEffect(Effect.shield(DamageUnits.ofPoints(300), 100, DamageSink.none()));

        mob.takeHit(points(DamageType.PHYSICAL, 400), HIT);

        List<DamageNumberDraw> drawn = this.frame();
        assertThat(drawn).extracting(DamageNumberDraw::value, DamageNumberDraw::size, DamageNumberDraw::tint)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(100, NumberSize.REGULAR, NumberTint.PHYSICAL),
                        org.assertj.core.groups.Tuple.tuple(300, NumberSize.SMALL, NumberTint.SHIELD));
    }

    @Test
    void aCritsNumberIsTheLargeOne() {
        DefinedEnemyMob mob = this.watchedMob(1000);

        mob.takeHit(new Damage(DamageUnits.ofPoints(20), DamageType.PHYSICAL, true), HIT);

        assertThat(this.frame()).extracting(DamageNumberDraw::size).containsExactly(NumberSize.LARGE);
    }

    @Test
    void aCounterShowsAllThePeriodicDamageSinceItBegan() {
        DefinedEnemyMob mob = this.watchedMob(1000);

        List<DamageNumberDraw> drawn = List.of();
        for (int tick = 0; tick < 6; tick++) {
            mob.takeHit(points(DamageType.PHYSICAL, 2.5f), PERIODIC);
            drawn = this.frame();
        }

        assertThat(drawn).extracting(DamageNumberDraw::value).containsExactly(15);
    }

    @Test
    void aCounterTakesTheColourOfTheTypeThatDealtMost() {
        DefinedEnemyMob mob = this.watchedMob(1000);

        mob.takeHit(points(DamageType.MAGIC, 6), PERIODIC);
        mob.takeHit(points(DamageType.PHYSICAL, 4), PERIODIC);
        List<NumberTint> mostlyMagic = this.frame().stream().map(DamageNumberDraw::tint).toList();
        mob.takeHit(points(DamageType.PHYSICAL, 4), PERIODIC);
        List<NumberTint> nowMostlyPhysical = this.frame().stream().map(DamageNumberDraw::tint).toList();

        assertThat(mostlyMagic).containsExactly(NumberTint.MAGIC);
        assertThat(nowMostlyPhysical).containsExactly(NumberTint.PHYSICAL);
    }

    @Test
    void aCounterThatLeftIsFollowedByOneThatStartsFromNothing() {
        DefinedEnemyMob mob = this.watchedMob(1000);
        mob.takeHit(points(DamageType.PHYSICAL, 40), PERIODIC);
        this.frame();
        double pastTheGap = DamageNumberTuning.defaults().value(DamageNumberKnob.GAP_SECONDS) + 0.1;
        this.frameAfter(pastTheGap);
        double pastItsRise = DamageNumberTuning.defaults().value(DamageNumberKnob.LIFE_SECONDS) + 0.1;
        this.frameAfter(pastItsRise);

        mob.takeHit(points(DamageType.PHYSICAL, 7), PERIODIC);

        assertThat(this.frame()).extracting(DamageNumberDraw::value).containsExactly(7);
    }

    @Test
    void offShowsNothingAndStopsWatchingTheFeed() {
        DefinedEnemyMob mob = this.watchedMob(1000);
        mob.takeHit(points(DamageType.PHYSICAL, 10), HIT);
        this.frame();

        this.numbers.setMode(DamageNumberMode.OFF);
        mob.takeHit(points(DamageType.PHYSICAL, 10), HIT);
        List<DamageNumberDraw> shown = this.frame();
        mob.takeHit(points(DamageType.PHYSICAL, 10), HIT);

        assertThat(shown).isEmpty();
        assertThat(this.world.hitFeed().drain().isNone()).isTrue();
    }
}
