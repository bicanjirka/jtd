package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.effect.DazeTemplate;
import td.effect.Effect;
import td.effect.EffectKind;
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
    private static final int STOPPED = 60;
    private static final int IMPACT = 40;

    private final GameWorld world = onWalledLane();
    private int time;

    @Test
    void aDazeLandsNeitherWhileItWalksNorWhileItsHideHolds() {
        DefinedEnemyMob walking = this.chargerAt(100, 1f, 0f);
        DefinedEnemyMob charging = this.chargerAt(500, 1f, 0f);
        this.tick(walking);
        this.tick(charging);

        daze(walking, 10);
        daze(charging, 10);

        assertThat(walking.hasEffect(EffectKind.DAZED)).isFalse();
        assertThat(charging.hasEffect(EffectKind.DAZED)).isFalse();
    }

    @Test
    void aDazeOnceItsHideIsBrokenStopsTheRunAndThatWallStandsForGood() {
        DefinedEnemyMob charger = this.chargerAt(500, 1f, 0f);
        this.tick(charger);
        breakHide(charger);
        this.tick(charger);

        daze(charger, 6);
        this.tick(charger);

        assertThat(charger.mechanics().find(MobWallCharge.class).orElseThrow().run()).isEmpty();
        this.tickUntilGone(charger);
        assertThat(this.world.level().laneAt(0).breaches()).isEmpty();
    }

    @Test
    void stoppedItStandsTheRulesTimeWhateverItsTenacity() {
        for (float tenacity : new float[] {0f, 100f}) {
            DefinedEnemyMob charger = this.chargerAt(500, 1f, tenacity);
            this.tick(charger);
            breakHide(charger);
            this.tick(charger);
            daze(charger, 6);
            this.tick(charger);

            int stood = this.ticksDazed(charger);

            assertThat(stood).describedAs("at tenacity %s", tenacity).isBetween(STOPPED - 1, STOPPED + 1);
        }
    }

    @Test
    void aChargeGrowsByItsWalkEachSecondUpToFourTimesIt() {
        DefinedEnemyMob charger = this.chargerAt(405, 1f, 0f);

        this.tick(charger);
        float first = charger.getSpeed();
        this.ticks(charger, 9);
        float tenth = charger.getSpeed();
        this.ticks(charger, 90);

        assertThat(first).isCloseTo(1f + 1f / TickRate.TICKS_PER_SECOND, within(1e-4f));
        assertThat(tenth).isCloseTo(1f + 10f / TickRate.TICKS_PER_SECOND, within(1e-4f));
        assertThat(charger.getSpeed()).isCloseTo(4f, within(1e-4f));
    }

    @Test
    void breakingTheHideDropsTheChargeBackToItsWalk() {
        DefinedEnemyMob charger = this.chargerAt(405, 1f, 0f);
        this.ticks(charger, 30);

        breakHide(charger);
        this.tick(charger);

        assertThat(charger.getSpeed()).isCloseTo(1f + 1f / TickRate.TICKS_PER_SECOND, within(1e-4f));
    }

    @Test
    void aChillChangesNothingWhileItChargesAndSlowsItAfter() {
        DefinedEnemyMob charger = this.chargerAt(401, 1f, 0f);
        chill(charger);
        this.ticks(charger, 30);
        float charging = charger.getSpeed();
        chill(charger);

        this.tickUntilPast(charger, WALL);
        this.ticks(charger, IMPACT + 2);
        chill(charger);
        this.tick(charger);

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
        later.doDamage(Damage.physical(points(HEALTH * 0.6f)));
        this.tick(first);
        this.tick(later);

        first.doDamage(Damage.physical(points(HEALTH * HIDE) - 1));
        later.doDamage(Damage.physical(points(HEALTH * LATER_HIDE) - 1));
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
        this.tick(charger);

        charger.doDamage(Damage.physical(points(HEALTH * 2)));
        this.tickUntilGone(charger);

        assertThat(this.world.level().laneAt(0).breaches()).isEmpty();
    }

    @Test
    void aWallAlreadyDownIsNotCharged() {
        DefinedEnemyMob charger = this.chargerAt(500, 10f, 0f);
        LaneBreaks.open(this.world, EnemyFixtures.plainMob(this.world, 1, 0), this.world.level().laneAt(0).standing().getFirst());

        this.tick(charger);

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
                .withMechanics(List.of(new WallChargeRule(List.of(HIDE, LATER_HIDE), STOPPED, IMPACT)))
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
        mob.doDamage(Damage.physical(points(HEALTH * LATER_HIDE)));
    }

    private static int points(float points) {
        return Math.round(points * 100);
    }

    private void tick(DefinedEnemyMob mob) {
        this.time++;
        mob.doTick(this.time);
    }

    private void ticks(DefinedEnemyMob mob, int count) {
        for (int i = 0; i < count; i++) {
            this.tick(mob);
        }
    }

    private void tickUntilPast(DefinedEnemyMob mob, double distance) {
        int from = this.time;
        while (mob.mechanics().find(MobWallCharge.class).orElseThrow().ended().isEmpty() && this.time - from < 2000) {
            this.tick(mob);
        }
        assertThat(mob.motion().distance()).isGreaterThanOrEqualTo(distance - 1);
    }

    /** @return for how many ticks from now it stays Dazed */
    private int ticksDazed(DefinedEnemyMob mob) {
        int from = this.time;
        while (mob.hasEffect(EffectKind.DAZED) && this.time - from < 2000) {
            this.tick(mob);
        }
        return this.time - from;
    }

    /** @return how many ticks it took to be gone, leaked or dead */
    private int tickUntilGone(DefinedEnemyMob mob) {
        int from = this.time;
        while (!mob.isDead() && this.time - from < 4000) {
            this.tick(mob);
        }
        return this.time - from;
    }
}
