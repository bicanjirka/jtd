package td.balance;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A run measures what its command line asked for, or nothing. */
class ToolArgumentsTest {

    @Test
    void eachValueAndFlagIsReadWhateverTheirOrder() {
        ToolArguments given = read("--deep --purse 800");

        assertThat(given.value("--purse")).hasValue("800");
        assertThat(given.has("--deep")).isTrue();
        assertThat(given.value("--of")).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"--purses 800", "800", "--purse", "--purse --deep", "--deep 800"})
    void aCommandLineTheToolCannotReadWholeIsRefused(String line) {
        assertThatThrownBy(() -> read(line)).isInstanceOf(IllegalArgumentException.class);
    }

    private static ToolArguments read(String line) {
        return ToolArguments.of(line.split(" "), Set.of("--purse", "--of"), Set.of("--deep"));
    }
}
