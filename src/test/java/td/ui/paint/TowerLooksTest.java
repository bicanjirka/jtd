package td.ui.paint;

import org.junit.jupiter.api.Test;
import td.ui.render.TowerLook;

import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TowerLooksTest {

    @Test
    void aTableMissingALookIsRejectedByName() {
        Map<TowerLook, Color> rows = new EnumMap<>(TowerLook.class);
        for (TowerLook look : TowerLook.values()) {
            rows.put(look, TowerLooks.color(look));
        }
        rows.remove(TowerLook.MORTAR);

        assertThatThrownBy(() -> TowerLooks.checkedComplete(rows))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(TowerLook.MORTAR.name());
    }
}
