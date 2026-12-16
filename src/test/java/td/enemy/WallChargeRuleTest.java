package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DazeTemplate;
import td.effect.Effect;
import td.effect.EffectKind;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Breach;
import td.path.Path;
import td.path.Vec2;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** A lane that turns into a straight from 400 to 1200 along it, with a wall at 800 barring a shortcut. */
class WallChargeRuleTest {

    private static final int HEALTH = 1000;
    private static final int WALL = 800;
    private static final float HIDE = 0.04f;
    private static final float LATER_HIDE = 0.2f;
    private static final int IMPACT = 40;

    private final GameWorld world = onWalledLane();
    private final EnemyClock clock = EnemyClock.over(this.world);

    @Test
    void aDazeLandsNeitherWhileItWalksNorWhileItsHideHolds() {
        DefinedEnemyMob walking = this.chargerAt(100, 1f, 0f);
        DefinedEnemyMob charging = this.chargerAt(500, 1f, 0f);
        this.clock.tick(1);

        daze(walking, 10);
        daze(charging, 10);

        assertThat(walking.hasEffect(EffectKind.DAZED)).isFalse();
        assertThat(charging.hasEffect(EffectKind.DAZED)).isFalse();
    }

    @Test
    void aDazeOnceItsHideIsBrokenStopsTheRunAndThatWallStandsForGood() {
        DefinedEnemyMob charger = this.chargerAt(500, 1f, 0f);
        this.clock.tick(1);
        breakHide(charger);
        this.clock.tick(1);

        daze(charger, 6);
        this.clock.tick(1);

        assertThat(charger.mechanics().find(MobWallCharge.class).orElseThrow().run()).isEmpty();
        this.tickUntilGone(charger);
        assertThat(this.world.level().laneAt(0).breaches()).isEmpty();
    }

    @Test
    void aChargeGrowsByItsWalkEachSecondUpToFourTimesIt() {
        DefinedEnemyMob charger = this.chargerAt(405, 1f, 0f);

        this.clock.tick(1);
        float first = charger.getSpeed();
        this.clock.tick(9);
        float tenth = charger.getSpeed();
        this.clock.tick(90);

        assertThat(first).isCloseTo(1f + 1f / TickRate.TICKS_PER_SECOND, within(1e-4f));
        assertThat(tenth).isCloseTo(1f + 10f / TickRate.TICKS_PER_SECOND, within(1e-4f));
        assertThat(charger.getSpeed()).isCloseTo(4f, within(1e-4f));
    }

    @Test
    void breakingTheHideDropsTheChargeBackToItsWalk() {
        DefinedEnemyMob charger = this.chargerAt(405, 1f, 0f);
        this.clock.tick(30);

        breakHide(charger);
        this.clock.tick(1);

        assertThat(charger.getSpeed()).isCloseTo(1f + 1f / TickRate.TICKS_PER_SECOND, within(1e-4f));
    }

    @Test
    void aChillChangesNothingWhileItChargesAndSlowsItAfter() {
        DefinedEnemyMob charger = this.chargerAt(401, 1f, 0f);
        chill(charger);
        this.clock.tick(30);
        float charging = charger.getSpeed();
        chill(charger);

        this.tickUntilPast(charger, WALL);
        this.clock.tick(IMPACT + 2);
        chill(charger);
        this.clock.tick(1);

        assertThat(charging).isCloseTo(1f + 30f / TickRate.TICKS_PER_SECOND, within(1e-4f));
        assertThat(charger.getSpeed()).isLessThan(1f);
    }

    @Test
    void goingThroughBringsTheWallDownAndLeavesItDazedTheImpactTime() {
        DefinedEnemyMob charger = this.chargerAt(500, 1f, 100f);

        this.tickUntilPast(charger, WALL);
        int stood = this.ticksDazed(charger);

        assertThat(this.world.level().laneAt(0).breaches()).extracting(Breach::by).containsExactly("charger");
        assertThat(stood).isBetween(IMPACT - 1, IMPACT + 1);
    }

    @Test
    void eachRunsHideIsThePhasesShareOfItsFullHealth() {
        DefinedEnemyMob first = this.chargerAt(500, 1f, 0f);
        DefinedEnemyMob later = this.chargerAt(500, 1f, 0f);
        later.doDamage(Damage.physical(DamageUnits.ofPoints(HEALTH * 0.6f)));
        this.clock.tick(1);

        first.doDamage(Damage.physical(DamageUnits.ofPoints(HEALTH * HIDE) - 1));
        later.doDamage(Damage.physical(DamageUnits.ofPoints(HEALTH * LATER_HIDE) - 1));
        boolean bothHeld = first.hasEffect(EffectKind.SHIELD) && later.hasEffect(EffectKind.SHIELD);
        first.doDamage(Damage.physical(2));
        later.doDamage(Damage.physical(2));

        assertThat(bothHeld).isTrue();
        assertThat(first.hasEffect(EffectKind.SHIELD)).isFalse();
        assertThat(later.hasEffect(EffectKind.SHIELD)).isFalse();
    }

    @Test
    void killedOnTheStraightItLeavesTheWallStanding() {
        DefinedEnemyMob charger = this.chargerAt(700, 10f, 0f);
        this.clock.tick(1);

        charger.doDamage(Damage.physical(DamageUnits.ofPoints(HEALTH * 2)));
        this.tickUntilGone(charger);

        assertThat(this.world.level().laneAt(0).breaches()).isEmpty();
    }

    @Test
    void aWallAlreadyDownIsNotCharged() {
        DefinedEnemyMob charger = this.chargerAt(500, 10f, 0f);
        LaneBreaks.open(this.world, EnemyFixtures.plainMob(this.world, 1, 0), this.world.level().laneAt(0).standing().getFirst());

        this.clock.tick(1);

        assertThat(charger.mechanics().find(MobWallCharge.class).orElseThrow().run()).isEmpty();
        assertThat(charger.getSpeed()).isEqualTo(10f);
    }

    private static GameWorld onWalledLane() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        world.setPath(new Path(List.of(new Vec2(0, 100), new Vec2(200, 100), new Vec2(200, 300), new Vec2(1000, 300),
                new Vec2(1000, 400), new Vec2(0, 400))));
        world.changeLane(0, world.level().laneAt(0).withShortcut(WALL, 1700));
        world.economy().startEconomy(0, 100);
        return world;
    }

    /** One that charges, in its second phase from half its health: its hide is then the second share. */
    private DefinedEnemyMob chargerAt(double distance, float speed, float tenacity) {
        EnemyDefinition definition = EnemyFixtures.simpleDefinition("charger").withHealthAndPrice(HEALTH, 0).withBaseSpeed(speed)
                .withTenacity(tenacity)
                .withTraits(List.of(new ChargeSpeedTrait(1f, 4f), new UnspurredImmunityTrait(EffectKind.DAZED),
                        new ShieldedImmunityTrait(TraitTerm.UNSTOPPABLE, Set.of(EffectKind.DAZED))))
                .withMechanics(List.of(new WallChargeRule(List.of(HIDE, LATER_HIDE), IMPACT)))
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm()).withoutPause());
        DefinedEnemyMob charger = EnemyFixtures.liveMob(this.world, definition);
        charger.jumpToDistance(distance);
        return charger;
    }

    private static void daze(DefinedEnemyMob mob, int ticks) {
        mob.applyEffect(new DazeTemplate(ticks).toEffect(_ -> {
        }));
    }

    private static void chill(DefinedEnemyMob mob) {
        mob.applyEffect(Effect.chill(0.5f, 400, _ -> {
        }));
    }

    private static void breakHide(DefinedEnemyMob mob) {
        mob.doDamage(Damage.physical(DamageUnits.ofPoints(HEALTH * LATER_HIDE)));
    }

    private void tickUntilPast(DefinedEnemyMob mob, double distance) {
        int from = this.clock.now();
        while (mob.mechanics().find(MobWallCharge.class).orElseThrow().ended().isEmpty() && this.clock.now() - from < 2000) {
            this.clock.tick(1);
        }
        assertThat(mob.motion().distance()).isGreaterThanOrEqualTo(distance - 1);
    }

    /** @return for how many ticks from now it stays Dazed */
    private int ticksDazed(DefinedEnemyMob mob) {
        int from = this.clock.now();
        while (mob.hasEffect(EffectKind.DAZED) && this.clock.now() - from < 2000) {
            this.clock.tick(1);
        }
        return this.clock.now() - from;
    }

    /** @return how many ticks it took to be gone, leaked or dead */
    private int tickUntilGone(DefinedEnemyMob mob) {
        int from = this.clock.now();
        while (!mob.isDead() && this.clock.now() - from < 4000) {
            this.clock.tick(1);
        }
        return this.clock.now() - from;
    }
}
