package td.economy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class EconomyLedgerTest {

    private final EconomyLedger ledger = new EconomyLedger();

    @Test
    void stateReportsCreditsScoreAndLivesFromOneSnapshot() {
        EconomyLedger ledger = new EconomyLedger();
        ledger.startEconomy(120, 4);

        ledger.apply(EconomyDelta.kill(7));

        EconomyState state = ledger.state();
        assertThat(state.credits()).isEqualTo(ledger.getCredits());
        assertThat(state.score()).isEqualTo(ledger.getScore());
        assertThat(state.lives()).isEqualTo(ledger.getLives());
    }

    @Test
    void doPayChargesCreditsWhenAffordable() {
        this.ledger.startEconomy(100, 5);

        boolean paid = this.ledger.doPay(40);

        assertThat(paid).isTrue();
        assertThat(this.ledger.getCredits()).isEqualTo(60);
    }

    @Test
    void doPaySucceedsWhenAmountExactlyMatchesAvailableCredits() {
        this.ledger.startEconomy(40, 5);

        assertThat(this.ledger.doPay(40)).isTrue();
        assertThat(this.ledger.getCredits()).isZero();
    }

    @Test
    void doPayFailsAndLeavesCreditsUnchangedWhenTooExpensive() {
        this.ledger.startEconomy(10, 5);

        boolean paid = this.ledger.doPay(40);

        assertThat(paid).isFalse();
        assertThat(this.ledger.getCredits()).isEqualTo(10);
    }

    @Test
    void aRefusedPaymentTellsTheListenersOnceAndChangesNothing() {
        List<String> heard = new ArrayList<>();
        this.ledger.addEconomyListener(new EconomyListener() {
            @Override
            public void economyChanged(EconomyState state) {
                heard.add("changed");
            }

            @Override
            public void paymentRefused() {
                heard.add("refused");
            }
        });
        int before = this.ledger.getCredits();

        this.ledger.doPay(before + 1);

        assertThat(heard).containsExactly("refused");
        assertThat(this.ledger.getCredits()).isEqualTo(before);
    }

    @Test
    void duringFreeBuildAPaymentBeyondTheCreditsGoesThroughUnchargedAndNotifiesLikeAnyPurchase() {
        List<String> heard = new ArrayList<>();
        this.ledger.startEconomy(10, 5);
        this.ledger.setFreeBuild(true);
        this.ledger.addEconomyListener(new EconomyListener() {
            @Override
            public void economyChanged(EconomyState state) {
                heard.add("changed");
            }

            @Override
            public void paymentRefused() {
                heard.add("refused");
            }
        });

        boolean payable = this.ledger.canPay(40);
        boolean paid = this.ledger.doPay(40);

        assertThat(payable).isTrue();
        assertThat(paid).isTrue();
        assertThat(this.ledger.getCredits()).isEqualTo(10);
        assertThat(heard).containsExactly("changed");
    }

    @Test
    void aPriceIsShortOfWhatTheCreditsLackAndOfNothingWhenCoveredOrDuringFreeBuild() {
        this.ledger.startEconomy(10, 5);

        int lacking = this.ledger.shortOf(40);
        int covered = this.ledger.shortOf(10);
        this.ledger.setFreeBuild(true);

        assertThat(lacking).isEqualTo(30);
        assertThat(covered).isZero();
        assertThat(this.ledger.shortOf(40)).isZero();
    }

    @Test
    void refundsAreOwedInFullExceptDuringFreeBuild() {
        Refund owed = new Refund(40, 30);
        Refund normally = this.ledger.refundOf(owed);

        this.ledger.setFreeBuild(true);

        assertThat(normally).isEqualTo(owed);
        assertThat(this.ledger.refundOf(owed)).isEqualTo(Refund.none());
    }

    @Test
    void turningFreeBuildOffChargesAgainAndTheCreditsAreAsTheyWere() {
        this.ledger.startEconomy(100, 5);
        this.ledger.setFreeBuild(true);
        this.ledger.doPay(40);
        this.ledger.apply(EconomyDelta.kill(7));

        this.ledger.setFreeBuild(false);
        boolean paid = this.ledger.doPay(40);

        assertThat(paid).isTrue();
        assertThat(this.ledger.getCredits()).isEqualTo(67);
    }

    @Test
    void aLevelStartingLeavesFreeBuildOn() {
        this.ledger.setFreeBuild(true);

        this.ledger.startEconomy(0, 5);

        assertThat(this.ledger.freeBuild()).isTrue();
    }

    @Test
    void switchingFreeBuildTellsTheListenersSoPricesShowAgain() {
        List<EconomyState> heard = new ArrayList<>();
        this.ledger.addEconomyListener(heard::add);

        this.ledger.setFreeBuild(true);

        assertThat(heard).containsExactly(this.ledger.state());
    }

    @Test
    void startingALevelTellsTheListenersItsCreditsAndLives() {
        List<EconomyState> heard = new ArrayList<>();
        this.ledger.addEconomyListener(heard::add);

        this.ledger.startEconomy(120, 4);

        assertThat(heard).containsExactly(EconomyState.startingWith(120, 4));
    }

    @Test
    void aChargedPaymentTellsTheListenersTheCreditsLeft() {
        List<EconomyState> heard = new ArrayList<>();
        this.ledger.startEconomy(100, 5);
        this.ledger.addEconomyListener(heard::add);

        this.ledger.doPay(40);

        assertThat(heard).containsExactly(EconomyState.startingWith(60, 5));
    }

    @Test
    void applyingALeakNotifiesEconomyListenersExactlyOnce() {
        AtomicInteger economyChangedCalls = new AtomicInteger();
        this.ledger.addEconomyListener(_ -> economyChangedCalls.incrementAndGet());
        int livesBefore = this.ledger.getLives();

        this.ledger.apply(EconomyDelta.leak(10));

        assertThat(this.ledger.getLives()).isEqualTo(livesBefore - 1);
        assertThat(economyChangedCalls).hasValue(1);
    }

    @Test
    void aKillAppliesCreditsAndScoreInASingleNotification() {
        List<EconomyState> notifications = new ArrayList<>();
        this.ledger.addEconomyListener(notifications::add);

        this.ledger.apply(EconomyDelta.kill(7));

        assertThat(notifications).hasSize(1);
        assertThat(notifications.getFirst().credits()).isEqualTo(7);
        assertThat(notifications.getFirst().score()).isEqualTo(7);
    }

    @Test
    void scoreChangeNotifiesListeners() {
        AtomicInteger economyChangedCalls = new AtomicInteger();
        this.ledger.addEconomyListener(_ -> economyChangedCalls.incrementAndGet());

        this.ledger.apply(EconomyDelta.score(5));

        assertThat(this.ledger.getScore()).isEqualTo(5);
        assertThat(economyChangedCalls).hasValue(1);
    }

    @ParameterizedTest(name = "free build: {0}")
    @ValueSource(booleans = {false, true})
    void aClosedLedgerTakesNoEventAndNoPayment(boolean freeBuild) {
        this.ledger.startEconomy(100, 5);
        this.ledger.setFreeBuild(freeBuild);

        this.ledger.close();
        this.ledger.apply(EconomyDelta.kill(7));
        this.ledger.apply(EconomyDelta.leak(10));
        boolean paid = this.ledger.doPay(40);

        assertThat(paid).isFalse();
        assertThat(this.ledger.state()).isEqualTo(EconomyState.startingWith(100, 5));
    }

    @Test
    void startingALevelReopensAClosedLedger() {
        this.ledger.close();

        this.ledger.startEconomy(100, 5);
        this.ledger.apply(EconomyDelta.credits(7));
        boolean paid = this.ledger.doPay(40);

        assertThat(paid).isTrue();
        assertThat(this.ledger.getCredits()).isEqualTo(100 + 7 - 40);
    }

    @Test
    void concurrentEconomyEventsDoNotLoseUpdates() throws InterruptedException {
        int threads = 4;
        int eventsPerThread = 2000;
        CountDownLatch go = new CountDownLatch(1);
        List<Thread> workers = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            Thread worker = new Thread(() -> {
                try {
                    go.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                for (int e = 0; e < eventsPerThread; e++) {
                    this.ledger.apply(EconomyDelta.credits(1));
                }
            });
            workers.add(worker);
            worker.start();
        }

        go.countDown();
        for (Thread worker : workers) {
            worker.join(10_000);
        }

        assertThat(this.ledger.getCredits()).isEqualTo(threads * eventsPerThread);
    }
}
