package td.tower.obelisk;

import org.junit.jupiter.api.Test;
import td.tower.targeting.Viewpoint;

import static org.assertj.core.api.Assertions.assertThat;

class DeepTollMechanicTest {

    @Test
    void itRaisesTheFieldsTollCapToTheDeepestTollGoes() {
        ObeliskSpec plain = ObeliskSpec.from(new Viewpoint(0, 0, 50f, 32));

        ObeliskSpec deep = new DeepTollMechanic().refineSpec(plain);

        assertThat(deep.tollCap()).isEqualTo(ObeliskSpec.deepestToll()).isGreaterThan(plain.tollCap());
    }
}
