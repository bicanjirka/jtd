package td.ui.control;

import org.junit.jupiter.api.Test;
import td.key.Key;

import java.awt.event.KeyEvent;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class GameKeyTest {

    @Test
    void pAndSpaceBothPause() {
        assertThat(GameKey.of(KeyEvent.VK_P)).contains(GameKey.PAUSE);
        assertThat(GameKey.of(KeyEvent.VK_SPACE)).contains(GameKey.PAUSE);
    }

    @Test
    void noGameKeyAnswersToALetterThatBuysATier() {
        // A letter's key code is its capital; a key that answered to one would also run its own command on every buy.
        assertThat(IntStream.rangeClosed(0, 4).map(tier -> Character.toUpperCase(Key.singlesKey(tier))))
                .allSatisfy(code -> assertThat(GameKey.of(code)).isEmpty());
    }
}
