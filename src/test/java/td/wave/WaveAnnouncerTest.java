package td.wave;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class WaveAnnouncerTest {

    private final WaveAnnouncer announcer = new WaveAnnouncer();

    @Test
    void announceNotifiesEveryRegisteredListener() {
        AtomicInteger firstCalls = new AtomicInteger();
        AtomicInteger secondCalls = new AtomicInteger();
        this.announcer.addListener(firstCalls::incrementAndGet);
        this.announcer.addListener(secondCalls::incrementAndGet);

        this.announcer.announce(0);

        assertThat(firstCalls).hasValue(1);
        assertThat(secondCalls).hasValue(1);
    }

    @Test
    void removedListenerStopsReceivingAnnouncements() {
        AtomicInteger calls = new AtomicInteger();
        WaveStartListener listener = calls::incrementAndGet;
        this.announcer.addListener(listener);
        this.announcer.removeListener(listener);

        this.announcer.announce(0);

        assertThat(calls).hasValue(0);
    }
}
