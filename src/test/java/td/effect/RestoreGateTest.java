package td.effect;

import org.junit.jupiter.api.Test;
import td.damage.AttackOrigin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** What a hex that turns restores takes of each one, and what it leaves to land. */
class RestoreGateTest {

    private static final int LONG = 1000;
    private static final int POOL = 1000;
    private static final float ENDLESS = Float.MAX_VALUE;
    private static final float WORTH = 2f;

    private final ActiveEffects live = new ActiveEffects();
    private final RestoreGate gate = new RestoreGate(this.live);

    /** Puts a hex that turns {@code pool} units on; the answer is what it makes of a heal already there. */
    private RestoreGate.Arrival hex(float pool) {
        this.live.apply(Effect.backlash(LONG, pool, DamageSink.none()));
        return this.gate.began(WORTH);
    }

    private static Effect shield(float units) {
        return Effect.shield(units, LONG, DamageSink.none());
    }

    private static Effect heal(int perTick, int ticks) {
        return Effect.heal(perTick, ticks, DamageSink.none());
    }

    @Test
    void withNoHexOnItHealthComesBackWhole() {
        RestoreGate.Turn turn = this.gate.health(POOL);

        assertThat(turn.isNone()).isTrue();
    }

    @Test
    void aPoolIsSpentAcrossRestoresAndTheHexEndsOnceNothingIsLeftOfIt() {
        this.hex(POOL);

        RestoreGate.Turn first = this.gate.health(POOL / 4);
        boolean hexedAfterTheFirst = this.gate.turns();
        RestoreGate.Arrival second = this.gate.arriving(shield(POOL * 3 / 4f), WORTH);

        assertThat(first.struck()).isEqualTo(POOL / 4);
        assertThat(first.spent()).isFalse();
        assertThat(hexedAfterTheFirst).isTrue();
        assertThat(second.turn().struck()).isEqualTo(POOL * 3 / 4);
        assertThat(second.turn().spent()).isTrue();
        assertThat(second.left()).isEmpty();
        assertThat(this.gate.turns()).isFalse();
    }

    @Test
    void healthPastWhatThePoolHasLeftIsNotStruck() {
        this.hex(POOL);

        RestoreGate.Turn turn = this.gate.health(POOL * 3);

        assertThat(turn.struck()).isEqualTo(POOL);
    }

    @Test
    void aShieldLargerThanWhatThePoolHasLeftStrikesForThatAndIsLeftThinnerByIt() {
        this.hex(POOL);

        RestoreGate.Arrival arrival = this.gate.arriving(shield(POOL * 3), WORTH);

        assertThat(arrival.turn().struck()).isEqualTo(POOL);
        assertThat(arrival.left().map(Effect::shieldRemaining).orElseThrow()).isCloseTo(POOL * 2, within(1f));
    }

    @Test
    void aHealStrikesForAllItWouldGiveAtWhatRecoveryIsWorth() {
        this.hex(ENDLESS);

        RestoreGate.Arrival arrival = this.gate.arriving(heal(30, 50), WORTH);

        assertThat(arrival.turn().struck()).isEqualTo(30 * 50 * 2);
        assertThat(arrival.left()).isEmpty();
    }

    @Test
    void aHealLargerThanWhatThePoolHasLeftStrikesForThatAndIsLeftShorterInProportion() {
        this.hex(POOL);

        RestoreGate.Arrival arrival = this.gate.arriving(heal(20, 100), WORTH);

        assertThat(arrival.turn().struck()).isEqualTo(POOL);
        assertThat(arrival.left().map(Effect::remainingTicks)).hasValue(75);
        assertThat(arrival.left().map(Effect::healPerTick)).hasValue(20);
    }

    @Test
    void aHealRenewedBeforeItRanOutStrikesOnlyWhatTheRenewalAdds() {
        AttackOrigin mender = AttackOrigin.fresh();
        this.hex(ENDLESS);
        this.gate.arriving(heal(30, 50).from(mender), WORTH);
        for (int tick = 0; tick < 20; tick++) {
            this.gate.tick();
        }

        RestoreGate.Arrival renewed = this.gate.arriving(heal(30, 50).from(mender), WORTH);

        assertThat(renewed.turn().struck()).isEqualTo(30 * 20 * 2);
        assertThat(renewed.left()).isEmpty();
    }

    @Test
    void aHealAlreadyOnComesOffAndStrikesForWhatItHasLeftWhenTheHexGoesOn() {
        this.live.apply(heal(30, 50));

        RestoreGate.Arrival had = this.hex(ENDLESS);

        assertThat(had.turn().struck()).isEqualTo(30 * 50 * 2);
        assertThat(this.live.has(EffectKind.HEAL)).isFalse();
    }

    @Test
    void aNewHexForgetsTheHealsTheLastOneTurned() {
        AttackOrigin mender = AttackOrigin.fresh();
        this.hex(ENDLESS);
        this.gate.arriving(heal(30, 50).from(mender), WORTH);
        this.live.consume(EffectKind.BACKLASH);
        this.live.apply(heal(30, 50).from(mender));

        RestoreGate.Arrival had = this.hex(ENDLESS);

        assertThat(had.turn().struck()).isEqualTo(30 * 50 * 2);
    }

    @Test
    void anEffectThatNeitherHealsNorShieldsPassesUntouched() {
        Effect slow = Effect.chill(0.5f, LONG, DamageSink.none());
        this.hex(POOL);

        RestoreGate.Arrival arrival = this.gate.arriving(slow, WORTH);

        assertThat(arrival.turn().isNone()).isTrue();
        assertThat(arrival.left()).containsSame(slow);
    }
}
