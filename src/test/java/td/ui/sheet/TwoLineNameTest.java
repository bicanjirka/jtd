package td.ui.sheet;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TwoLineNameTest {

    @Test
    void aNameBreaksOnlyWhenItMustAndWhereItsLongerLineIsShortest() {
        assertThat(TwoLineName.of("ab cd", 5, String::length)).containsExactly("ab cd");
        assertThat(TwoLineName.of("ab cdef ghi", 7, String::length)).containsExactly("ab cdef", "ghi");
        assertThat(TwoLineName.of("abcdefgh", 5, String::length)).containsExactly("abcdefgh");
    }
}
