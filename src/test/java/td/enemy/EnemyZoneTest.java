package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.DisruptionPenalty;
import td.util.TickRate;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZoneOwner;
import td.zone.ZonePulse;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** The ground enemies leave, working on real mobs. */
class EnemyZoneTest {

    private static final int CELL = BoardFixtures.SCALE;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    private DefinedEnemyMob anEnemy() {
        return EnemyFixtures.plainMob(this.world, 60, 3);
    }

    @Test
    void healingGroundHealsWhateverEnemyStandsOnIt() {
        DefinedEnemyMob ally = this.anEnemy();
        this.world.zones().add(Zone.healing(ally.getX(), ally.getY(), CELL, 100, 50, ZoneOwner.nobody()));

        this.world.zones().doTick(1);

        assertThat(ally.hasEffect(EffectKind.HEAL)).isTrue();
    }

    @Test
    void hasteGroundSpeedsUpWhatCrossesIt() {
        DefinedEnemyMob runner = this.anEnemy();
        this.world.zones().add(Zone.haste(runner.getX(), runner.getY(), CELL, Zone.UNTIL_WAVE_END, ZoneOwner.nobody()));

        this.world.zones().doTick(1);

        assertThat(runner.hasEffect(EffectKind.HASTENED)).isTrue();
    }

    @Test
    void aFreezeStillStopsAHastenedEnemy() {
        DefinedEnemyMob runner = this.anEnemy();
        runner.applyEffect(Effect.hastened(20, DamageSink.none()));

        runner.applyEffect(Effect.freeze(20, DamageSink.none()));

        assertThat(runner.getSpeed()).isZero();
    }

    @Test
    void aWardMineAnEnemyLeavesShieldsTheFirstEnemyToStepOnItByItsPoints() {
        DefinedEnemyMob miner = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("miner")
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        LeaveZoneAction.wardMine(1f, 1000, 20f)))));
        DefinedEnemyMob walker = this.anEnemy();
        miner.doTick(1);
        Zone mine = this.world.zones().zones().stream().filter(zone -> zone.kind() == ZoneKind.WARD_MINE).findFirst()
                .orElseThrow();
        miner.jumpToDistance(600);
        walker.jumpToDistance(600);
        int armed = Math.round(TickRate.TICKS_PER_SECOND);
        for (int t = 2; t <= armed + 1; t++) {
            this.world.zones().doTick(t);
        }

        walker.jumpToDistance(mine.x());
        this.world.zones().doTick(armed + 2);

        assertThat(walker.appearance().shield().max()).isEqualTo(20f);
        assertThat(miner.hasEffect(EffectKind.SHIELD)).isFalse();
        assertThat(this.world.zones().zones()).doesNotContain(mine);
    }

    @Test
    void blindingFieldsNeverStackTheStrongestCounts() {
        this.world.zones().add(Zone.blinding(0, 0, CELL, Zone.UNTIL_WAVE_END, DisruptionPenalty.blinding(0.5f),
                ZoneOwner.nobody()));
        this.world.zones().add(Zone.blinding(0, 0, CELL, Zone.UNTIL_WAVE_END, DisruptionPenalty.blinding(0.75f),
                ZoneOwner.nobody()));

        assertThat(this.world.zones().disruptionAt(0, 0).missChance()).isEqualTo(0.75f);
    }

    @Test
    void aTimedBlindingFieldAnEnemyLeavesAsItDiesEndsWhenItsTimeIsUp() {
        int lifetime = 10;
        DefinedEnemyMob blinder = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("blinder")
                .withAbilities(List.of(new Ability(AbilityTerm.BLINDING_BURST, new OnDeathTrigger(),
                        LeaveZoneAction.blindingField(1f, lifetime, 0.75f)))));

        blinder.doDamage(Damage.magic(blinder.getHealth() * 2));
        blinder.doTick(1);
        boolean leftOne = this.world.zones().zones().stream().anyMatch(zone -> zone.kind() == ZoneKind.BLINDING_FIELD);
        for (int t = 2; t <= lifetime + 2; t++) {
            this.world.zones().doTick(t);
        }

        assertThat(leftOne).isTrue();
        assertThat(this.world.zones().zones()).noneMatch(zone -> zone.kind() == ZoneKind.BLINDING_FIELD);
    }

    @Test
    void aJammingFieldAnEnemyLeavesAsItDiesSlowsAndShortensTheTowersInsideIt() {
        DefinedEnemyMob stinger = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("stinger")
                .withAbilities(List.of(new Ability(AbilityTerm.BLINDING_BURST, new OnDeathTrigger(),
                        LeaveZoneAction.jammingField(1f, 0.3f, 0.5f)))));
        double x = stinger.getX();
        double y = stinger.getY();

        stinger.doDamage(Damage.magic(stinger.getHealth() * 2));
        stinger.doTick(1);

        assertThat(this.world.zones().disruptionAt(x, y)).isEqualTo(new DisruptionPenalty(0.3f, 0.5f));
        assertThat(this.world.zones().disruptionAt(x + 3 * CELL, y).isNone()).isTrue();
    }

    @Test
    void twoFieldsOfOneKindNeverStackAndTwoKindsAdd() {
        this.world.zones().add(Zone.jamming(0, 0, CELL, Zone.UNTIL_WAVE_END, new DisruptionPenalty(0.2f, 0.5f),
                ZoneOwner.nobody()));
        this.world.zones().add(Zone.jamming(0, 0, CELL, Zone.UNTIL_WAVE_END, new DisruptionPenalty(0.4f, 1f),
                ZoneOwner.nobody()));
        this.world.zones().add(Zone.blinding(0, 0, CELL, Zone.UNTIL_WAVE_END, DisruptionPenalty.blinding(0.5f),
                ZoneOwner.nobody()));

        DisruptionPenalty penalty = this.world.zones().disruptionAt(0, 0);

        assertThat(penalty).isEqualTo(new DisruptionPenalty(0.4f, 1f, 0.5f));
    }

    @Test
    void hardeningGroundHealsAndAddsMagicResist() {
        DefinedEnemyMob ally = this.anEnemy();
        this.world.zones().add(Zone.hardening(ally.getX(), ally.getY(), CELL, 100, 50, ZoneOwner.nobody()));

        this.world.zones().doTick(1);

        assertThat(ally.hasEffect(EffectKind.HEAL)).isTrue();
        assertThat(ally.hasEffect(EffectKind.SPELLPROOF)).isTrue();
    }

    @Test
    void rainPutsOutTheBurnOfWhatStandsInIt() {
        DefinedEnemyMob burning = this.anEnemy();
        burning.applyEffect(Effect.burn(Damage.magic(5000), DamageSink.none()));
        this.world.zones().add(Zone.rain(burning.getX(), burning.getY(), CELL, 100, 50, ZoneOwner.nobody()));

        this.world.zones().doTick(1);

        assertThat(burning.hasEffect(EffectKind.BURN)).isFalse();
        assertThat(burning.hasEffect(EffectKind.HEAL)).isTrue();
    }

    @Test
    void aParcelSpeedsUpTheFirstEnemyToStepOnItOnceArmed() {
        DefinedEnemyMob courier = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("courier")
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new OnceTrigger(1),
                        LeaveZoneAction.parcel(1f, 1000, 60)))));
        DefinedEnemyMob walker = this.anEnemy();
        DefinedEnemyMob second = this.anEnemy();
        courier.doTick(1);
        Zone parcel = this.world.zones().zones().stream().filter(zone -> zone.kind() == ZoneKind.PARCEL).findFirst()
                .orElseThrow();
        this.world.zones().doTick(2);
        boolean takenBeforeArmed = walker.hasEffect(EffectKind.SPRINTING);
        courier.jumpToDistance(600);
        walker.jumpToDistance(600);
        second.jumpToDistance(600);
        int armed = Math.round(TickRate.TICKS_PER_SECOND);
        for (int t = 3; t <= armed + 1; t++) {
            this.world.zones().doTick(t);
        }

        walker.jumpToDistance(parcel.x());
        this.world.zones().doTick(armed + 2);
        second.jumpToDistance(parcel.x());
        this.world.zones().doTick(armed + 3);

        assertThat(takenBeforeArmed).isFalse();
        assertThat(walker.hasEffect(EffectKind.SPRINTING)).isTrue();
        assertThat(second.hasEffect(EffectKind.SPRINTING)).isFalse();
        assertThat(courier.hasEffect(EffectKind.SPRINTING)).isFalse();
    }

    @Test
    void anAirborneEnemyIsNotTouchedByTheGroundItNamesButStillByTheRest() {
        DefinedEnemyMob flier = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("flier")
                .withTraits(List.of(GroundTrait.airborne())));
        DefinedEnemyMob walker = this.anEnemy();
        this.world.zones().add(new Zone(ZoneKind.BURNING_GROUND, flier.getX(), flier.getY(), CELL, 100,
                ZonePulse.of(100), ZoneOwner.nobody()));
        this.world.zones().add(Zone.healing(flier.getX(), flier.getY(), CELL, 100, 50, ZoneOwner.nobody()));

        this.world.zones().doTick(1);

        assertThat(walker.hasEffect(EffectKind.BURN)).isTrue();
        assertThat(flier.hasEffect(EffectKind.BURN)).isFalse();
        assertThat(flier.hasEffect(EffectKind.HEAL)).isTrue();
    }

    @Test
    void aSureFootedEnemyTakesAGroundsDamageButNotItsHold() {
        DefinedEnemyMob runner = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("runner")
                .withTraits(List.of(GroundTrait.sureFooted())));
        float speed = runner.getSpeed();
        ZonePulse holding = ZonePulse.of(100).withSlow(new ZonePulse.Slow(0.5f, 15)).withFreeze(new ZonePulse.Freeze(1, 30));
        this.world.zones().add(new Zone(ZoneKind.TAR, runner.getX(), runner.getY(), CELL, 100, holding, ZoneOwner.nobody()));
        this.world.zones().add(new Zone(ZoneKind.FROST_GROUND, runner.getX(), runner.getY(), CELL, 100, holding,
                ZoneOwner.nobody()));

        this.world.zones().doTick(1);
        this.world.zones().doTick(2);

        assertThat(runner.hasEffect(EffectKind.POISON)).isTrue();
        assertThat(runner.getSpeed()).isEqualTo(speed);
        assertThat(runner.activeEffectKinds()).doesNotContain(EffectKind.TARRED, EffectKind.CHILL, EffectKind.FREEZE);
    }
}
