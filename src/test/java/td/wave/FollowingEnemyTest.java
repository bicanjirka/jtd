package td.wave;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.DefinedEnemyMob;
import td.enemy.FloorErrands;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Slow and fast enemies sent on a straight lane, a slot of spacing worth {@link #SLOT} pixels. */
class FollowingEnemyTest {

    private static final double SLOT = 20;
    private static final float SLOW = 1f;
    private static final float FAST = 4f;
    private static final int ALL_ENTERED = 100;
    private static final int LATER = 60;
    private static final Damage LETHAL = Damage.physical(Integer.MAX_VALUE / 2);

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final EnemyClock clock = EnemyClock.over(this.world);

    FollowingEnemyTest() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("plodder").withBaseSpeed(SLOW));
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("quick").withBaseSpeed(FAST));
    }

    @Test
    void aFasterFollowerKeepsTheDistanceItWasSentAtSpacersIncluded() {
        List<DefinedEnemyMob> sent = this.sent("plodder following quick 2 e following quick");

        this.clock.tick(LATER);

        assertThat(gap(sent.get(0), sent.get(1))).isCloseTo(SLOT, within(1e-3));
        assertThat(gap(sent.get(1), sent.get(2))).isCloseTo(3 * SLOT, within(1e-3));
    }

    @Test
    void theEnemyAfterAFollowerEntersAsFarBehindItAsAnyOther() {
        List<DefinedEnemyMob> sent = this.sent("plodder following quick plodder");

        assertThat(gap(sent.get(1), sent.get(2))).isCloseTo(SLOT, within((double) SLOW));
    }

    @Test
    void aFollowerLeftBehindComesUpAtItsOwnSpeedToItsPlaceAndNoFurther() {
        List<DefinedEnemyMob> sent = this.sent("plodder following quick");
        sent.get(1).applyEffect(Effect.freeze(LATER, DamageSink.none()));
        this.clock.tick(LATER);
        double before = sent.get(1).distanceToExit();
        double behind = gap(sent.get(0), sent.get(1));

        this.clock.tick(5);
        double walked = before - sent.get(1).distanceToExit();
        this.clock.tick(LATER);

        assertThat(behind).isGreaterThan(2 * SLOT);
        assertThat(walked).isCloseTo(5 * FAST, within((double) FAST));
        assertThat(gap(sent.get(0), sent.get(1))).isCloseTo(SLOT, within(1e-3));
    }

    @Test
    void aFollowerPastItsPlaceStandsUntilThePlaceComesUpToIt() {
        List<DefinedEnemyMob> sent = this.sent("plodder following quick");
        sent.get(0).setBack(LATER / 2);
        double at = sent.get(1).distanceToExit();

        this.clock.tick(5);
        double whileAhead = sent.get(1).distanceToExit();
        this.clock.tick(LATER);

        assertThat(whileAhead).isEqualTo(at);
        assertThat(gap(sent.get(0), sent.get(1))).isCloseTo(SLOT, within(1e-3));
    }

    @Test
    void onceItsLeadIsKilledItKeepsItsPlaceBehindTheOneThatLeadFollowed() {
        List<DefinedEnemyMob> sent = this.sent("plodder 2 following quick");
        sent.get(1).doDamage(LETHAL);

        this.clock.tick(LATER);

        assertThat(gap(sent.get(0), sent.get(2))).isCloseTo(2 * SLOT, within(1e-3));
    }

    @Test
    void withNobodyLeftToFollowItWalksAtItsOwnPaceHoweverTheyWent() {
        List<DefinedEnemyMob> sent = this.sent("plodder 2 following quick");
        sent.get(0).doDamage(LETHAL);
        this.world.enemies().remove(sent.get(1));
        double at = sent.get(2).distanceToExit();

        this.clock.tick(10);

        assertThat(at - sent.get(2).distanceToExit()).isCloseTo(10 * FAST, within(1e-3));
    }

    @Test
    void aLeadTheFloorTookIsLostForGoodAlsoOnceItIsBack() {
        List<DefinedEnemyMob> sent = this.sent("plodder following quick");
        FloorErrands.take(sent.get(0), 5);
        double at = sent.get(1).distanceToExit();

        this.clock.tick(LATER);

        assertThat(at - sent.get(1).distanceToExit()).isCloseTo(LATER * FAST, within(1e-3));
    }

    @Test
    void aLeadCarriedOffIsLostForGoodAlsoOnceItIsSetDown() {
        List<DefinedEnemyMob> sent = this.sent("plodder following quick");
        sent.get(0).carryBack(0, SLOT, SLOT / 2);
        double at = sent.get(1).distanceToExit();

        this.clock.tick(LATER);

        assertThat(at - sent.get(1).distanceToExit()).isCloseTo(LATER * FAST, within(1e-3));
    }

    @Test
    void theMembersOfAGroupFollowTheEnemyBeforeItAndNotEachOther() {
        List<DefinedEnemyMob> sent = this.sent("plodder column 3 following quick");
        sent.get(1).applyEffect(Effect.freeze(LATER, DamageSink.none()));
        double apart = gap(sent.get(0), sent.get(3));

        this.clock.tick(LATER - 1);

        assertThat(gap(sent.get(0), sent.get(1))).isGreaterThan(2 * SLOT);
        assertThat(gap(sent.get(0), sent.get(3))).isCloseTo(apart, within(1e-3)).isGreaterThan(SLOT);
    }

    /** What {@code script} sends, once all of it has entered. */
    private List<DefinedEnemyMob> sent(String script) {
        WaveContent content = WaveScript.parse("w" + (int) SLOT + " " + script, this.world.getEnemyCatalog());
        List<DefinedEnemyMob> sent = Stream.of(new Wave(this.world, content, 1L).spawn()).map(DefinedEnemyMob.class::cast).toList();
        EnemyFixtures.spawn(this.world, sent.toArray(new DefinedEnemyMob[0]));
        this.clock.tick(ALL_ENTERED);
        return sent;
    }

    private static double gap(DefinedEnemyMob ahead, DefinedEnemyMob behind) {
        return behind.distanceToExit() - ahead.distanceToExit();
    }
}
