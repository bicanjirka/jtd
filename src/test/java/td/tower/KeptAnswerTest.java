package td.tower;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

class KeptAnswerTest {

    private final List<List<String>> asked = new ArrayList<>();
    private final Function<List<String>, Integer> counting = key -> {
        this.asked.add(key);
        return this.asked.size();
    };

    @Test
    void anAnswerIsKeptWhileAskedForTheSameKey() {
        KeptAnswer<List<String>, Integer> kept = KeptAnswer.byIdentity();
        List<String> key = List.of("a");

        int first = kept.get(key, this.counting);
        int again = kept.get(key, this.counting);

        assertThat(again).isEqualTo(first);
        assertThat(this.asked).hasSize(1);
    }

    @Test
    void anotherKeyIsWorkedOutAgainAndTakesTheKeptPlace() {
        KeptAnswer<List<String>, Integer> kept = KeptAnswer.byEquality();
        kept.get(List.of("a"), this.counting);

        int other = kept.get(List.of("b"), this.counting);
        int back = kept.get(List.of("a"), this.counting);

        assertThat(other).isEqualTo(2);
        assertThat(back).isEqualTo(3);
    }

    @Test
    void anEqualKeyIsAnotherKeyByIdentityAndTheSameByEquality() {
        KeptAnswer<List<String>, Integer> byIdentity = KeptAnswer.byIdentity();
        KeptAnswer<List<String>, Integer> byEquality = KeptAnswer.byEquality();
        byIdentity.get(new ArrayList<>(List.of("a")), this.counting);
        byEquality.get(new ArrayList<>(List.of("a")), this.counting);

        int identical = byIdentity.get(new ArrayList<>(List.of("a")), this.counting);
        int equal = byEquality.get(new ArrayList<>(List.of("a")), this.counting);

        assertThat(identical).isEqualTo(3);
        assertThat(equal).isEqualTo(2);
    }
}
