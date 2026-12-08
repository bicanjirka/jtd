package td.ui.render;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class BoardReadoutsTest {

    @Test
    void everyModeIsNamedAgainByTheWordItIsKeptAs() {
        for (BoardReadouts mode : BoardReadouts.values()) {
            assertThat(BoardReadouts.named(" " + mode.word().toUpperCase(Locale.ROOT) + " ")).contains(mode);
        }
    }
}
