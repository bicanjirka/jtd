package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardGeometry;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.MobMoments.Moment;
import td.fixtures.EnemyFixtures;
import td.fixtures.LevelFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.world.GameWorld;
import td.world.RecordingGameHost;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class DefinedEnemyMobTest {

    private static GameWorld newContext() {
        return WorldFixtures.newWorldOnBoard(1, 1001, 1001);
    }

    @Test
    void enemyWithZeroDelayIsActiveImmediately() {
        GameWorld context = newContext();

        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);

        assertThat(enemy.validTarget()).isTrue();
    }

    @Test
    void enemyStaysInactiveUntilItsDelayElapses() {
        EnemyDefinition plain = EnemyFixtures.simpleDefinition("plain");
        SpawnParameters oneSlotBack = SpawnParameters.atSlot(1, plain.baseSpeed(), 50, 3);
        EnemyMob enemy = new DefinedEnemyMob(plain, newContext(), oneSlotBack, Rank.GRUNT);
        boolean activeAtOnce = enemy.validTarget();
        for (int t = 1; t < oneSlotBack.delayTicks(); t++) {
            enemy.doTick(t);
        }
        boolean activeJustBefore = enemy.validTarget();

        enemy.doTick(oneSlotBack.delayTicks());

        assertThat(activeAtOnce).isFalse();
        assertThat(activeJustBefore).isFalse();
        assertThat(enemy.validTarget()).isTrue();
    }

    @Test
    void lethalDamageKillsTheEnemyAndCreditsThePlayer() {
        RecordingGameHost host = new RecordingGameHost();
        GameWorld context = WorldFixtures.newWorldOnBoard(host, 1, 1001, 1001);

        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 7);
        assertThat(enemy.getHealth()).isEqualTo(5000);

        enemy.doDamage(Damage.physical(5000));

        assertThat(enemy.validTarget()).isFalse();
        assertThat(context.economy().getScore()).isEqualTo(7);
        assertThat(context.economy().getCredits()).isEqualTo(7);
        assertThat(context.enemies().aliveCount()).isZero();
    }

    @Test
    void aBossKillPaysItsBountyAndScoresItsOwnScore() {
        GameWorld context = WorldFixtures.newWorldOnBoard(new RecordingGameHost(), 1, 1001, 1001);
        EnemyDefinition boss = RankedEnemy.unique(EnemyFixtures.simpleDefinition("warlord").withHealthAndPrice(50, 7), 100)
                .definitionFor(Rank.BOSS);
        EnemyMob enemy = EnemyFixtures.liveMob(context, boss, Rank.BOSS);

        enemy.doDamage(Damage.physical(5000));

        assertThat(context.economy().getCredits()).isEqualTo(7);
        assertThat(context.economy().getScore()).isEqualTo(2 * 100);
    }

    @Test
    void anAlreadyDeadEnemyDamagedAgainDoesNotPayTheBountyTwice() {
        RecordingGameHost host = new RecordingGameHost();
        GameWorld context = WorldFixtures.newWorldOnBoard(host, 1, 1001, 1001);

        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 7);
        enemy.doDamage(Damage.physical(5000));
        enemy.doDamage(Damage.physical(5000));

        assertThat(context.economy().getScore()).isEqualTo(7);
        assertThat(context.economy().getCredits()).isEqualTo(7);
        assertThat(context.enemies().aliveCount()).isZero();
    }

    @Test
    void nonLethalDamageReducesHealthWithoutKilling() {
        GameWorld context = newContext();
        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);

        enemy.doDamage(Damage.physical(2000));

        assertThat(enemy.getHealth()).isEqualTo(3000);
        assertThat(enemy.validTarget()).isTrue();
    }

    @Test
    void aBrokenShieldLetsTheRestOfTheHitThrough() {
        GameWorld context = newContext();
        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);
        assertThat(enemy.getHealth()).isEqualTo(5000);
        enemy.applyEffect(Effect.shield(400f, 5, DamageSink.none()));

        Damage landed = enemy.doDamage(Damage.physical(1000));

        assertThat(landed).isEqualTo(Damage.physical(600));
        assertThat(enemy.getHealth()).isEqualTo(4400);
        assertThat(enemy.hasEffect(EffectKind.SHIELD)).isFalse();
    }

    @Test
    void aShieldHoldsAHitBeforeArmorAndArmorCutsOnlyWhatGetsPast() {
        EnemyDefinition armored = EnemyFixtures.simpleDefinition("armored").withArmor(100f);
        DefinedEnemyMob enemy = EnemyFixtures.liveMob(newContext(), armored);
        enemy.applyEffect(Effect.shield(300f, 100, DamageSink.none()));

        HitResult hit = enemy.takeHit(Damage.physical(1000), AttackProfile.none());

        assertThat(hit.absorbed()).isEqualTo(300);
        assertThat(hit.landed()).isEqualTo(EnemyFixtures.landedThrough(armored, Damage.physical(700)));
    }

    @Test
    void lowSpiritMakesAShieldHoldLessOfAHitAndLetsTheRestThrough() {
        GameWorld context = newContext();
        DefinedEnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);
        enemy.applyEffect(Effect.sickened(50));
        enemy.applyEffect(Effect.shield(400f, 100, DamageSink.none()));

        HitResult hit = enemy.takeHit(Damage.physical(300), AttackProfile.none());

        assertThat(hit.absorbed()).isEqualTo(200);
        assertThat(hit.landed()).isEqualTo(Damage.physical(100));
        assertThat(enemy.hasEffect(EffectKind.SHIELD)).isFalse();
    }

    @Test
    void damageOverTimeGoesPastAShieldToHealth() {
        GameWorld context = newContext();
        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);
        enemy.applyEffect(Effect.shield(400f, 100, DamageSink.none()));

        HitResult tick = enemy.takeHit(Damage.magic(300), AttackProfile.none().asPeriodic());

        assertThat(tick.absorbed()).isZero();
        assertThat(tick.landed()).isEqualTo(Damage.magic(300));
    }

    @Test
    void aShadowHitGoesPastShieldsAndInsulationButNotMagicResist() {
        GameWorld context = newContext();
        EnemyMob enemy = EnemyFixtures.liveMob(context, EnemyFixtures.simpleDefinition("warded")
                .withHealthAndPrice(500, 3).withInsulation(5f).withMagicResist(50f));
        EnemyMob plain = EnemyFixtures.liveMob(context, EnemyFixtures.simpleDefinition("open")
                .withHealthAndPrice(500, 3).withMagicResist(50f));
        enemy.applyEffect(Effect.shield(5000f, 100, DamageSink.none()));

        HitResult shadow = enemy.takeHit(Damage.magic(1000), AttackProfile.none().asShadow());
        HitResult open = plain.takeHit(Damage.magic(1000), AttackProfile.none());

        assertThat(shadow.absorbed()).isZero();
        assertThat(shadow.landed()).isEqualTo(open.landed());
    }

    @Test
    void oneTickAdvancesTheEnemyBySpeedPixelsAlongTheCurrentSegment() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(1, 0, 100)); // one straight segment, 100px long at scale 1

        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);
        assertThat(enemy.getX()).isEqualTo(0.0);
        assertThat(enemy.getY()).isEqualTo(0.0);

        enemy.doTick(1);

        assertThat(enemy.getX()).isCloseTo(enemy.getSpeed(), within(1e-9));
        assertThat(enemy.getY()).isEqualTo(0.0);
    }

    /** Movement is by arc length, so a segment's crossing time scales with its length. */
    @Test
    void crossingASegmentTwiceAsLongTakesRoughlyTwiceAsManyTicks() {
        GameWorld context = newContext();
        // a trailing 1px leg so x=30 is reached strictly before the path wraps back to 0
        context.setPath(LevelFixtures.straightPath(1, 0, 10, 30, 31));

        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);

        int tick = 0;
        while (enemy.getX() < 10.0) {
            tick++;
            enemy.doTick(tick);
        }
        int ticksForFirstSegment = tick;

        while (enemy.getX() < 30.0) {
            tick++;
            enemy.doTick(tick);
        }
        int ticksForSecondSegment = tick - ticksForFirstSegment;

        assertThat(Math.abs(ticksForSecondSegment - 2 * ticksForFirstSegment)).isLessThanOrEqualTo(1);
    }

    @Test
    void aCriticalHitIsCapturedOnTheMobsOwnNextDoTickNotSynchronouslyInDoDamage() {
        GameWorld context = newContext();
        DefinedEnemyMob mob = EnemyFixtures.plainMob(context, 50, 3);

        mob.doDamage(Damage.physical(100), AttackProfile.critChance(1f));

        assertThat(mob.moments().ticksSince(Moment.CRITICAL_HIT, 0)).isEmpty();

        mob.doTick(1);

        assertThat(mob.moments().ticksSince(Moment.CRITICAL_HIT, 1)).hasValue(0);
        assertThat(mob.moments().ticksSince(Moment.CRITICAL_HIT, 2)).hasValue(1);
    }

    @Test
    void aNonCriticalHitLeavesNoCriticalHitMoment() {
        GameWorld context = newContext();
        DefinedEnemyMob mob = EnemyFixtures.plainMob(context, 50, 3);

        mob.doDamage(Damage.physical(100));
        mob.doTick(1);

        assertThat(mob.moments().ticksSince(Moment.CRITICAL_HIT, 1)).isEmpty();
    }

    @Test
    void previousPositionTracksOneTickBehindCurrentPosition() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(10, 0, 10));
        DefinedEnemyMob mob = EnemyFixtures.plainMob(context, 50, 3);

        assertThat(mob.appearance().prevX()).isEqualTo(mob.getX());
        assertThat(mob.appearance().prevY()).isEqualTo(mob.getY());
        double spawnX = mob.getX();
        double spawnY = mob.getY();

        mob.doTick(1);

        assertThat(mob.appearance().prevX()).isEqualTo(spawnX);
        assertThat(mob.appearance().prevY()).isEqualTo(spawnY);
        assertThat(mob.getX()).isNotEqualTo(spawnX);
    }

    @Test
    void reachingTheEndOfThePathSnapsRatherThanInterpolatingAcrossTheBoard() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(10, 0, 1));
        int initialLives = context.economy().getLives();

        DefinedEnemyMob mob = EnemyFixtures.plainMob(context, 10, 3);
        int tick = 0;
        while (context.economy().getLives() == initialLives) {
            tick++;
            mob.doTick(tick);
        }

        // wrapping to the start is a teleport; prev must not span the board
        assertThat(mob.appearance().prevX()).isEqualTo(mob.getX());
        assertThat(mob.appearance().prevY()).isEqualTo(mob.getY());
    }

    @Test
    void enemyReachingEndOfPathDespawnsPermanentlyInsteadOfLoopingBackForABounty() {
        RecordingGameHost host = new RecordingGameHost();
        GameWorld context = WorldFixtures.newWorldOnBoard(host, 1, 1001, 1001);
        context.setPath(LevelFixtures.straightPath(10, 0, 1));
        int creditsBeforeLeak = context.economy().getCredits();

        EnemyMob enemy = EnemyFixtures.plainMob(context, 10, 3);
        for (int i = 1; i <= 100; i++) {
            enemy.doTick(i);
        }

        assertThat(enemy.isDead()).isTrue();
        assertThat(context.economy().getCredits()).isEqualTo(creditsBeforeLeak);

        enemy.doDamage(Damage.physical(1000));
        assertThat(context.economy().getCredits()).isEqualTo(creditsBeforeLeak);
    }

    @Test
    void aPriceZeroEnemyLeakingCostsTheLifeButNoScore() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(10, 0, 1));
        int initialLives = context.economy().getLives();
        int initialScore = context.economy().getScore();

        EnemyMob enemy = EnemyFixtures.plainMob(context, 10, 0);
        for (int i = 1; i <= 100; i++) {
            enemy.doTick(i);
        }

        assertThat(enemy.isDead()).isTrue();
        assertThat(context.economy().getLives()).isEqualTo(initialLives - 1);
        assertThat(context.economy().getScore()).isEqualTo(initialScore);
    }

    @Test
    void anEnemySpawnedAtAnOffBoardPathPointStartsOffscreenAndWalksOntoTheBoard() {
        GameWorld context = newContext();
        context.setBoard(BoardGeometry.of(10, 5, 5));
        context.setPath(LevelFixtures.straightPath(10, -1, 4));

        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);

        assertThat(enemy.getX()).isNegative();
    }

    @Test
    void anEnemyDespawnsWhileStillVisiblyPastTheBoardsFarEdge() {
        GameWorld context = newContext();
        context.setBoard(BoardGeometry.of(10, 5, 5));
        context.setPath(LevelFixtures.straightPath(10, 0, 6));

        EnemyMob enemy = EnemyFixtures.plainMob(context, 10, 3);
        for (int i = 1; i <= 100; i++) {
            enemy.doTick(i);
        }

        assertThat(enemy.isDead()).isTrue();
        assertThat(enemy.getX()).isGreaterThan(context.getBoard().maxX());
    }

    @Test
    void anEnemyOnAPathKnowsWhereItWillStandAFewTicksFromNowAtItsCurrentPace() {
        GameWorld context = newContext();
        context.setPath(LevelFixtures.straightPath(1, 0, 500));
        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);
        enemy.doTick(1);
        double now = enemy.getX();

        Vec2 later = enemy.positionAfter(10);

        assertThat(later.x()).isEqualTo(now + 10 * enemy.getSpeed(), within(1e-6));
    }
}
