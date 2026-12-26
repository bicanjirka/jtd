package td.save;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import td.save.RoundLog.Played;
import td.save.RoundLog.Sent;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RoundLogTextTest {

    @Test
    void aWrittenLogIsReadBackWhole() {
        RoundLog log = RoundLog.none()
                .withSent(1, new Sent("0a1b2c3d", 0))
                .withPlayed(1, new Played("77aa01b3", "3c10fe52", List.of(812, 0, 1000), 2, 108))
                .withSent(12, new Sent("ffffffff", 31));

        RoundLogText.Read read = RoundLogText.read(RoundLogText.write(log));

        assertThat(read.problem()).isEmpty();
        assertThat(read.log()).contains(log);
    }

    @Test
    void aLogOfAnOlderGameIsReadThoughItsPlaysNameTheBonusTheyPaid() {
        RoundLogText.Read read = RoundLogText.read("format 1\nsent 3 basis aa unspent 9\nplayed 3 basis bb round cc closest 500 leaks 0 kills 12 bonus 90\n");

        assertThat(read.log()).contains(RoundLog.none().withSent(3, new Sent("aa", 9))
                .withPlayed(3, new Played("bb", "cc", List.of(500), 0, 12)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", "sent 1 basis aa unspent 3", "format 2\nsent 1 basis aa unspent 3", "format 1\nsent 1 basis aa", "format 1\nsent 1 basis aa unspent 99999999999",
        "format 1\nsent 1 basis aa unspent 3\nsent 1 basis aa unspent 4", "format 1\nplayed 1 basis aa round bb closest leaks 0 kills 1",
        "format 1\nsent 1 basis aa unspent 3 more"})
    void aLogThatSaysAnythingElseIsRefusedWhole(String text) {
        RoundLogText.Read read = RoundLogText.read(text);

        assertThat(read.log()).isEmpty();
        assertThat(read.problem()).isNotEmpty();
    }
}
