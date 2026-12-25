package td.tower.sniper;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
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
import td.fixtures.AbilityFills;
import td.fixtures.BoardFixtures;
import td.fixtures.CooldownFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.spell.AutoCaster;
import td.stat.DisruptionPenalty;
import td.stat.TowerFreeze;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.TowerModifiers;
import td.tower.TowerStatus;
import td.tower.TowerTerm;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityUnits;
import td.tower.ability.Cooldown;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.tower.spell.SpellAim;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneOwner;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** The Sniper's Tier III and IV: Pursuit after a target that left, Snap Shot at a cast, Long Shot across the board. */
class SniperSpellsTest {

    private static final int PURSUIT_SHOTS = 2;
    private static final int SNAP_COST = 2;
    private static final int AIM_TICKS = 10;
    private static final float LONG_DAMAGE = 3f;
    private static final float LINE_SHARE = 0.5f;
    private static final float LINE_WIDTH_CELLS = 0.3f;
    /** What the test adds to a Sniper's damage, in points: a whole number of hundredths, even after the factor. */
    private static final float BONUS_POINTS = 10f;
    /** The caster's cast comes every so many ticks and winds up for long enough to be shot at. */
    private static final int CAST_PERIOD = 5;
    private static final int WIND_UP = 30;
    private static final float HOP_REACH_CELLS = 3f;
    /** More Steady Aim stacks than a test's shots build. */
    private static final int AIM_STACK_CAP = 10;
    /** Ticks enough for a shot and its hops to land, and fewer than the Sniper's wait before its next shot. */
    private static final int SETTLING_TICKS = 20;
    /** Ticks enough for several reloads of a Sniper. */
    private static final int RELOADS = 400;

    /** Ticks the tower once at {@code from}; the next tick. */
    private static int ticks(ComposedTower<SniperTower> tower, int from) {
        tower.beginTick(from);
        AutoCaster.castAtOwnAim(tower);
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
        return AbilityFills.of(tower.abilities().getFirst());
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

    /** A {@link #caster} that stays invisible for longer than any test runs. */
    private static DefinedEnemyMob hiddenCaster(GameWorld world) {
        DefinedEnemyMob mob = caster(world);
        mob.applyEffect(Effect.invisible(RELOADS * 10, DamageSink.none()));
        return mob;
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
        tower.readyAbilities();
        int tick = untilItCasts(world, mob, 1, List.of(tower));
        AbilityUnits beforeTheCast = fill(tower);

        ticks(tower, tick);
        AbilityUnits afterTheSnap = fill(tower);
        while (mob.moments().casting().windUp().isPresent() && tick < RELOADS) {
            tickAll(world, ++tick, List.of(tower));
        }

        assertThat(beforeTheCast).isEqualTo(AbilityUnits.whole(AbilityBar.CAPACITY));
        assertThat(afterTheSnap).isEqualTo(AbilityUnits.whole(AbilityBar.CAPACITY - SNAP_COST));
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

    /** How the last cast of {@code mob} ended while a charged {@code tower} stood by. */
    private static CastOutcome castBesideAChargedSnapper(GameWorld world, DefinedEnemyMob mob,
                                                         ComposedTower<SniperTower> tower) {
        tower.readyAbilities();
        int tick = untilItCasts(world, mob, 1, List.of(tower));
        ticks(tower, tick);
        while (mob.moments().casting().windUp().isPresent() && tick < RELOADS) {
            tickAll(world, ++tick, List.of(tower));
        }
        return lastCast(mob, tick);
    }

    @Test
    void aSnapShotSparesACasterThatIsHiddenOrOutOfRange() {
        GameWorld hiding = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob hidden = hiddenCaster(hiding);
        ComposedTower<SniperTower> besideTheHidden = snapper(hiding, 1);
        GameWorld far = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob outOfRange = caster(far);
        ComposedTower<SniperTower> farAway = TowerFixtures.sniperBringing(far, 20, 10,
                () -> new SnapShotMechanic(SNAP_COST));

        List<CastOutcome> outcomes = List.of(castBesideAChargedSnapper(hiding, hidden, besideTheHidden),
                castBesideAChargedSnapper(far, outOfRange, farAway));

        assertThat(outcomes).containsOnly(CastOutcome.RELEASED);
        assertThat(List.of(fill(besideTheHidden), fill(farAway)))
                .containsOnly(AbilityUnits.whole(AbilityBar.CAPACITY));
    }

    @Test
    void aFrozenSniperCastsNoSnapShot() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob mob = caster(world);
        ComposedTower<SniperTower> tower = snapper(world, 1);
        world.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, 1, RELOADS * 2));

        CastOutcome outcome = castBesideAChargedSnapper(world, mob, tower);

        assertThat(outcome).isEqualTo(CastOutcome.RELEASED);
        assertThat(fill(tower)).isEqualTo(AbilityUnits.whole(AbilityBar.CAPACITY));
    }

    @Test
    void twoSnipersChargedAtOnceSpendOneChargeOnOneCast() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob mob = caster(world);
        ComposedTower<SniperTower> first = snapper(world, 1);
        ComposedTower<SniperTower> second = snapper(world, 2);
        first.readyAbilities();
        second.readyAbilities();
        int tick = untilItCasts(world, mob, 1, List.of(first, second));

        ticks(first, tick);
        ticks(second, tick);
        List<AbilityUnits> atTheCast = List.of(fill(first), fill(second));
        while (mob.moments().casting().windUp().isPresent() && tick < RELOADS) {
            tickAll(world, ++tick, List.of(first, second));
        }

        assertThat(atTheCast).containsExactlyInAnyOrder(AbilityUnits.whole(AbilityBar.CAPACITY), AbilityUnits.whole(AbilityBar.CAPACITY - SNAP_COST));
        assertThat(List.of(fill(first), fill(second))).contains(AbilityUnits.whole(AbilityBar.CAPACITY));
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
        blinded.readyAbilities();
        second.readyAbilities();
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

        assertThat(fill(blinded)).isEqualTo(AbilityUnits.whole(0));
        assertThat(secondWhileTheShotFlies).isNotEmpty().containsOnly(AbilityUnits.whole(AbilityBar.CAPACITY));
        assertThat(lastCast(mob, tick)).isEqualTo(CastOutcome.BROKEN);
    }

    private static ComposedTower<SniperTower> longShooter(GameWorld world, Supplier<SniperMechanic> mechanic) {
        return TowerFixtures.sniperBringing(world, 2, 2, mechanic);
    }

    @Test
    void aLongShotsCooldownStartsOverOnlyAsItFiresAfterItsAim() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
        ComposedTower<SniperTower> tower = longShooter(world, () -> new LongShotMechanic(longShot()));
        FakeEnemyMob far = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 4, tower.getY()).withHealth(1000);
        FakeEnemyMob inRange = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() / 2, tower.getY()).withHealth(1);
        world.enemies().setEnemies(new EnemyMob[]{far, inRange});
        tower.readyAbilities();
        int tick = 1;
        for (int aimed = 1; aimed < AIM_TICKS; aimed++) {
            tick = ticks(tower, tick);
        }
        boolean readyWhileAiming = CooldownFixtures.of(tower).isReady();
        boolean firedWhileAiming = !tower.kind().bulletsInFlight().isEmpty() || !inRange.hits().isEmpty();

        ticks(tower, tick);

        assertThat(readyWhileAiming).isTrue();
        assertThat(firedWhileAiming).isFalse();
        assertThat(CooldownFixtures.of(tower).readyShare()).isZero();
        assertThat(tower.kind().bulletsInFlight()).filteredOn(bullet -> bullet.shot().cast())
                .extracting(Bullet::target).containsExactly(far);
    }

    @Test
    void aLongShotTheCasterAimsGoesToTheEnemyItChoseAndNotTheHealthiest() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
        ComposedTower<SniperTower> tower = longShooter(world, () -> new LongShotMechanic(longShot()));
        FakeEnemyMob healthiest = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 4, tower.getY())
                .withHealth(5000);
        FakeEnemyMob chosen = FakeEnemyMob.at(tower.getX(), tower.getY() + tower.getRangeReal() * 4).withHealth(100);
        world.enemies().setEnemies(new EnemyMob[]{healthiest, chosen});
        tower.readyAbilities();
        tower.beginTick(1);

        boolean cast = tower.spellCaster().orElseThrow().cast(SpellAim.on(chosen));
        tower.doTick(1);
        int tick = 2;
        for (int aimed = 1; aimed <= AIM_TICKS; aimed++) {
            tick = ticks(tower, tick);
        }

        assertThat(cast).isTrue();
        assertThat(tower.kind().bulletsInFlight()).filteredOn(bullet -> bullet.shot().cast())
                .extracting(Bullet::target).containsExactly(chosen);
    }

    @Test
    void aLongShotWhoseAimBreaksFiresNothingAndStaysReady() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
        ComposedTower<SniperTower> tower = longShooter(world, () -> new LongShotMechanic(longShot()));
        FakeEnemyMob hides = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 4, tower.getY()).withHealth(300);
        FakeEnemyMob dies = FakeEnemyMob.at(tower.getX(), tower.getY() + tower.getRangeReal() * 4).withHealth(200);
        world.enemies().setEnemies(new EnemyMob[]{hides, dies});
        tower.readyAbilities();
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
        assertThat(CooldownFixtures.of(tower).isReady()).isTrue();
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
                    () -> new LongShotMechanic(longShot()));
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
            tower.readyAbilities();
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
                () -> new LongShotMechanic(longShot()));
        FakeEnemyMob far = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 4, tower.getY());
        world.enemies().setEnemies(new EnemyMob[]{far});
        tower.readyAbilities();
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
                        entry(node.id(), () -> new LongShotMechanic(longShot())),
                        entry(node.id(), () -> new HeadhunterMechanic(step, 1f)))), world,
                TowerModifiers.critChance(-1f));
        float cell = world.getBoard().scale();
        FakeEnemyMob target = FakeEnemyMob.at(tower.getX() + 20 * cell, tower.getY()).withHealth(1000);
        FakeEnemyMob elite = FakeEnemyMob.at(tower.getX() + 10 * cell, tower.getY()).withHealth(500)
                .ranked(Rank.ELITE);
        world.enemies().setEnemies(new EnemyMob[]{target, elite});
        tower.readyAbilities();

        ticksUntilHit(tower, target, 1);

        SniperShot next = SniperShot.of(AttackProfile.none());
        for (SniperMechanic mechanic : tower.kind().ownedMechanics().all()) {
            next = mechanic.shape(next, target);
        }
        assertThat(elite.hits()).hasSize(1);
        assertThat(next.damageFactor()).isEqualTo(1f + step);
    }

    /** A Long Shooter whose hits all crit or none do, and hop or not, facing an enemy with another beside it. */
    private static ComposedTower<SniperTower> workingLongShooter(GameWorld world, boolean crits, boolean hops) {
        UpgradeNode node = UpgradeNode.of("test.working_long_shot", "Working Long Shot", 1);
        MechanicCatalogue<SniperMechanic> mechanics = hops
                ? MechanicCatalogue.of(entry(node.id(), () -> new LongShotMechanic(longShot())),
                entry(node.id(), () -> new RicochetMechanic(Ricochet.always(HOP_REACH_CELLS, 1f))))
                : MechanicCatalogue.of(entry(node.id(), () -> new LongShotMechanic(longShot())));
        ComposedTower<SniperTower> tower = TowerFixtures.buffed(TowerFixtures.sniperOwning(world, 2, 2,
                UpgradeTree.of(node), mechanics), world, TowerModifiers.critChance(-1f));
        FakeEnemyMob target = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() / 2, tower.getY()).withProgression(9);
        FakeEnemyMob beside = FakeEnemyMob.at(target.getX(), target.getY() + world.getBoard().scale());
        if (crits) {
            target.landEveryHitCritical();
        }
        CooldownFixtures.letRunWith(world, target, beside);
        return tower;
    }

    /** What the hits of one shot, its hop's among them, take off the cooldown of {@code tower}, in ticks. */
    private static int takenOffByOneShot(ComposedTower<SniperTower> tower) {
        for (int tick = 1; tick <= SETTLING_TICKS; tick++) {
            ticks(tower, tick);
        }
        return CooldownFixtures.workedOff(tower, SETTLING_TICKS);
    }

    @Test
    void eachHitThatLandsShortensTheCooldownACriticalOneByItsOwnAmountAndAHopAsAHitOfItsOwn() {
        int hit = Cooldown.ticksOf(LongShotMechanic.HIT_SECONDS_OFF);
        int crit = Cooldown.ticksOf(LongShotMechanic.CRIT_SECONDS_OFF);

        int byAHit = takenOffByOneShot(workingLongShooter(WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40), false, false));
        int byACrit = takenOffByOneShot(workingLongShooter(WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40), true, false));
        int byAHitThatHops = takenOffByOneShot(workingLongShooter(WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40), false, true));

        assertThat(byAHit).isEqualTo(hit);
        assertThat(byACrit).isEqualTo(crit);
        assertThat(byAHitThatHops).isEqualTo(2 * hit);
    }

    @Test
    void aShotThatMissesLeavesTheCooldownToItsTime() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
        ComposedTower<SniperTower> tower = workingLongShooter(world, false, false);
        world.zones().add(Zone.blinding(tower.getX(), tower.getY(), BoardFixtures.SCALE / 2f, Zone.UNTIL_WAVE_END,
                DisruptionPenalty.blinding(1f), ZoneOwner.nobody()));

        assertThat(takenOffByOneShot(tower)).isZero();
    }

    @Test
    void aLongShotsBulletShortensTheCooldownItStartedAsOneHitThoughItsLineStruckAnother() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
        ComposedTower<SniperTower> tower = longShooter(world, () -> new LongShotMechanic(longShot()));
        FakeEnemyMob far = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 4, tower.getY()).withHealth(1000);
        FakeEnemyMob onTheLine = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 2, tower.getY()).withHealth(100);
        CooldownFixtures.letRunWith(world, far, onTheLine);
        tower.readyAbilities();
        int tick = 1;
        while (CooldownFixtures.of(tower).isReady() && tick < RELOADS) {
            tick = ticks(tower, tick);
        }
        int fired = tick - 1;

        int hit = ticksUntilHit(tower, far, tick) - 1;

        assertThat(List.of(far, onTheLine)).allSatisfy(enemy -> assertThat(enemy.hits()).hasSize(1));
        assertThat(CooldownFixtures.workedOff(tower, hit - fired))
                .isEqualTo(Cooldown.ticksOf(LongShotMechanic.HIT_SECONDS_OFF));
    }

    @Test
    void aSnapShotShortensTheCooldownAsTheCritItIs() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob mob = caster(world);
        List<List<TowerTerm>> rounds = new ArrayList<>();
        UpgradeNode node = UpgradeNode.of("test.both_shots", "Both Shots", 1);
        // Cheap enough for what a bar starts a wave with: making it ready would end the cooldown too.
        ComposedTower<SniperTower> tower = TowerFixtures.buffed(TowerFixtures.sniperOwning(world, 1, 1,
                UpgradeTree.of(node), MechanicCatalogue.of(entry(node.id(), () -> new LongShotMechanic(longShot())),
                        entry(node.id(), () -> new SnapShotMechanic(1)),
                        entry(node.id(), () -> recordingRounds(rounds)))), world, TowerModifiers.critChance(-1f));
        world.enemies().setCount(1);
        int tick = untilItCasts(world, mob, 1, List.of(tower));
        ticks(tower, tick);

        while (rounds.stream().noneMatch(round -> round.contains(TowerTerm.SNAP_SHOT)) && tick < RELOADS) {
            tickAll(world, ++tick, List.of(tower));
        }

        assertThat(rounds.getLast()).contains(TowerTerm.SNAP_SHOT);
        assertThat(CooldownFixtures.workedOff(tower, tick)).isEqualTo(
                (rounds.size() - 1) * Cooldown.ticksOf(LongShotMechanic.HIT_SECONDS_OFF)
                        + Cooldown.ticksOf(LongShotMechanic.CRIT_SECONDS_OFF));
    }

    @Test
    void aSpellsShotNeverHops() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
        UpgradeNode node = UpgradeNode.of("test.long_ricochet", "Long Ricochet", 1);
        ComposedTower<SniperTower> tower = TowerFixtures.sniperOwning(world, 2, 2, UpgradeTree.of(node),
                MechanicCatalogue.of(entry(node.id(), () -> new LongShotMechanic(longShot())),
                        entry(node.id(), () -> new RicochetMechanic(Ricochet.always(HOP_REACH_CELLS, 1f)))));
        float cell = world.getBoard().scale();
        FakeEnemyMob target = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 4, tower.getY()).withHealth(1000);
        FakeEnemyMob beside = FakeEnemyMob.at(target.getX(), target.getY() + cell).withHealth(1);
        world.enemies().setEnemies(new EnemyMob[]{target, beside});
        tower.readyAbilities();
        int tick = ticksUntilHit(tower, target, 1);
        boolean hopped = !tower.kind().hopsInFlight().isEmpty();

        for (int i = 0; i < SETTLING_TICKS; i++) {
            tick = ticks(tower, tick);
            hopped |= !tower.kind().hopsInFlight().isEmpty();
        }

        assertThat(target.hits()).hasSize(1);
        assertThat(hopped).isFalse();
        assertThat(beside.hits()).isEmpty();
    }

    /** Records the rounds of every shot that lands on the enemy it was aimed at, in order. */
    private static SniperMechanic recordingRounds(List<List<TowerTerm>> rounds) {
        return new SniperMechanic() {
            @Override
            public void react(ShotResult result, ShotActions actions) {
                if (!result.hop()) {
                    rounds.add(result.rounds());
                }
            }

            @Override
            public TermText describe() {
                return TermText.of("records rounds");
            }
        };
    }

    /**
     * A Sniper that builds a stack of Steady Aim a shot, as many as {@link #AIM_STACK_CAP}, whose every second shot is
     * a Fourth Shot, and that casts what {@code spell} makes; what landed goes into {@code rounds}.
     */
    private static ComposedTower<SniperTower> countingSniper(GameWorld world, int cellX, int cellY,
                                                             Supplier<SniperMechanic> spell,
                                                             List<List<TowerTerm>> rounds) {
        UpgradeNode node = UpgradeNode.of("test.counted_spell", "Counted Spell", 1).withProc(Proc.everyNthShot(2,
                new ProcPayload.GrantStatus(TowerStatus.primedShot(TowerTerm.FOURTH_SHOT, TowerModifiers.damage(1f)))));
        return TowerFixtures.buffed(TowerFixtures.sniperOwning(world, cellX, cellY, UpgradeTree.of(node),
                        MechanicCatalogue.of(entry(node.id(), spell), entry(node.id(), () -> recordingRounds(rounds)))),
                world, TowerModifiers.aimStacks(AIM_STACK_CAP).plus(TowerModifiers.aimStacksPerShot(1)));
    }

    /** Whether every second shot of {@code rounds}, and only those, is a Fourth Shot. */
    private static boolean everySecondIsAFourthShot(List<List<TowerTerm>> rounds) {
        return IntStream.range(0, rounds.size())
                .allMatch(i -> rounds.get(i).contains(TowerTerm.FOURTH_SHOT) == ((i + 1) % 2 == 0));
    }

    @Test
    void aLongShotCountsTowardSteadyAimAndTheCountedShots() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 40, 40);
        List<List<TowerTerm>> rounds = new ArrayList<>();
        ComposedTower<SniperTower> tower = countingSniper(world, 2, 2,
                () -> new LongShotMechanic(longShot()), rounds);
        FakeEnemyMob far = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 4, tower.getY());
        world.enemies().setEnemies(new EnemyMob[]{far});
        tower.readyAbilities();
        int tick = ticksUntilHit(tower, far, 1);
        int stacksAfterTheSpell = tower.kind().steadyAimStacks();
        FakeEnemyMob near = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() / 2, tower.getY());
        world.enemies().setEnemies(new EnemyMob[]{far, near});

        ticksUntilHit(tower, near, tick);

        assertThat(stacksAfterTheSpell).isEqualTo(1);
        assertThat(rounds).hasSize(2);
        assertThat(rounds.getFirst()).contains(TowerTerm.LONG_SHOT);
        assertThat(everySecondIsAFourthShot(rounds)).isTrue();
    }

    @Test
    void aSnapShotCountsTowardSteadyAimAndTheCountedShots() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob mob = caster(world);
        List<List<TowerTerm>> rounds = new ArrayList<>();
        ComposedTower<SniperTower> tower = countingSniper(world, 1, 1, () -> new SnapShotMechanic(SNAP_COST), rounds);
        tower.readyAbilities();
        int tick = untilItCasts(world, mob, 1, List.of(tower));
        ticks(tower, tick);
        int stacksAfterTheSpell = tower.kind().steadyAimStacks();
        int firedSoFar = rounds.size() + tower.kind().bulletsInFlight().size();

        while (rounds.size() <= firedSoFar && tick < RELOADS) {
            tickAll(world, ++tick, List.of(tower));
        }

        assertThat(stacksAfterTheSpell).isEqualTo(firedSoFar);
        assertThat(rounds).hasSizeGreaterThan(firedSoFar).anyMatch(shot -> shot.contains(TowerTerm.SNAP_SHOT));
        assertThat(everySecondIsAFourthShot(rounds)).isTrue();
    }
}
