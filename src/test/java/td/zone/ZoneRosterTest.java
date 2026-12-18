package td.zone;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EffectTaker;
import td.enemy.EnemyMob;
import td.fixtures.FakeEnemyMob;
import td.fixtures.WorldFixtures;
import td.stat.DisruptionPenalty;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ZoneRosterTest {

    private static final int RADIUS = 50;
    private static final int LIFETIME = 100;
    private static final int STRENGTH = 100;
    private static final ZonePulse.Slow SLOW = new ZonePulse.Slow(0.3f, 15);
    private static final int FREEZE_PULSES = 3;

    private final GameWorld world = WorldFixtures.newWorld();
    private final FakeZoneOwner owner = new FakeZoneOwner();

    private Zone zone(ZoneKind kind) {
        return new Zone(kind, 100, 100, RADIUS, LIFETIME, ZonePulse.of(STRENGTH).withSlow(SLOW), this.owner);
    }

    /** Frost ground whose every {@link #FREEZE_PULSES}th counted pulse freezes. */
    private Zone frost() {
        return this.frostAt(100);
    }

    private Zone frostAt(double x) {
        return new Zone(ZoneKind.FROST_GROUND, x, 100, RADIUS, LIFETIME, ZonePulse.of(STRENGTH).withSlow(SLOW)
                .withFreeze(new ZonePulse.Freeze(FREEZE_PULSES, 30)), this.owner);
    }

    private long applied(FakeEnemyMob enemy, EffectKind kind) {
        return enemy.appliedEffects().stream().map(Effect::kind).filter(kind::equals).count();
    }

    private void tick(int from, int to) {
        for (int t = from; t < to; t++) {
            this.world.zones().doTick(t);
        }
    }

    @Test
    void aBurningGroundSetsEveryEnemyInsideAlightHiddenOnesIncludedAndLeavesTheOthersAlone() {
        FakeEnemyMob inside = FakeEnemyMob.at(100, 100);
        FakeEnemyMob hidden = FakeEnemyMob.ghostAt(120, 100);
        FakeEnemyMob outside = FakeEnemyMob.at(100 + RADIUS + 10, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{inside, hidden, outside});
        this.world.zones().add(this.zone(ZoneKind.BURNING_GROUND));

        this.tick(1, 2);

        assertThat(inside.hasEffect(EffectKind.BURN)).isTrue();
        assertThat(hidden.hasEffect(EffectKind.BURN)).isTrue();
        assertThat(outside.activeEffectKinds()).isEmpty();
    }

    @Test
    void aZonePulsesTheTickItIsMadeThenTwiceASecond() {
        FakeEnemyMob enemy = FakeEnemyMob.at(100, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        this.world.zones().add(this.zone(ZoneKind.BURNING_GROUND));

        this.tick(3, 4);
        long onTheFirstTick = this.applied(enemy, EffectKind.BURN);
        this.tick(4, 10);
        long beforeTheNextPulse = this.applied(enemy, EffectKind.BURN);
        this.tick(10, 11);

        assertThat(onTheFirstTick).isEqualTo(1);
        assertThat(beforeTheNextPulse).isEqualTo(1);
        assertThat(this.applied(enemy, EffectKind.BURN)).isEqualTo(2);
    }

    @Test
    void aZoneEndsWhenItsLifeIsOver() {
        this.world.zones().add(this.zone(ZoneKind.TAR));

        this.tick(0, LIFETIME - 1);
        int whileItLasts = this.world.zones().zones().size();
        this.tick(LIFETIME - 1, LIFETIME);

        assertThat(whileItLasts).isEqualTo(1);
        assertThat(this.world.zones().zones()).isEmpty();
    }

    @Test
    void twoZonesOfOneKindNeverStackAnEnemyInBothTakesOnePulse() {
        FakeEnemyMob enemy = FakeEnemyMob.at(100, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        this.world.zones().add(this.zone(ZoneKind.BURNING_GROUND));
        this.world.zones().add(this.zone(ZoneKind.BURNING_GROUND));

        this.tick(10, 11);

        assertThat(this.applied(enemy, EffectKind.BURN)).isEqualTo(1);
    }

    @Test
    void zonesOfDifferentKindsBothTouchAnEnemyStandingInThem() {
        FakeEnemyMob enemy = FakeEnemyMob.at(100, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        this.world.zones().add(this.zone(ZoneKind.BURNING_GROUND));
        this.world.zones().add(this.zone(ZoneKind.TAR));

        this.tick(10, 11);

        assertThat(enemy.activeEffectKinds()).contains(EffectKind.BURN, EffectKind.TARRED, EffectKind.POISON);
    }

    @Test
    void tarSlowsPoisonsAndLeavesAnEnemyTarred() {
        FakeEnemyMob enemy = FakeEnemyMob.at(100, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        this.world.zones().add(this.zone(ZoneKind.TAR));

        this.tick(10, 11);

        assertThat(enemy.activeEffectKinds()).contains(EffectKind.TARRED, EffectKind.POISON);
    }

    @Test
    void groundFreezesAnEnemyThatStaysItsPulsesAndNotBefore() {
        FakeEnemyMob enemy = FakeEnemyMob.at(100, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        this.world.zones().add(this.frost());
        int allButLast = (FREEZE_PULSES - 1) * ZoneEffects.PULSE_TICKS;

        this.tick(0, allButLast);
        boolean frozenTooSoon = enemy.hasEffect(EffectKind.FREEZE);
        this.tick(allButLast, allButLast + 1);

        assertThat(frozenTooSoon).isFalse();
        assertThat(this.applied(enemy, EffectKind.CHILL)).isEqualTo(FREEZE_PULSES);
        assertThat(this.applied(enemy, EffectKind.FREEZE)).isEqualTo(1);
    }

    @Test
    void frostGroundHitsEachPulseForItsStrengthAsMagicAndChillsByItsSlow() {
        FakeEnemyMob enemy = FakeEnemyMob.at(100, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        this.world.zones().add(this.zone(ZoneKind.FROST_GROUND));

        this.tick(0, ZoneEffects.PULSE_TICKS + 1);

        assertThat(enemy.hits()).containsExactly(Damage.magic(STRENGTH), Damage.magic(STRENGTH));
        assertThat(enemy.activeEffect(EffectKind.CHILL).orElseThrow().slowStrength()).isEqualTo(SLOW.strength());
    }

    @Test
    void groundThatFeedsAPoolDealsNothingAtOnceAndTarSlowsByItsPulsesSlow() {
        FakeEnemyMob enemy = FakeEnemyMob.at(100, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        this.world.zones().add(this.zone(ZoneKind.TAR));

        this.tick(0, 1);

        assertThat(enemy.hits()).isEmpty();
        assertThat(enemy.activeEffect(EffectKind.TARRED).orElseThrow().slowStrength()).isEqualTo(SLOW.strength());
    }

    @Test
    void aFrozenEnemyCountsNoPulsesSoTheFreezeAfterItThawsTakesTheFullCount() {
        FakeEnemyMob enemy = FakeEnemyMob.at(100, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        this.world.zones().add(this.frost());
        int frozen = (FREEZE_PULSES - 1) * ZoneEffects.PULSE_TICKS + 1;
        this.tick(0, frozen);
        int countAsItFreezes = enemy.tally(EffectKind.FREEZE);
        int thawed = frozen + FREEZE_PULSES * ZoneEffects.PULSE_TICKS;
        this.tick(frozen, thawed);
        enemy.expire(EffectKind.FREEZE);
        int countAsItThaws = enemy.tally(EffectKind.FREEZE);
        int allButLast = thawed + (FREEZE_PULSES - 1) * ZoneEffects.PULSE_TICKS;

        this.tick(thawed, allButLast);
        boolean frozenTooSoon = enemy.hasEffect(EffectKind.FREEZE);
        this.tick(allButLast, allButLast + ZoneEffects.PULSE_TICKS);

        assertThat(countAsItThaws).isEqualTo(countAsItFreezes);
        assertThat(frozenTooSoon).isFalse();
        assertThat(this.applied(enemy, EffectKind.FREEZE)).isEqualTo(2);
    }

    @Test
    void aFreezeFromElsewherePausesTheFrostCountWithoutLosingIt() {
        FakeEnemyMob enemy = FakeEnemyMob.at(100, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        this.world.zones().add(this.frost());
        int allButLast = (FREEZE_PULSES - 1) * ZoneEffects.PULSE_TICKS;
        this.tick(0, allButLast);
        enemy.applyEffect(Effect.freeze(LIFETIME, DamageSink.none()));
        this.tick(allButLast, allButLast + 2 * ZoneEffects.PULSE_TICKS);
        enemy.expire(EffectKind.FREEZE);

        int thawed = allButLast + 2 * ZoneEffects.PULSE_TICKS;
        this.tick(thawed, thawed + 1);

        assertThat(this.applied(enemy, EffectKind.FREEZE)).isEqualTo(2);
    }

    @Test
    void thePulseThatCompletesTheCountFreezesWhicheverGroundItComesFromAndThoughTheEnemyLeftOne() {
        FakeEnemyMob enemy = FakeEnemyMob.at(100, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        this.world.zones().add(this.frost());
        this.world.zones().add(this.frostAt(400));
        int allButLast = (FREEZE_PULSES - 1) * ZoneEffects.PULSE_TICKS;
        this.tick(0, allButLast);
        enemy.moveTo(250, 100);
        this.tick(allButLast, allButLast + ZoneEffects.PULSE_TICKS);
        int onTheOther = allButLast + ZoneEffects.PULSE_TICKS;
        boolean frozenBefore = enemy.hasEffect(EffectKind.FREEZE);

        enemy.moveTo(400, 100);
        this.tick(onTheOther, onTheOther + 1);

        assertThat(frozenBefore).isFalse();
        assertThat(this.applied(enemy, EffectKind.FREEZE)).isEqualTo(1);
    }

    @Test
    void aPulseThatCannotFreezeCountsNothingTowardAFreeze() {
        FakeEnemyMob enemy = FakeEnemyMob.at(100, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        this.world.zones().add(this.zone(ZoneKind.FROST_GROUND));

        this.tick(0, FREEZE_PULSES * ZoneEffects.PULSE_TICKS);

        assertThat(enemy.tally(EffectKind.FREEZE)).isZero();
    }

    @Test
    void aGroundHitsAFrozenEnemyItsFrozenTimesItsStrengthAndAnyOtherItsStrength() {
        FakeEnemyMob frozen = FakeEnemyMob.at(100, 100);
        FakeEnemyMob free = FakeEnemyMob.at(110, 100);
        frozen.applyEffect(Effect.freeze(LIFETIME, DamageSink.none()));
        this.world.enemies().setEnemies(new EnemyMob[]{frozen, free});
        float times = 3f;
        this.world.zones().add(new Zone(ZoneKind.FROST_GROUND, 100, 100, RADIUS, LIFETIME,
                ZonePulse.of(STRENGTH).withFrozenTimes(times), this.owner));

        this.tick(0, 1);

        assertThat(frozen.hits()).containsExactly(Damage.magic(Math.round(STRENGTH * times)));
        assertThat(free.hits()).containsExactly(Damage.magic(STRENGTH));
    }

    @Test
    void aShareOfAPulseHitsAFrozenEnemyTheShareOfItsFrozenStrengthAndAnyOtherTheShareOfItsStrength() {
        FakeEnemyMob frozen = FakeEnemyMob.at(100, 100);
        FakeEnemyMob free = FakeEnemyMob.at(110, 100);
        frozen.applyEffect(Effect.freeze(LIFETIME, DamageSink.none()));
        float times = 3f;
        float share = 0.5f;
        ZonePulse carried = ZonePulse.of(STRENGTH).withFrozenTimes(times).shareOf(share);

        ZoneEffects.touch(ZoneKind.FROST_GROUND, carried, this.owner, frozen);
        ZoneEffects.touch(ZoneKind.FROST_GROUND, carried, this.owner, free);

        assertThat(frozen.hits()).containsExactly(Damage.magic(Math.round(STRENGTH * share * times)));
        assertThat(free.hits()).containsExactly(Damage.magic(Math.round(STRENGTH * share)));
    }

    @Test
    void aGroundHoldsItsMarkOnAnEnemyWhileItStandsThereAndLetsItGoOnceItStepsOff() {
        ZoneKind marking = Arrays.stream(ZoneKind.values()).filter(kind -> kind.marks().isPresent()).findFirst()
                .orElseThrow();
        EffectKind mark = marking.marks().orElseThrow();
        FakeEnemyMob enemy = FakeEnemyMob.at(100, 100);
        this.world.enemies().setEnemies(new EnemyMob[]{enemy});
        this.world.zones().add(new Zone(marking, 100, 100, RADIUS, 10 * LIFETIME, ZonePulse.of(0), this.owner));
        int standing = 3 * ZoneEffects.PULSE_TICKS;
        boolean heldThroughout = true;
        for (int t = 0; t < standing; t++) {
            this.world.zones().doTick(t);
            enemy.tickEffects();
            heldThroughout &= enemy.hasEffect(mark);
        }

        enemy.moveTo(100 + 2 * RADIUS, 100);
        for (int t = standing; t < standing + 2 * ZoneEffects.PULSE_TICKS; t++) {
            this.world.zones().doTick(t);
            enemy.tickEffects();
        }

        assertThat(heldThroughout).isTrue();
        assertThat(enemy.hasEffect(mark)).isFalse();
    }

    @Test
    void aMineGoesOffTheTickTheFirstEnemyStepsWithinItAndIsThenSpent() {
        FakeEnemyMob first = FakeEnemyMob.at(100, 100);
        FakeEnemyMob second = FakeEnemyMob.at(105, 100);
        List<EffectTaker> by = new ArrayList<>();
        this.world.zones().add(Zone.wardMine(100, 100, 10, LIFETIME, this.owner, (_, enemy) -> by.add(enemy)));
        this.world.enemies().setEnemies(new EnemyMob[]{FakeEnemyMob.at(500, 500)});
        int armed = Math.round(TickRate.TICKS_PER_SECOND) + 1;
        this.tick(0, armed);
        this.world.enemies().setEnemies(new EnemyMob[]{first, second});

        this.tick(armed, armed + 1);
        this.tick(armed + 1, armed + 20);

        assertThat(by).containsExactly(first);
        assertThat(this.world.zones().zones()).isEmpty();
    }

    @Test
    void aWardMineNobodyCanSetOffUntilItHasLainASecond() {
        List<EffectTaker> by = new ArrayList<>();
        this.world.zones().add(Zone.wardMine(100, 100, 10, LIFETIME, this.owner, (_, enemy) -> by.add(enemy)));
        this.world.enemies().setEnemies(new EnemyMob[]{FakeEnemyMob.at(100, 100)});
        int armingTicks = Math.round(TickRate.TICKS_PER_SECOND);

        this.tick(0, armingTicks);
        boolean wentOffUnarmed = !by.isEmpty();
        this.tick(armingTicks, armingTicks + 1);

        assertThat(wentOffUnarmed).isFalse();
        assertThat(by).hasSize(1);
    }

    @Test
    void aZoneThatLastsTheWaveFadesOutOnlyOnceTheWaveEnds() {
        this.world.zones().add(Zone.haste(100, 100, RADIUS, Zone.UNTIL_WAVE_END, this.owner));

        this.tick(0, 10 * LIFETIME);
        int beforeTheWaveEnds = this.world.zones().zones().size();
        this.world.zones().endWave();
        this.tick(10 * LIFETIME, 10 * LIFETIME + Zone.SETTLE_TICKS);

        assertThat(beforeTheWaveEnds).isEqualTo(1);
        assertThat(this.world.zones().zones()).isEmpty();
    }

    @Test
    void onceTheWaveEndsEveryZoneFadesOutOverTheSettleWhateverLifeItHadLeft() {
        Zone lasting = Zone.haste(100, 100, RADIUS, 1000 * LIFETIME, this.owner);
        this.world.zones().add(lasting);
        this.tick(0, 1);
        float before = lasting.lifeLeft();

        this.world.zones().endWave();
        this.tick(1, 1 + Zone.SETTLE_TICKS / 2);
        float halfway = lasting.lifeLeft();
        this.tick(1 + Zone.SETTLE_TICKS / 2, 1 + Zone.SETTLE_TICKS);

        assertThat(halfway).isLessThan(before).isGreaterThan(0f);
        assertThat(this.world.zones().zones()).isEmpty();
    }

    @Test
    void aZoneWhoseOwnerLeftTheBoardFadesOutOverTheSettleWhateverLifeItHadLeft() {
        Zone lasting = Zone.haste(100, 100, RADIUS, 1000 * LIFETIME, this.owner);
        this.world.zones().add(lasting);
        this.tick(0, 1);
        float before = lasting.lifeLeft();

        this.owner.leave();
        this.tick(1, 1 + Zone.SETTLE_TICKS / 2);
        float halfway = lasting.lifeLeft();
        this.tick(1 + Zone.SETTLE_TICKS / 2, 1 + Zone.SETTLE_TICKS);

        assertThat(halfway).isLessThan(before).isGreaterThan(0f);
        assertThat(this.world.zones().zones()).isEmpty();
    }

    @Test
    void aZoneMadeAfterTheWaveEndedFadesToo() {
        this.world.zones().endWave();

        this.world.zones().add(Zone.haste(100, 100, RADIUS, 1000 * LIFETIME, this.owner));
        this.tick(0, Zone.SETTLE_TICKS);

        assertThat(this.world.zones().zones()).isEmpty();
    }

    @Test
    void aMineIsLookedAtEveryTickNotOnlyOnAPulse() {
        FakeEnemyMob walker = FakeEnemyMob.at(500, 500);
        int[] goneOff = {0};
        this.world.zones().add(Zone.wardMine(100, 100, 10, LIFETIME, this.owner, (_, _) -> goneOff[0]++));
        this.world.enemies().setEnemies(new EnemyMob[]{walker});
        int armed = Math.round(TickRate.TICKS_PER_SECOND) + 1;
        this.tick(0, armed + 2);

        walker.moveTo(100, 100);
        this.tick(armed + 2, armed + 3);

        assertThat(goneOff[0]).isEqualTo(1);
    }

    @Test
    void twoFieldsOfOneKindNeverStackAndTwoKindsAdd() {
        this.world.zones().add(Zone.jamming(0, 0, RADIUS, Zone.UNTIL_WAVE_END, new DisruptionPenalty(0.2f, 0.5f),
                ZoneOwner.nobody()));
        this.world.zones().add(Zone.jamming(0, 0, RADIUS, Zone.UNTIL_WAVE_END, new DisruptionPenalty(0.4f, 1f),
                ZoneOwner.nobody()));
        this.world.zones().add(Zone.blinding(0, 0, RADIUS, Zone.UNTIL_WAVE_END, DisruptionPenalty.blinding(0.5f),
                ZoneOwner.nobody()));

        DisruptionPenalty penalty = this.world.zones().disruptionAt(0, 0);

        assertThat(penalty).isEqualTo(new DisruptionPenalty(0.4f, 1f, 0.5f));
    }
}
