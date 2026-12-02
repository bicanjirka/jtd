package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.ui.render.TowerLook;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TowerWorksTest {

    private static final WorkDesign DESIGN = _ -> {
        throw new AssertionError("a design is never built by the table");
    };

    private static Map<TowerLook, WorkDesign> drawing(TowerLook... looks) {
        Map<TowerLook, WorkDesign> family = new EnumMap<>(TowerLook.class);
        for (TowerLook look : looks) {
            family.put(look, DESIGN);
        }
        return family;
    }

    @Test
    void aLookDrawnByNoFamilyOrByTwoFailsAtStartUp() {
        Map<TowerLook, WorkDesign> all = drawing(TowerLook.values());
        Map<TowerLook, WorkDesign> allButMortar = new EnumMap<>(all);
        allButMortar.remove(TowerLook.MORTAR);

        assertThatThrownBy(() -> TowerWorks.table(List.of(allButMortar)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(TowerLook.MORTAR.name());
        assertThatThrownBy(() -> TowerWorks.table(List.of(all, drawing(TowerLook.BEACON))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(TowerLook.BEACON.name());
    }
}
