package td.tower.sniper;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.DamageUnits;
import td.effect.ShieldTemplate;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.CastEnd;
import td.enemy.CastOutcome;
import td.enemy.CastTime;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.PeriodicTrigger;
import td.enemy.Rank;
import td.enemy.SelfTarget;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.stat.DisruptionPenalty;
import td.stat.TowerFreeze;
import td.tower.ComposedTower;
import td.tower.TowerModifiers;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityUnits;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneOwner;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Sniper's Tier III and IV: Pursuit after a target that left, Snap Shot at a cast, Long Shot across the board. */
class SniperSpellsTest {

    private static final int PURSUIT_SHOTS = 2;
    private static final int SNAP_COST = 2;
    private static final int LONG_COST = 5;
    private static final int AIM_TICKS = 10;
    private static final float LONG_DAMAGE = 3f;
    private static final float LINE_SHARE = 0.5f;
    private static final float LINE_WIDTH_CELLS = 0.3f;
    /** What the test adds to a Sniper's damage, in points: a whole number of hundredths, even after the factor. */
    private static final float BONUS_POINTS = 10f;
    /** The caster's cast comes every so many ticks and winds up for long enough to be shot at. */
    private static final int CAST_PERIOD = 5;
    private static final int WIND_UP = 30;
    /** Ticks enough for several reloads of a Sniper. */
    private static final int RELOADS = 400;

    /** Ticks the tower once at {@code from}; the next tick. */
    private static int ticks(ComposedTower<SniperTower> tower, int from) {
        tower.beginTick(from);
        tower.doTick(from);
        return from + 1;
    }

    /** Ticks {@code tower} until {@code enemy} is hit, or for as long as several reloads take; the next tick. */
    private static int ticksUntilHit(ComposedTower<SniperTower> tower, FakeEnemyMob enemy, int from) {
        int tick = from;
        while (enemy.hits().isEmpty() && tick < from + RELOADS) {
            tick = ticks(tower, tick);
        }
        return tick;
    }

    private static AbilityUnits fill(ComposedTower<SniperTower> tower) {
        return tower.abilities().getFirst().bar().fill();
    }

    private static LongShot longShot() {
        return new LongShot(AIM_TICKS, LONG_DAMAGE, LINE_SHARE, LINE_WIDTH_CELLS);
    }

    /** A Sniper that pursues, a target in its range it picks first, and another it would pick next. */
    private record Chase(GameWorld world, ComposedTower<SniperTower> tower, FakeEnemyMob leaver, FakeEnemyMob other) {

        static Chase begun() {
            GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
            ComposedTower<SniperTower> tower = TowerFixtures.sniperBringing(world, 3, 3,
                    () -> new PursuitMechanic(PURSUIT_SHOTS));
            float half = tower.getRangeReal() / 2;
            FakeEnemyMob leaver = FakeEnemyMob.at(tower.getX() + half, tower.getY()).withProgression(900);
            FakeEnemyMob other = FakeEnemyMob.at(tower.getX() - half, tower.getY()).withProgression(100);
            world.enemies().setEnemies(new EnemyMob[]{leaver, other});
            return new Chase(world, tower, leaver, other);
        }

        /** Its target walks out of range once it has been hit, and the pursuit's first shot lands; the next tick. */
        int walkOut() {
            int tick = ticksUntilHit(this.tower, this.leaver, 1);
            this.leaver.moveTo(this.tower.getX() + this.tower.getRangeReal() * 2, this.tower.getY());
            for (int end = tick + RELOADS; this.leaver.hits().size() < 2 && tick < end; ) {
                tick = ticks(this.tower, tick);
            }
            return tick;
        }
    }

    @Test
    void pursuitShootsATargetThatWalkedOutOfRangeItsExtraShotsBeforeAnyOtherAndThenLetsItGo() {
        Chase chase = Chase.begun();
        int tick = chase.walkOut();
        boolean otherHitWhilePursued = false;

        for (int end = tick + RELOADS; tick < end; ) {
            tick = ticks(chase.tower(), tick);
            otherHitWhilePursued |= chase.tower().kind().pursued().isPresent() && !chase.other().hits().isEmpty();
        }

        assertThat(chase.leaver().hits()).hasSize(1 + PURSUIT_SHOTS);
        assertThat(otherHitWhilePursued).isFalse();
        assertThat(chase.other().hits()).isNotEmpty();
    }

    @Test
    void aPursuitEndsWhenItsEnemyHidesOrDiesOrItsTowerFreezesAndIsNotTakenUpAgain() {
        Chase hiding = Chase.begun();
        int hid = hiding.walkOut();
        hiding.leaver().hide();
        Chase dying = Chase.begun();
        int died = dying.walkOut();
        dying.leaver().invalidate();
        Chase frozen = Chase.begun();
        int froze = frozen.walkOut();
        frozen.world().towerFreezes().freeze(frozen.tower().origin(), TowerFreeze.onPicked(0, 0, froze, froze + 1));

        for (int i = 0; i < RELOADS; i++) {
            hid = ticks(hiding.tower(), hid);
            died = ticks(dying.tower(), died);
            froze = ticks(frozen.tower(), froze);
        }

        assertThat(List.of(hiding, dying, frozen)).allSatisfy(chase -> {
            assertThat(chase.tower().kind().pursued()).isEmpty();
            assertThat(chase.leaver().hits()).hasSize(2);
            assertThat(chase.other().hits()).isNotEmpty();
        });
    }

    /** A mob of the world that, every so often, winds up a cast that holds it still. */
    private static DefinedEnemyMob caster(GameWorld world) {
        Ability guard = new Ability(AbilityTerm.GUARD, new PeriodicTrigger(CAST_PERIOD),
                new ApplyEffectAction(new ShieldTemplate(1f, WIND_UP), new SelfTarget())).withCast(CastTime.focused(WIND_UP));
        return EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("caster").withHealthAndPrice(100_000, 1)
                .withAbilities(List.of(guard)));
    }

    private static ComposedTower<SniperTower> snapper(GameWorld world, int cellX) {
        return snapper(world, cellX, SNAP_COST);
    }

    private static ComposedTower<SniperTower> snapper(GameWorld world, int cellX, int cost) {
        return TowerFixtures.sniperBringing(world, cellX, 1, () -> new SnapShotMechanic(cost));
    }

    /** Whether a spell's shot of {@code tower} is on its way. */
    private static boolean castShotFlies(ComposedTower<SniperTower> tower) {
        return tower.kind().bulletsInFlight().stream().anyMatch(bullet -> bullet.shot().cast());
    }

    /** One tick of the world: its enemies first, then {@code towers}, as the engine runs them. */
    private static void tickAll(GameWorld world, int tick, List<ComposedTower<SniperTower>> towers) {
        EnemyFixtures.tickEnemies(world, tick, tick);
        towers.forEach(tower -> ticks(tower, tick));
    }

    /**
     * Ticks the world from {@code from} until {@code mob} starts a cast, the enemies of that tick included but not
     * {@code towers}; that tick.
     */
    private static int untilItCasts(GameWorld world, DefinedEnemyMob mob, int from,
                                    List<ComposedTower<SniperTower>> towers) {
        int tick = from;
        EnemyFixtures.tickEnemies(world, tick, tick);
        while (mob.moments().casting().windUp().isEmpty() && tick < from + RELOADS) {
            int done = tick;
            towers.forEach(tower -> ticks(tower, done));
            tick++;
            EnemyFixtures.tickEnemies(world, tick, tick);
        }
        return tick;
    }

    private static CastOutcome lastCast(DefinedEnemyMob mob, int tick) {
        return mob.moments().casting().endedWithin(tick, tick).map(CastEnd::outcome).orElseThrow();
    }

    @Test
    void aChargedSnapShotWaitsForACastPaysOnlyWhenItFiresAndBreaksTheCast() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob mob = caster(world);
        ComposedTower<SniperTower> tower = snapper(world, 1);
        tower.fillAbilityBars();
        int tick = untilItCasts(world, mob, 1, List.of(tower));
        AbilityUnits beforeTheCast = fill(tower);

        ticks(tower, tick);
        AbilityUnits afterTheSnap = fill(tower);
        while (mob.moments().casting().windUp().isPresent() && tick < RELOADS) {
            tickAll(world, ++tick, List.of(tower));
        }

        assertThat(beforeTheCast).isEqualTo(AbilityUnits.whole(5));
        assertThat(afterTheSnap).isEqualTo(AbilityUnits.whole(5 - SNAP_COST));
        assertThat(lastCast(mob, tick)).isEqualTo(CastOutcome.BROKEN);
    }

    @Test
    void anUnchargedSnapShotLetsACastRun() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob mob = caster(world);
        ComposedTower<SniperTower> tower = snapper(world, 1);
        int tick = untilItCasts(world, mob, 1, List.of(tower));
        ticks(tower, tick);

        while (mob.moments().casting().windUp().isPresent() && tick < RELOADS) {
            tickAll(world, ++tick, List.of(tower));
        }

        assertThat(lastCast(mob, tick)).isEqualTo(CastOutcome.RELEASED);
    }

    @Test
    void twoSnipersChargedAtOnceSpendOneChargeOnOneCast() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob mob = caster(world);
        ComposedTower<SniperTower> first = snapper(world, 1);
        ComposedTower<SniperTower> second = snapper(world, 2);
        first.fillAbilityBars();
        second.fillAbilityBars();
        int tick = untilItCasts(world, mob, 1, List.of(first, second));

        ticks(first, tick);
        ticks(second, tick);
        List<AbilityUnits> atTheCast = List.of(fill(first), fill(second));
        while (mob.moments().casting().windUp().isPresent() && tick < RELOADS) {
            tickAll(world, ++tick, List.of(first, second));
        }

        assertThat(atTheCast).containsExactlyInAnyOrder(AbilityUnits.whole(5), AbilityUnits.whole(5 - SNAP_COST));
        assertThat(List.of(fill(first), fill(second))).contains(AbilityUnits.whole(5));
        assertThat(lastCast(mob, tick)).isEqualTo(CastOutcome.BROKEN);
    }

    @Test
    void aSnapShotThatMissesItsCastLeavesItToAnotherChargedSniperWhichKeepsItsChargeWhileTheShotFlies() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob mob = caster(world);
        ComposedTower<SniperTower> blinded = snapper(world, 1, AbilityBar.CAPACITY);
        ComposedTower<SniperTower> second = snapper(world, 2, AbilityBar.CAPACITY);
        world.zones().add(Zone.blinding(blinded.getX(), blinded.getY(), BoardFixtures.SCALE / 2f, Zone.UNTIL_WAVE_END,
                DisruptionPenalty.blinding(1f), ZoneOwner.nobody()));
        blinded.fillAbilityBars();
        second.fillAbilityBars();
        int tick = untilItCasts(world, mob, 1, List.of(blinded, second));
        ticks(blinded, tick);
        ticks(second, tick);
        List<AbilityUnits> secondWhileTheShotFlies = new ArrayList<>();

        while (castShotFlies(blinded) && tick < RELOADS) {
            secondWhileTheShotFlies.add(fill(second));
            tickAll(world, ++tick, List.of(blinded, second));
        }
        while (mob.moments().casting().windUp().isPresent() && tick < RELOADS) {
            tickAll(world, ++tick, List.of(blinded, second));
        }

        assertThat(fill(blinded)).isEqualTo(AbilityUnits.none());
        assertThat(secondWhileTheShotFlies).isNotEmpty().containsOnly(AbilityUnits.whole(AbilityBar.CAPACITY));
        assertThat(lastCast(mob, tick)).isEqualTo(CastOutcome.BROKEN);
    }

    private static ComposedTower<SniperTower> longShooter(GameWorld world, Supplier<SniperMechanic> mechanic) {
        return TowerFixtures.sniperBringing(world, 2, 2, mechanic);
    }

    @Test
    void aLongShotSpendsItsChargeOnlyAsItFiresAfterItsAim() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
        ComposedTower<SniperTower> tower = longShooter(world, () -> new LongShotMechanic(LONG_COST, longShot()));
        FakeEnemyMob far = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 4, tower.getY());
        world.enemies().setEnemies(new EnemyMob[]{far});
        tower.fillAbilityBars();
        int tick = 1;
        for (int aimed = 1; aimed < AIM_TICKS; aimed++) {
            tick = ticks(tower, tick);
        }
        AbilityUnits whileAiming = fill(tower);
        boolean firedWhileAiming = !tower.kind().bulletsInFlight().isEmpty();

        ticks(tower, tick);

        assertThat(whileAiming).isEqualTo(AbilityUnits.whole(5));
        assertThat(firedWhileAiming).isFalse();
        assertThat(fill(tower)).isEqualTo(AbilityUnits.none());
        assertThat(tower.kind().bulletsInFlight()).extracting(Bullet::target).containsExactly(far);
    }

    @Test
    void aLongShotWhoseAimBreaksFiresNothingAndKeepsItsCharge() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
        ComposedTower<SniperTower> tower = longShooter(world, () -> new LongShotMechanic(LONG_COST, longShot()));
        FakeEnemyMob hides = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 4, tower.getY()).withHealth(300);
        FakeEnemyMob dies = FakeEnemyMob.at(tower.getX(), tower.getY() + tower.getRangeReal() * 4).withHealth(200);
        world.enemies().setEnemies(new EnemyMob[]{hides, dies});
        tower.fillAbilityBars();
        int tick = ticks(tower, 1);
        boolean aimedAtTheHealthiest = tower.kind().longShotAim().filter(hides::equals).isPresent();
        hides.hide();
        tick = ticks(tower, ticks(tower, tick));
        boolean aimedAtTheNext = tower.kind().longShotAim().filter(dies::equals).isPresent();
        dies.invalidate();
        tick = ticks(tower, tick);
        FakeEnemyMob last = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 3, tower.getY() + tower.getRangeReal() * 3);
        world.enemies().setEnemies(new EnemyMob[]{hides, dies, last});
        tick = ticks(tower, tick);
        boolean aimedAtTheLast = tower.kind().longShotAim().filter(last::equals).isPresent();
        world.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, tick, tick + AIM_TICKS * 2));

        for (int i = 0; i < AIM_TICKS * 2; i++) {
            tick = ticks(tower, tick);
        }

        assertThat(aimedAtTheHealthiest).isTrue();
        assertThat(aimedAtTheNext).isTrue();
        assertThat(aimedAtTheLast).isTrue();
        assertThat(tower.kind().longShotAim()).isEmpty();
        assertThat(tower.kind().bulletsInFlight()).isEmpty();
        assertThat(fill(tower)).isEqualTo(AbilityUnits.whole(5));
    }

    /** A Long Shooter that cannot crit, its damage raised by {@code bonusPoints}. */
    private static ComposedTower<SniperTower> longShooterRaisedBy(GameWorld world, float bonusPoints,
                                                                  Supplier<SniperMechanic> mechanic) {
        return TowerFixtures.buffed(longShooter(world, mechanic), world,
                TowerModifiers.damage(bonusPoints).plus(TowerModifiers.critChance(-1f)));
    }

    /** A Long Shot fired across enemies by and beside its line, from a tower raised by {@code bonusPoints}. */
    private record LineShot(FakeEnemyMob onTheLine, FakeEnemyMob besideTheLine, FakeEnemyMob hiddenOnTheLine,
                            FakeEnemyMob pastTheTarget) {

        static LineShot fired(float bonusPoints) {
            GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
            ComposedTower<SniperTower> tower = longShooterRaisedBy(world, bonusPoints,
                    () -> new LongShotMechanic(LONG_COST, longShot()));
            float cell = world.getBoard().scale();
            double x = tower.getX();
            double y = tower.getY();
            FakeEnemyMob target = FakeEnemyMob.at(x + 20 * cell, y).withHealth(1000);
            LineShot shot = new LineShot(FakeEnemyMob.at(x + 10 * cell, y + LINE_WIDTH_CELLS * cell * 0.9).withHealth(1),
                    FakeEnemyMob.at(x + 10 * cell, y + LINE_WIDTH_CELLS * cell * 1.1).withHealth(1),
                    FakeEnemyMob.at(x + 5 * cell, y).withHealth(1).hidden(),
                    FakeEnemyMob.at(x + 22 * cell, y).withHealth(1));
            world.enemies().setEnemies(new EnemyMob[]{target, shot.onTheLine(), shot.besideTheLine(),
                    shot.hiddenOnTheLine(), shot.pastTheTarget()});
            tower.fillAbilityBars();
            ticksUntilHit(tower, target, 1);
            return shot;
        }
    }

    @Test
    void aLongShotHitsEveryOtherEnemyInSightWithinItsWidthOfTheLineForItsShareOfTheShot() {
        LineShot plain = LineShot.fired(0f);
        LineShot raised = LineShot.fired(BONUS_POINTS);

        int gain = raised.onTheLine().onlyHitAmount() - plain.onTheLine().onlyHitAmount();

        assertThat(DamageUnits.inPoints(gain)).isEqualTo(BONUS_POINTS * LONG_DAMAGE * LINE_SHARE);
        assertThat(raised.onTheLine().attackers().getFirst().critChance()).isZero();
        assertThat(List.of(raised.besideTheLine(), raised.hiddenOnTheLine(), raised.pastTheTarget())).allSatisfy(
                enemy -> assertThat(enemy.hits()).isEmpty());
    }

    /** What a Long Shot deals an enemy beyond the range, from a tower raised by {@code bonusPoints}. */
    private static int longShotOf(float bonusPoints) {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
        ComposedTower<SniperTower> tower = longShooterRaisedBy(world, bonusPoints,
                () -> new LongShotMechanic(LONG_COST, longShot()));
        FakeEnemyMob far = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 4, tower.getY());
        world.enemies().setEnemies(new EnemyMob[]{far});
        tower.fillAbilityBars();
        ticksUntilHit(tower, far, 1);
        return far.onlyHitAmount();
    }

    @Test
    void aLongShotDealsItsShotsWorthOfTheRiflesDamage() {
        int gain = longShotOf(BONUS_POINTS) - longShotOf(0f);

        assertThat(DamageUnits.inPoints(gain)).isEqualTo(BONUS_POINTS * LONG_DAMAGE);
    }

    @Test
    void aLongShotsHitInPassingOnAHighRankAddsToTheGrudge() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
        float step = 0.25f;
        UpgradeNode node = UpgradeNode.of("test.long_grudge", "Long Grudge", 1);
        ComposedTower<SniperTower> tower = TowerFixtures.buffed(TowerFixtures.sniperOwning(world, 2, 2,
                UpgradeTree.of(node), MechanicCatalogue.of(
                        entry(node.id(), () -> new LongShotMechanic(LONG_COST, longShot())),
                        entry(node.id(), () -> new HeadhunterMechanic(step, 1f)))), world,
                TowerModifiers.critChance(-1f));
        float cell = world.getBoard().scale();
        FakeEnemyMob target = FakeEnemyMob.at(tower.getX() + 20 * cell, tower.getY()).withHealth(1000);
        FakeEnemyMob elite = FakeEnemyMob.at(tower.getX() + 10 * cell, tower.getY()).withHealth(500)
                .ranked(Rank.ELITE);
        world.enemies().setEnemies(new EnemyMob[]{target, elite});
        tower.fillAbilityBars();

        ticksUntilHit(tower, target, 1);

        SniperShot next = SniperShot.of(AttackProfile.none());
        for (SniperMechanic mechanic : tower.kind().ownedMechanics().all()) {
            next = mechanic.shape(next, target);
        }
        assertThat(elite.hits()).hasSize(1);
        assertThat(next.damageFactor()).isEqualTo(1f + step);
    }

    @Test
    void aHitThatLandsChargesTheSpellsAndASpellsOwnHitChargesNothing() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
        ComposedTower<SniperTower> tower = longShooter(world, () -> new LongShotMechanic(LONG_COST, longShot()));
        FakeEnemyMob near = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() / 2, tower.getY());
        world.enemies().setEnemies(new EnemyMob[]{near});
        AbilityUnits atWaveStart = fill(tower);
        int tick = ticksUntilHit(tower, near, 1);
        AbilityUnits afterAHit = fill(tower);
        FakeEnemyMob far = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 4, tower.getY());
        world.enemies().setEnemies(new EnemyMob[]{far});
        tower.fillAbilityBars();

        ticksUntilHit(tower, far, tick);

        assertThat(afterAHit).isGreaterThan(atWaveStart);
        assertThat(fill(tower)).isEqualTo(AbilityUnits.none());
    }
}
