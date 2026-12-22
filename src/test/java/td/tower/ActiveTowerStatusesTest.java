package td.tower;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ActiveTowerStatusesTest {

    private static final TowerStatus HASTE = TowerStatus.timed(TowerTerm.HASTE, TowerModifiers.attackSpeed(1f), 100);
    private static final TowerStatus FRENZY = TowerStatus.nextShots(TowerTerm.FRENZY, 3, TowerModifiers.attackSpeed(1f));

    private static final int TIMED_TICKS = 100;
    /** A tick a second grant comes on, after the first and before it would end. */
    private static final int LATER = 10;

    private final ActiveTowerStatuses statuses = new ActiveTowerStatuses();

    @Test
    void aSameIdGrantRestartsTheClock() {
        this.statuses.grant(HASTE, 0, 1f);
        this.statuses.grant(HASTE, 50, 1f);

        boolean expiredAtFirstEnd = this.statuses.expire(100);

        assertThat(expiredAtFirstEnd).isFalse();
        assertThat(this.statuses.expire(150)).isTrue();
        assertThat(this.statuses.modifiers().isNone()).isTrue();
    }

    @Test
    void aShotStatusIsSpentOneShotAtATime() {
        this.statuses.grant(FRENZY, 0, 1f);

        this.statuses.spendShot();
        this.statuses.spendShot();
        boolean stillThere = !this.statuses.modifiers().isNone();
        this.statuses.spendShot();

        assertThat(stillThere).isTrue();
        assertThat(this.statuses.modifiers().isNone()).isTrue();
    }

    @Test
    void aPrimedShotGrantedAgainWhileItWaitsQueuesOneMoreAndEachShotSpendsOne() {
        TowerStatus primed = TowerStatus.primedShot(TowerTerm.HOLLOW_POINT, TowerModifiers.damage(1f));
        this.statuses.grant(primed, 0, 1f);
        this.statuses.grant(primed, 0, 1f);

        this.statuses.spendShot();
        boolean secondStillQueued = this.statuses.holds(TowerTerm.HOLLOW_POINT);
        this.statuses.spendShot();

        assertThat(secondStillQueued).isTrue();
        assertThat(this.statuses.holds(TowerTerm.HOLLOW_POINT)).isFalse();
    }

    @Test
    void aShotStatusIsLengthenedOnlyWhenItSaysSo() {
        ActiveTowerStatuses lengthened = new ActiveTowerStatuses();
        lengthened.grant(FRENZY.lengthenedByBuffs(), 0, 2f);
        this.statuses.grant(FRENZY, 0, 2f);

        for (int shot = 0; shot < 3; shot++) {
            lengthened.spendShot();
            this.statuses.spendShot();
        }

        assertThat(lengthened.modifiers().isNone()).isFalse();
        assertThat(this.statuses.modifiers().isNone()).isTrue();
    }

    @Test
    void aTimedStatusExpires() {
        this.statuses.grant(HASTE, 0, 2f);

        assertThat(this.statuses.expire(199)).isFalse();
        assertThat(this.statuses.expire(200)).isTrue();
    }

    @Test
    void twoDifferentStatusesStack() {
        this.statuses.grant(HASTE, 0, 1f);
        this.statuses.grant(FRENZY, 0, 1f);

        assertThat(this.statuses.modifiers().flat(TowerStat.ATTACK_SPEED)).isEqualTo(2f);
    }

    @Test
    void aHeldShotStatusShowsTheShotsItHasLeft() {
        this.statuses.grant(FRENZY, 0, 1f);

        assertThat(this.statuses.states(0)).singleElement().satisfies(state -> {
            assertThat(state.term()).isEqualTo(TowerTerm.FRENZY);
            assertThat(state.stacks()).isEqualTo(3);
            assertThat(state.remainingTicks()).isEmpty();
        });
    }

    @Test
    void aTimedStatusShowsItsClock() {
        this.statuses.grant(HASTE, 0, 2f);

        assertThat(this.statuses.states(50)).singleElement().satisfies(state -> {
            assertThat(state.remainingTicks()).hasValue(150);
            assertThat(state.clockTicks()).isEqualTo(200);
        });
    }

    @Test
    void shotsGrantedNeverCutATimedStatusOfTheirTermShortWhileOneTimedReplacesTheShots() {
        TowerStatus timed = TowerStatus.timed(TowerTerm.FRENZY, TowerModifiers.attackSpeed(1f), TIMED_TICKS);
        ActiveTowerStatuses shotsOverTimed = new ActiveTowerStatuses();
        shotsOverTimed.grant(timed, 0, 2f);
        shotsOverTimed.grant(FRENZY, LATER, 1f);
        this.statuses.grant(FRENZY, 0, 1f);
        this.statuses.grant(timed, LATER, 2f);

        for (int shot = 0; shot < 3; shot++) {
            shotsOverTimed.spendShot();
            this.statuses.spendShot();
        }

        assertThat(shotsOverTimed.endsAt(TowerTerm.FRENZY)).hasValue(2 * TIMED_TICKS);
        assertThat(this.statuses.endsAt(TowerTerm.FRENZY)).hasValue(LATER + 2 * TIMED_TICKS);
    }
}
