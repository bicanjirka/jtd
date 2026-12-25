package td.tower;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.CooldownFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.spell.AutoCaster;
import td.stat.TowerFreeze;
import td.term.Term;
import td.tower.ability.AbilityState;
import td.tower.ability.Cooldown;
import td.tower.scorcher.Aftermath;
import td.tower.scorcher.AftermathMechanic;
import td.tower.scorcher.CaptiveFollowUp;
import td.tower.scorcher.CoreMechanic;
import td.tower.scorcher.FollowUpMechanic;
import td.tower.scorcher.FuelMechanic;
import td.tower.scorcher.PreyHold;
import td.tower.scorcher.ScorchedGround;
import td.tower.scorcher.ScorcherFuel;
import td.tower.scorcher.ScorcherMechanic;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.SingeMechanic;
import td.tower.scorcher.UnchainedMechanic;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.util.TickRate;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZonePulse;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.Assertions.withinPercentage;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** What a Scorcher's fire leaves once it is over, and the captive Unchained breaks loose. */
class ScorcherCaptiveTest {

    private static final UpgradeNode DAEMON = UpgradeNode.of("test.daemon", "Daemon", 1);
    private static final UpgradeNode DRAGON = UpgradeNode.of("test.dragon", "Dragon", 1);
    private static final UpgradeNode YETI = UpgradeNode.of("test.yeti", "Yeti", 1);
    private static final UpgradeNode SNAP = UpgradeNode.of("test.snap", "Snap", 1);
    private static final UpgradeNode PASS_ON = UpgradeNode.of("test.pass_on", "Pass on", 1);
    private static final UpgradeNode BURN_ON = UpgradeNode.of("test.burn_on", "Burn on", 1);
    private static final float SHATTER_POINTS = 8f;
    private static final UpgradeNode BURST = UpgradeNode.of("test.burst", "Burst", 1)
            .withModifiers(TowerModifiers.shatterDamage(SHATTER_POINTS));
    private static final UpgradeNode LOOSE = UpgradeNode.of("test.loose", "Loose", 1);
    private static final UpgradeNode BAND = UpgradeNode.of("test.band", "Band", 1);
    private static final float PASS_REACH_CELLS = 2f;
    private static final float PASS_REACH = PASS_REACH_CELLS * BoardFixtures.SCALE;
    /** Ground that outlasts every breath of a test. */
    private static final ScorchedGround LASTING = new ScorchedGround(DamageUnits.ofPoints(1f), 100_000);
    private static final float SHATTER_REACH_CELLS = 1f;
    private static final int SECOND = Math.round(TickRate.TICKS_PER_SECOND);
    /** The first tick a captive cast on tick 2 does anything: its way there is over. */
    private static final int THERE = 2 + SECOND / 5;
    /** Every pulse it counts freezes, for a second. */
    private static final ZonePulse.Freeze EVERY_PULSE = new ZonePulse.Freeze(1, SECOND);
    private static final List<UpgradeTier> TIERS = List.of(UpgradeTier.open().withMechanics(),
            UpgradeTier.gated(60).withMechanics(),
            UpgradeTier.gated(120), UpgradeTier.gated(200), UpgradeTier.gated(500));
    private static final MechanicCatalogue<ScorcherMechanic> MECHANICS = MechanicCatalogue.of(
            entry(UpgradeTree.tierNodeId(0), () -> new FuelMechanic(ScorcherFuel.OIL, PreyHold.none())),
            entry(UpgradeTree.tierNodeId(1), () -> new SingeMechanic(1)),
            entry(DAEMON.id(), () -> new FuelMechanic(ScorcherFuel.DAEMONS_BLOOD, PreyHold.none())),
            entry(DRAGON.id(), () -> new FuelMechanic(ScorcherFuel.DRAGONS_BREATH, PreyHold.none())),
            entry(YETI.id(), () -> new FuelMechanic(ScorcherFuel.YETIS_BREATH, PreyHold.none())),
            entry(SNAP.id(), () -> new FollowUpMechanic(new CaptiveFollowUp(0f, 0f, 0f, EVERY_PULSE),
                    EffectKind.CHILL)),
            entry(PASS_ON.id(), () -> new AftermathMechanic(new Aftermath(PASS_REACH_CELLS, ScorchedGround.none(), 0f),
                    EffectKind.SOULFIRE)),
            entry(BURN_ON.id(), () -> new AftermathMechanic(new Aftermath(0f, LASTING, 0f), EffectKind.BURN)),
            entry(BURST.id(), () -> new AftermathMechanic(new Aftermath(0f, ScorchedGround.none(), SHATTER_REACH_CELLS),
                    EffectKind.CHILL)),
            entry(LOOSE.id(), UnchainedMechanic::new),
            entry(BAND.id(), CoreMechanic::new));
    private static final int THAWS = 400;
    /** More than any fire of a test takes to do what the test waits for. */
    private static final int AT_MOST = 60 * SECOND;

    private final GameWorld board = WorldFixtures.newWorldOnBoard(() -> 0.5, BoardFixtures.SCALE, 20, 20);

    private static ComposedTower<ScorcherTower> tower(GameWorld world, int x, int y, UpgradeNode... nodes) {
        return TowerFixtures.scorcherOwning(world, x, y, UpgradeTree.of(TIERS, List.of(nodes), List.of()), MECHANICS);
    }

    /** A tower whose centre is at (112, 112), its nozzle facing +X, on the open board. */
    private ComposedTower<ScorcherTower> tower(UpgradeNode... nodes) {
        return tower(this.board, 3, 3, nodes);
    }

    private static void tickThrough(ComposedTower<ScorcherTower> tower, int fromInclusive, int toInclusive) {
        for (int t = fromInclusive; t <= toInclusive; t++) {
            tower.beginTick(t);
            AutoCaster.castAtOwnAim(tower);
            tower.doTick(t);
        }
    }

    /** Ticks {@code tower} from {@code from} until {@code done} holds; the last tick it took. */
    private static int tickUntil(ComposedTower<ScorcherTower> tower, int from, BooleanSupplier done) {
        int t = from;
        while (!done.getAsBoolean()) {
            assertThat(t - from).as("ticks waited").isLessThan(AT_MOST);
            tower.beginTick(t);
            AutoCaster.castAtOwnAim(tower);
            tower.doTick(t);
            t++;
        }
        return t;
    }

    private static float held(EnemyMob enemy, EffectKind pool) {
        return (float) enemy.activeEffects().stream().filter(effect -> effect.kind() == pool)
                .mapToDouble(Effect::fuelLevel).sum();
    }

    private static float fuelApplied(List<Effect> applied, EffectKind pool) {
        return (float) applied.stream().filter(effect -> effect.kind() == pool).mapToDouble(Effect::fuelLevel).sum();
    }

    private static List<Effect> appliedSince(FakeEnemyMob enemy, int before) {
        return enemy.appliedEffects().subList(before, enemy.appliedEffects().size());
    }

    private static boolean stopped(FakeEnemyMob enemy) {
        return enemy.appliedEffects().stream()
                .anyMatch(effect -> effect.kind() == EffectKind.DAZED || effect.kind() == EffectKind.FREEZE);
    }

    private List<Zone> burningGround() {
        return this.board.zones().zones().stream().filter(zone -> zone.kind() == ZoneKind.BURNING_GROUND).toList();
    }

    @Test
    void aDeadCarriersPoolPassesWholeAndOnceToTheNearestEnemyWithinReachEachTowerItsOwnShare() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyMob carrier = EnemyFixtures.plainMob(world, 1_000_000, 1);
        FakeEnemyMob nearest = FakeEnemyMob.at(-PASS_REACH / 2, 0);
        FakeEnemyMob further = FakeEnemyMob.at(-PASS_REACH * 3 / 4, 0);
        EnemyFixtures.spawn(world, carrier, nearest, further);
        ComposedTower<ScorcherTower> first = tower(world, 0, 1, DAEMON, PASS_ON);
        ComposedTower<ScorcherTower> second = tower(world, 1, 0, DAEMON, PASS_ON);
        for (int t = 1; t <= 10; t++) {
            first.doTick(t);
            second.doTick(t);
        }
        carrier.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());
        float held = held(carrier, EffectKind.SOULFIRE);
        int nearestBefore = nearest.appliedEffects().size();
        int furtherBefore = further.appliedEffects().size();

        EnemyFixtures.tickEnemies(world, 11, 20);

        List<Effect> passed = appliedSince(nearest, nearestBefore);
        assertThat(held).isPositive();
        assertThat(passed).hasSize(2);
        assertThat(fuelApplied(passed, EffectKind.SOULFIRE)).isCloseTo(held, within(1f));
        assertThat(further.appliedEffects()).hasSize(furtherBefore);
    }

    @Test
    void aDeadCarriersPoolPassesToNoEnemyBeyondItsReach() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyMob carrier = EnemyFixtures.plainMob(world, 1_000_000, 1);
        FakeEnemyMob beyond = FakeEnemyMob.at(-PASS_REACH * 3 / 2, 0);
        EnemyFixtures.spawn(world, carrier, beyond);
        ComposedTower<ScorcherTower> tower = tower(world, 0, 1, DAEMON, PASS_ON);
        tickThrough(tower, 1, 10);
        carrier.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());

        EnemyFixtures.tickEnemies(world, 11, 20);

        assertThat(held(carrier, EffectKind.SOULFIRE)).isPositive();
        assertThat(beyond.appliedEffects()).isEmpty();
    }

    @Test
    void anHeirWhoseTenacityIsLoweredTakesExactlyWhatTheDeadCarrierHeld() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyMob carrier = EnemyFixtures.plainMob(world, 1_000_000, 1);
        EnemyMob heir = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("frail")
                .withHealthAndPrice(1_000_000, 1).withTenacity(-50f));
        ComposedTower<ScorcherTower> tower = tower(world, 0, 1, DAEMON, PASS_ON);
        tickThrough(tower, 1, 10);
        carrier.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());
        float held = held(carrier, EffectKind.SOULFIRE);
        float heirBefore = held(heir, EffectKind.SOULFIRE);

        carrier.doTick(11);

        assertThat(held).isPositive();
        assertThat(held(heir, EffectKind.SOULFIRE) - heirBefore).isCloseTo(held, within(1f));
    }

    @Test
    void aDeadCarriersPoolSkipsTheNearestEnemyThatCannotCarryItForTheNextWithinReach() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyMob carrier = EnemyFixtures.plainMob(world, 1_000_000, 1);
        FakeEnemyMob immune = FakeEnemyMob.at(-PASS_REACH / 4, 0).immuneTo(EffectKind.SOULFIRE);
        FakeEnemyMob next = FakeEnemyMob.at(-PASS_REACH / 2, 0);
        EnemyFixtures.spawn(world, carrier, immune, next);
        ComposedTower<ScorcherTower> tower = tower(world, 0, 1, DAEMON, PASS_ON);
        tickThrough(tower, 1, 10);
        carrier.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());
        float held = held(carrier, EffectKind.SOULFIRE);
        int nextBefore = next.appliedEffects().size();

        EnemyFixtures.tickEnemies(world, 11, 20);

        assertThat(held).isPositive();
        assertThat(immune.appliedEffects()).isEmpty();
        assertThat(fuelApplied(appliedSince(next, nextBefore), EffectKind.SOULFIRE)).isCloseTo(held, within(1f));
    }

    @Test
    void aBreathLeavesGroundBurningAllOverItsWidthAndNoneItLiesOnStill() {
        ComposedTower<ScorcherTower> tower = this.tower(DRAGON, BURN_ON);
        EnemyFixtures.spawn(this.board, FakeEnemyMob.at(150, 112));
        int t = tickUntil(tower, 1, tower.kind()::isStreaming);
        this.ageGround(t + 1);
        tickThrough(tower, t + 1, t + 1);
        boolean underTheBreath = this.burnsAt(150, 112);

        t = tickUntil(tower, t + 2, () -> !tower.kind().isStreaming());
        this.ageGround(t);

        assertThat(underTheBreath).isFalse();
        assertThat(this.burnsAt(150, 112)).isTrue();
        assertThat(this.burnsAt(150, 122)).isTrue();
        assertThat(this.burnsAt(74, 112)).as("behind the tower").isFalse();
    }

    @Test
    void breathAfterBreathOverWarmGroundBurnsInOneZone() {
        ComposedTower<ScorcherTower> tower = this.tower(DRAGON, BURN_ON);
        EnemyFixtures.spawn(this.board, FakeEnemyMob.at(150, 112));
        int t = 1;
        for (int breath = 0; breath < 3; breath++) {
            t = tickUntil(tower, t, tower.kind()::isStreaming);
            t = tickUntil(tower, t, () -> !tower.kind().isStreaming());
        }

        assertThat(this.burningGround()).hasSize(1);
    }

    /** The zones' own tick, which comes before the towers'. */
    private void ageGround(int gameTime) {
        this.board.zones().doTick(gameTime);
    }

    private boolean burnsAt(double x, double y) {
        return this.burningGround().stream().anyMatch(zone -> zone.covers(x, y));
    }

    @Test
    void shatterBurstsOnlyTheIceItsOwnStreamMade() {
        ComposedTower<ScorcherTower> tower = this.tower(YETI, SNAP, BURST);
        FakeEnemyMob frozenByIt = FakeEnemyMob.at(125, 112);
        FakeEnemyMob besideIt = FakeEnemyMob.at(125, 135);
        FakeEnemyMob frozenElsewhere = FakeEnemyMob.at(172, 112);
        FakeEnemyMob besideThat = FakeEnemyMob.at(190, 112);
        frozenElsewhere.applyEffect(Effect.freeze(SECOND, DamageSink.none()));
        frozenElsewhere.immuneTo(EffectKind.FREEZE);
        List<FakeEnemyMob> everyone = List.of(frozenByIt, besideIt, frozenElsewhere, besideThat);
        EnemyFixtures.spawn(this.board, frozenByIt, besideIt, frozenElsewhere, besideThat);

        for (int t = 1; t <= AT_MOST && (besideIt.hits().isEmpty() || t <= 3 * SECOND); t++) {
            tower.doTick(t);
            everyone.forEach(FakeEnemyMob::tickEffects);
        }

        assertThat(besideIt.hits()).extracting(hit -> DamageUnits.inPoints(hit.amount())).contains(SHATTER_POINTS);
        assertThat(besideThat.hits()).isEmpty();
    }

    @Test
    void theBurstOfAWavesLastTickIsKeptPastItsEndAndForgottenInTime() {
        ComposedTower<ScorcherTower> tower = this.tower(YETI, SNAP, BURST);
        FakeEnemyMob frozen = FakeEnemyMob.at(125, 112);
        EnemyFixtures.spawn(this.board, frozen);
        int burstAt = 0;
        while (tower.kind().lingering().shatterMarks().isEmpty() && burstAt < AT_MOST) {
            tower.doTick(++burstAt);
            frozen.tickEffects();
        }

        tower.endWave();
        this.board.enemies().setEnemies(new EnemyMob[0]);
        List<ShatterMark> after = tower.kind().lingering().shatterMarks();
        tickThrough(tower, burstAt + 1, burstAt + MomentMemory.TICKS);

        assertThat(after).extracting(ShatterMark::startedAtTick).containsExactly(burstAt);
        assertThat(tower.kind().lingering().shatterMarks()).isEmpty();
    }

    @Test
    void everySecondOfItsFlameShortensTheCooldownOverHoweverManyStreams() {
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        // The first tick tells Unchained whom it holds.
        tickThrough(tower, 1, 1);
        int left = CooldownFixtures.of(tower).remainingTicks();
        CooldownFixtures.letRunWith(this.board, FakeEnemyMob.at(150, 112));
        List<Integer> streams = new ArrayList<>();
        int t = 2;
        while (streams.size() < 3) {
            int startedAt = tickUntil(tower, t, tower.kind()::isStreaming) - 1;
            t = tickUntil(tower, startedAt + 1, () -> !tower.kind().isStreaming());
            streams.add(t - startedAt);
        }

        int wholeSeconds = streams.stream().mapToInt(Integer::intValue).sum() / SECOND;
        assertThat(wholeSeconds).isGreaterThan(streams.stream().mapToInt(ticks -> ticks / SECOND).sum());
        assertThat(CooldownFixtures.workedOff(tower, left, t - 2))
                .isEqualTo(wholeSeconds * Cooldown.ticksOf(UnchainedMechanic.FLAME_SECONDS_OFF));
    }

    static Stream<Arguments> captives() {
        return Stream.of(Arguments.of(DAEMON), Arguments.of(DRAGON), Arguments.of(YETI));
    }

    @ParameterizedTest
    @MethodSource("captives")
    void itsCaptiveBreaksLooseOnlyOnceItsCooldownIsOverAndStartsItOverStoppingAnEnemyOutOfReach(
            UpgradeNode captive) {
        ComposedTower<ScorcherTower> tower = this.tower(captive, LOOSE);
        FakeEnemyMob away = FakeEnemyMob.at(400, 112);
        EnemyFixtures.spawn(this.board, away);
        tickThrough(tower, 1, 5);
        boolean stoppedBefore = stopped(away);

        tower.readyAbilities();
        tickThrough(tower, 6, 6);
        tickUntil(tower, 7, () -> tower.kind().lingering().looseCaptives().isEmpty());

        assertThat(stoppedBefore).isFalse();
        assertThat(stopped(away)).isTrue();
        assertThat(CooldownFixtures.of(tower).isReady()).isFalse();
    }

    @Test
    void aLooseCaptiveGoesToTheCrowdItsTowerMayAimAtAndNeverToAHiddenOne() {
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        EnemyFixtures.spawn(this.board, FakeEnemyMob.at(400, 112), FakeEnemyMob.at(410, 112),
                FakeEnemyMob.at(400, 400), FakeEnemyMob.ghostAt(405, 400), FakeEnemyMob.ghostAt(395, 400),
                FakeEnemyMob.ghostAt(400, 405));
        tickThrough(tower, 1, 1);

        tower.readyAbilities();
        tickThrough(tower, 2, 2);

        assertThat(tower.kind().lingering().looseCaptives()).singleElement()
                .satisfies(loose -> assertThat(loose.at().y()).isEqualTo(112d));
    }

    @Test
    void aLooseCaptiveGoesBackToItsChainsOnceItsTowerHoldsAnotherCaptive() {
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        FakeEnemyMob away = FakeEnemyMob.at(400, 112);
        EnemyFixtures.spawn(this.board, away);
        tickThrough(tower, 1, 1);
        tower.readyAbilities();
        tickThrough(tower, 2, 3);
        boolean looseBefore = !tower.kind().lingering().looseCaptives().isEmpty();
        int pouredBefore = away.appliedEffects().size();

        tower.downgrade(DAEMON);
        tickThrough(tower, 4, 10);

        assertThat(looseBefore).isTrue();
        assertThat(tower.kind().lingering().looseCaptives()).isEmpty();
        assertThat(away.appliedEffects()).hasSize(pouredBefore);
    }

    @Test
    void aLooseCaptivePoursWithTheNodesTheTowerOwnsAndNoOther() {
        ComposedTower<ScorcherTower> bare = this.tower(DAEMON, LOOSE);
        FakeEnemyMob away = FakeEnemyMob.at(400, 112);
        EnemyFixtures.spawn(this.board, away);
        tickThrough(bare, 1, 1);
        bare.readyAbilities();
        tickThrough(bare, 2, 10);
        boolean singedByBare = away.hasEffect(EffectKind.SINGED);

        GameWorld other = WorldFixtures.newWorldOnBoard(() -> 0.5, BoardFixtures.SCALE, 20, 20);
        ComposedTower<ScorcherTower> singeing = tower(other, 3, 3, DAEMON, LOOSE);
        singeing.earnXp(60);
        FakeEnemyMob awayToo = FakeEnemyMob.at(400, 112);
        EnemyFixtures.spawn(other, awayToo);
        tickThrough(singeing, 1, 1);
        singeing.readyAbilities();
        tickThrough(singeing, 2, 10);

        assertThat(held(away, EffectKind.SOULFIRE)).isPositive();
        assertThat(singedByBare).isFalse();
        assertThat(awayToo.hasEffect(EffectKind.SINGED)).isTrue();
    }

    @Test
    void aLooseCaptiveGoesOnWhileItsTowerIsFrozen() {
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        FakeEnemyMob away = FakeEnemyMob.at(400, 112);
        EnemyFixtures.spawn(this.board, away);
        tickThrough(tower, 1, 1);
        tower.readyAbilities();
        tickThrough(tower, 2, 2);
        this.board.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, 3, THAWS));
        int pouredBefore = away.appliedEffects().size();

        tickThrough(tower, 3, 20);

        assertThat(away.appliedEffects().size()).isGreaterThan(pouredBefore);
    }

    @Test
    void aPoolPassedOnPassesWholeAgainWhenItsHeirDies() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyMob carrier = EnemyFixtures.plainMob(world, 1_000_000, 1);
        EnemyMob heir = EnemyFixtures.plainMob(world, 1_000_000, 1);
        FakeEnemyMob next = FakeEnemyMob.at(-PASS_REACH / 2, 0);
        EnemyFixtures.spawn(world, carrier, heir, next);
        ComposedTower<ScorcherTower> tower = tower(world, 0, 1, DAEMON, PASS_ON);
        tickThrough(tower, 1, 10);
        carrier.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());
        float heirBefore = held(heir, EffectKind.SOULFIRE);
        carrier.doTick(11);
        float heldByHeir = held(heir, EffectKind.SOULFIRE);
        heir.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());
        int nextBefore = next.appliedEffects().size();

        heir.doTick(12);

        assertThat(heldByHeir).isGreaterThan(heirBefore);
        assertThat(fuelApplied(appliedSince(next, nextBefore), EffectKind.SOULFIRE)).isCloseTo(heldByHeir, within(1f));
    }

    /** What a loose captive of {@code tower} pours into an enemy far out of its reach, the cast over. */
    private static List<Effect> pouredByItsCaptive(GameWorld world, ComposedTower<ScorcherTower> tower) {
        FakeEnemyMob away = FakeEnemyMob.at(400, 112);
        EnemyFixtures.spawn(world, away);
        tickThrough(tower, 1, 1);
        tower.readyAbilities();
        tickThrough(tower, 2, 2);
        tickUntil(tower, 3, () -> tower.kind().lingering().looseCaptives().isEmpty());
        return away.appliedEffects();
    }

    /** {@code tower} with Unchained ready and tick 2 begun; what casts it. */
    private static SpellCaster readied(ComposedTower<ScorcherTower> tower) {
        tickThrough(tower, 1, 1);
        tower.readyAbilities();
        tower.beginTick(2);
        return tower.spellCaster().orElseThrow();
    }

    @Test
    void aDragonTheCasterAimsFliesFromItsTowerTowardThePointFarPastItsReach() {
        ComposedTower<ScorcherTower> tower = this.tower(DRAGON, BURN_ON, LOOSE);
        float reach = tower.parts().published().stats().rangeReal();
        Vec2 below = new Vec2(tower.getX(), tower.getY() + 3 * reach);

        boolean cast = readied(tower).cast(SpellAim.at(below));
        tower.doTick(2);
        tickUntil(tower, 3, () -> tower.kind().lingering().looseCaptives().isEmpty());

        assertThat(cast).isTrue();
        this.ageGround(3);
        assertThat(this.burnsAt(tower.getX(), tower.getY() + 2 * reach)).isTrue();
        assertThat(this.burnsAt(tower.getX() + 2 * reach, tower.getY())).isFalse();
    }

    @Test
    void aHuntTheCasterAimsTakesOnlyPreyTheTowerMayAimAtAndARefusedOneSpendsNothing() {
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        FakeEnemyMob hidden = FakeEnemyMob.ghostAt(400, 112);
        FakeEnemyMob seen = FakeEnemyMob.at(400, 300);
        EnemyFixtures.spawn(this.board, hidden, seen);
        SpellCaster caster = readied(tower);

        boolean onHidden = caster.cast(SpellAim.on(hidden));
        boolean readyAfterRefusal = CooldownFixtures.of(tower).isReady();
        boolean onSeen = caster.cast(SpellAim.on(seen));

        assertThat(onHidden).isFalse();
        assertThat(readyAfterRefusal).isTrue();
        assertThat(onSeen).isTrue();
    }

    @Test
    void aHuntingCaptivePoursItsTowersFlameWithNoneOfItsStreamsBands() {
        float plain = fuelApplied(pouredByItsCaptive(this.board, this.tower(DAEMON, LOOSE)), EffectKind.SOULFIRE);
        GameWorld other = WorldFixtures.newWorldOnBoard(() -> 0.5, BoardFixtures.SCALE, 20, 20);
        ComposedTower<ScorcherTower> hotterAndBanded = TowerFixtures.buffed(tower(other, 3, 3, DAEMON, LOOSE, BAND),
                other, TowerModifiers.damageTimes(2f));

        float hotter = fuelApplied(pouredByItsCaptive(other, hotterAndBanded), EffectKind.SOULFIRE);

        assertThat(plain).isPositive();
        assertThat(hotter).isCloseTo(2 * plain, withinPercentage(2));
    }

    @Test
    void aFlyingCaptivePoursItsTowersFlameIntoAnEnemyOnceHoweverLongItPassesIt() {
        List<Effect> plain = pouredByItsCaptive(this.board, this.tower(DRAGON, LOOSE)).stream()
                .filter(effect -> effect.kind() == EffectKind.BURN).toList();
        GameWorld other = WorldFixtures.newWorldOnBoard(() -> 0.5, BoardFixtures.SCALE, 20, 20);
        ComposedTower<ScorcherTower> hotter = TowerFixtures.buffed(tower(other, 3, 3, DRAGON, LOOSE), other,
                TowerModifiers.damageTimes(2f));

        float hotterPour = fuelApplied(pouredByItsCaptive(other, hotter), EffectKind.BURN);

        assertThat(plain).singleElement().satisfies(pour -> assertThat(pour.fuelLevel()).isPositive());
        assertThat(hotterPour).isCloseTo(2 * plain.getFirst().fuelLevel(), withinPercentage(1));
    }

    @Test
    void aFlyingCaptiveLeavesItsWholeWayBurningAsWideAsItFliesFarPastItsReach() {
        ComposedTower<ScorcherTower> tower = this.tower(DRAGON, BURN_ON, LOOSE);
        float reach = tower.parts().published().stats().rangeReal();

        pouredByItsCaptive(this.board, tower);

        this.ageGround(3);
        for (double x = 112; x < 112 + 2 * reach; x += 1) {
            assertThat(this.burnsAt(x, 112 - BoardFixtures.SCALE)).as("one side at %s", x).isTrue();
            assertThat(this.burnsAt(x, 112 + BoardFixtures.SCALE)).as("the other side at %s", x).isTrue();
            assertThat(this.burnsAt(x, 112 + 2 * BoardFixtures.SCALE)).as("past its wing at %s", x).isFalse();
        }
    }

    /** Breaks the captive of {@code tower} loose, and ticks it through {@link #THERE}. */
    private static void breakLoose(ComposedTower<ScorcherTower> tower) {
        setOut(tower);
        tickThrough(tower, 3, THERE);
        assertThat(tower.kind().lingering().looseCaptives()).hasSize(1);
    }

    /** Casts the captive of {@code tower} on tick 2, its first on its way. */
    private static void setOut(ComposedTower<ScorcherTower> tower) {
        tickThrough(tower, 1, 1);
        tower.readyAbilities();
        tickThrough(tower, 2, 2);
    }

    @ParameterizedTest
    @MethodSource("captives")
    void aCaptiveTouchesNobodyBeforeItIsThereAndNoOtherCanBeCastMeanwhile(UpgradeNode captive) {
        FakeEnemyMob near = FakeEnemyMob.at(4, 112);
        EnemyFixtures.spawn(this.board, near);
        ComposedTower<ScorcherTower> tower = this.tower(captive, LOOSE);

        setOut(tower);
        int before = near.appliedEffects().size();
        tower.readyAbilities();
        boolean ready = tower.spellCaster().orElseThrow().ready();
        tickThrough(tower, 3, THERE - 1);
        int onItsWay = near.appliedEffects().size();
        tickUntil(tower, THERE, () -> stopped(near));

        assertThat(ready).isFalse();
        assertThat(before).isZero();
        assertThat(onItsWay).isZero();
    }

    @Test
    void aHuntWhosePreyDiesBeforeItLandsTakesTheNearestInsteadAndCountsNoSoul() {
        FakeEnemyMob[] row = this.row(3);
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        setOut(tower);
        row[0].invalidate();
        GameWorld other = WorldFixtures.newWorldOnBoard(() -> 0.5, BoardFixtures.SCALE, 20, 20);
        FakeEnemyMob living = FakeEnemyMob.at(300, 112);
        EnemyFixtures.spawn(other, living);
        ComposedTower<ScorcherTower> undisturbed = tower(other, 3, 3, DAEMON, LOOSE);
        setOut(undisturbed);

        tickThrough(tower, 3, THERE);
        tickThrough(undisturbed, 3, THERE);

        assertThat(row[0].appliedEffects()).isEmpty();
        assertThat(held(row[2], EffectKind.SOULFIRE)).isZero();
        assertThat(held(row[1], EffectKind.SOULFIRE)).isPositive()
                .isCloseTo(held(living, EffectKind.SOULFIRE), withinPercentage(1));
    }

    @Test
    void aHuntWhosePreyDiesBeforeItLandsIsOverWhenNobodyIsNear() {
        FakeEnemyMob prey = FakeEnemyMob.at(300, 112).withHealth(1);
        FakeEnemyMob far = FakeEnemyMob.at(300 + 3.1 * BoardFixtures.SCALE, 112);
        EnemyFixtures.spawn(this.board, prey, far);
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        setOut(tower);
        prey.invalidate();

        tickThrough(tower, 3, THERE);

        assertThat(tower.kind().lingering().looseCaptives()).isEmpty();
        assertThat(far.appliedEffects()).isEmpty();
    }

    /** A row of enemies out of every tower's reach, each a leap from the next but not two, the first the weakest. */
    private FakeEnemyMob[] row(int size) {
        FakeEnemyMob[] row = new FakeEnemyMob[size];
        for (int i = 0; i < size; i++) {
            row[i] = FakeEnemyMob.at(300 + i * 1.9 * BoardFixtures.SCALE, 112).withHealth(100 + i);
        }
        EnemyFixtures.spawn(this.board, row);
        return row;
    }

    private static List<Effect> stops(List<Effect> applied, EffectKind kind) {
        return applied.stream().filter(effect -> effect.kind() == kind).toList();
    }

    @Test
    void aHuntFeedsTheWeakestOfTheCrowdAlone() {
        FakeEnemyMob strong = FakeEnemyMob.at(400, 112).withHealth(500);
        FakeEnemyMob weak = FakeEnemyMob.at(410, 112).withHealth(50);
        EnemyFixtures.spawn(this.board, strong, weak);
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);

        breakLoose(tower);
        tickThrough(tower, THERE + 1, THERE + 1 + SECOND);

        assertThat(held(weak, EffectKind.SOULFIRE)).isPositive();
        assertThat(held(strong, EffectKind.SOULFIRE)).isZero();
    }

    @Test
    void aHuntLeapsOnlyWhenItsPreyIsKilledAndPoursMoreForEachSoulUpToItsMost() {
        FakeEnemyMob[] row = this.row(7);
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        breakLoose(tower);
        List<Float> pours = new ArrayList<>();

        for (int i = 0; i < row.length; i++) {
            if (i > 0) {
                tickThrough(tower, THERE + i, THERE + i);
            }
            pours.add(fuelApplied(row[i].appliedEffects(), EffectKind.SOULFIRE));
            row[i].invalidate();
        }

        float first = pours.getFirst();
        assertThat(first).isPositive();
        assertThat(pours.stream().map(pour -> pour / first).toList()).usingElementComparator(
                (a, b) -> Math.abs(a - b) < 0.02f ? 0 : Float.compare(a, b))
                .containsExactly(1f, 1.25f, 1.5f, 1.75f, 2f, 2f, 2f);
    }

    @Test
    void aHuntIsOverOnceItsPreyOutlivesItsStay() {
        this.row(2);
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        breakLoose(tower);

        int next = tickUntil(tower, THERE + 1, () -> tower.kind().lingering().looseCaptives().isEmpty());

        assertThat(next - THERE).isEqualTo(4 * SECOND);
    }

    @Test
    void aHuntIsOverWhenNobodyIsNearEnoughToLeapTo() {
        FakeEnemyMob prey = FakeEnemyMob.at(300, 112).withHealth(1);
        EnemyFixtures.spawn(this.board, prey, FakeEnemyMob.at(300 + 3.1 * BoardFixtures.SCALE, 112));
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        breakLoose(tower);
        prey.invalidate();

        tickThrough(tower, THERE + 1, THERE + 1);

        assertThat(tower.kind().lingering().looseCaptives()).isEmpty();
    }

    @Test
    void aHuntThatKeepsKillingIsOverAtItsLongest() {
        FakeEnemyMob[] row = this.row(7);
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        breakLoose(tower);

        int t = THERE + 1;
        while (!tower.kind().lingering().looseCaptives().isEmpty()) {
            tickThrough(tower, t, t);
            if ((t - THERE) % (2 * SECOND) == 0) {
                row[(t - THERE) / (2 * SECOND) - 1].invalidate();
            }
            t++;
        }

        assertThat(t - THERE).isEqualTo(10 * SECOND);
    }

    @Test
    void aHuntDazesEachEnemyRoundItsLandingsOnlyOnce() {
        FakeEnemyMob first = FakeEnemyMob.at(400, 112).withHealth(1);
        FakeEnemyMob second = FakeEnemyMob.at(410, 112).withHealth(2);
        FakeEnemyMob bystander = FakeEnemyMob.at(420, 112).withHealth(3);
        EnemyFixtures.spawn(this.board, first, second, bystander);
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        breakLoose(tower);
        first.invalidate();

        tickThrough(tower, THERE + 1, THERE + 8);

        assertThat(held(second, EffectKind.SOULFIRE)).isPositive();
        assertThat(stops(second.appliedEffects(), EffectKind.DAZED)).hasSize(1);
        assertThat(stops(bystander.appliedEffects(), EffectKind.DAZED)).hasSize(1);
    }

    /** The Freezes a storm of {@code tower} gives an enemy at its middle and one its edge reaches halfway through. */
    private static List<List<Effect>> freezesOfAStorm(GameWorld world, ComposedTower<ScorcherTower> tower) {
        FakeEnemyMob middle = FakeEnemyMob.at(400, 112);
        FakeEnemyMob late = FakeEnemyMob.at(400 + 1.6 * BoardFixtures.SCALE, 112);
        EnemyFixtures.spawn(world, middle, late);
        breakLoose(tower);
        tickUntil(tower, THERE + 1, () -> tower.kind().lingering().looseCaptives().isEmpty());
        return List.of(stops(middle.appliedEffects(), EffectKind.FREEZE), stops(late.appliedEffects(), EffectKind.FREEZE));
    }

    @Test
    void aStormsRoarFreezesForAsLongAsThePulsesEachEnemyTookUpToItsMost() {
        List<List<Effect>> freezes = freezesOfAStorm(this.board, this.tower(YETI, LOOSE));

        assertThat(freezes.getFirst()).singleElement()
                .satisfies(freeze -> assertThat(freeze.remainingTicks()).isEqualTo(Math.round(2.5f * SECOND)));
        assertThat(freezes.getLast()).singleElement()
                .satisfies(freeze -> assertThat(freeze.remainingTicks()).isEqualTo(Math.round(1.5f * SECOND)));
    }

    @Test
    void aStormsPulsesCountTowardNoFreezeButItsRoarIsLongerForATowerWhosePulsesDo() {
        List<List<Effect>> freezes = freezesOfAStorm(this.board, this.tower(YETI, LOOSE, SNAP));

        assertThat(freezes.getFirst()).singleElement()
                .satisfies(freeze -> assertThat(freeze.remainingTicks()).isEqualTo(Math.round(3.5f * SECOND)));
    }

    @Test
    void aCaptiveJustChainedIsNotSetLooseByTheReadySpellOfTheOneBefore() {
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, DRAGON, LOOSE);
        FakeEnemyMob prey = FakeEnemyMob.at(400, 112);
        SpellCaster before = readied(tower);
        EnemyFixtures.spawn(this.board, prey);

        tower.downgrade(DRAGON);
        boolean castByTheOneBefore = before.cast(SpellAim.at(new Vec2(400, 112)));
        SpellCaster after = tower.spellCaster().orElseThrow();
        boolean cast = after.cast(SpellAim.on(prey));

        assertThat(castByTheOneBefore).isFalse();
        assertThat(cast).isFalse();
        assertThat(after.ready()).isFalse();
        assertThat(tower.kind().lingering().looseCaptives()).isEmpty();
    }

    @Test
    void aCaptivesSpellOpensARoundPartWayDownItsCooldown() {
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, LOOSE);
        CooldownFixtures.letRunWith(this.board);

        tower.readyForWave();
        tickThrough(tower, 1, 1);

        AbilityState.Cooling opened = CooldownFixtures.of(tower);
        assertThat(opened.remainingTicks()).isPositive().isLessThan(opened.cooldown().ticks());
    }

    @Test
    void aCaptiveSwitchedInWhileAWaveIsOutStartsOnTheWholeOfItsOwnCooldown() {
        CooldownFixtures.letRunWith(this.board);
        ComposedTower<ScorcherTower> tower = this.tower(DAEMON, DRAGON, LOOSE);
        tickThrough(tower, 1, 1);
        Term before = CooldownFixtures.of(tower).term();
        tower.readyAbilities();
        tickThrough(tower, 2, 2);
        boolean readyBefore = CooldownFixtures.of(tower).isReady();

        tower.downgrade(DRAGON);
        tickThrough(tower, 3, 3);

        AbilityState.Cooling after = CooldownFixtures.of(tower);
        assertThat(readyBefore).isTrue();
        assertThat(after.term()).isNotEqualTo(before);
        assertThat(after.remainingTicks()).isEqualTo(after.cooldown().ticks());
    }
}
