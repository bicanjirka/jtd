package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.ui.being.BeingSketch;
import td.ui.render.EnemyLook;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnemyBeingsTest {

    @Test
    void aLookWithoutAGaitIsRefused() {
        EnemyLook look = EnemyLook.values()[0];
        Map<EnemyLook, BeingDesign> designs = Map.of(look, _ -> new BeingSketch().done());

        assertThatThrownBy(() -> EnemyBeings.walking(designs, Map.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(look.name());
    }
}
