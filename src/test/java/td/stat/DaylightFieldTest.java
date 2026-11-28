package td.stat;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DaylightFieldTest {

    @Test
    void aPointIsInDaylightOnlyWithinTheRadiusOfACircleWhereverItStands() {
        DaylightField field = new DaylightField();

        field.add(100, 50, 10);

        assertThat(field.covers(106, 50)).isTrue();
        assertThat(field.covers(100, 44)).isTrue();
        assertThat(field.covers(100, 70)).isFalse();
        assertThat(field.covers(80, 50)).isFalse();
    }
}
