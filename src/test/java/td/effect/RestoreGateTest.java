package td.effect;

import org.junit.jupiter.api.Test;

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

    /** Puts a hex that turns {@code pool} units on. */
    private void hex(float pool) {
        this.live.apply(Effect.backlash(LONG, pool, DamageSink.none()));
    }

    private static Effect shield(float units) {
        return Effect.shield(units, LONG, DamageSink.none());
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
        RestoreGate.Arrival second = this.gate.arriving(shield(POOL * 3 / 4f / WORTH), WORTH);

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
    void aShieldStrikesForWhatItWouldHoldAtWhatRecoveryIsWorthAndDoesNotGoOn() {
        this.hex(ENDLESS);

        RestoreGate.Arrival arrival = this.gate.arriving(shield(POOL), WORTH);

        assertThat(arrival.turn().struck()).isEqualTo(Math.round(POOL * WORTH));
        assertThat(arrival.left()).isEmpty();
    }

    @Test
    void aShieldWorthMoreThanWhatThePoolHasLeftStrikesForThatAndIsLeftThinnerByIt() {
        this.hex(POOL);

        RestoreGate.Arrival arrival = this.gate.arriving(shield(POOL * 3), WORTH);

        assertThat(arrival.turn().struck()).isEqualTo(POOL);
        assertThat(arrival.left().map(Effect::shieldRemaining).orElseThrow())
                .isCloseTo(POOL * 3 - POOL / WORTH, within(1f));
    }

    @Test
    void aHealGoesOnWholeForItsTicksToBeTakenAsTheyCome() {
        Effect heal = Effect.heal(30, 50, DamageSink.none());
        this.hex(ENDLESS);

        RestoreGate.Arrival arrival = this.gate.arriving(heal, WORTH);

        assertThat(arrival.turn().isNone()).isTrue();
        assertThat(arrival.left()).containsSame(heal);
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
