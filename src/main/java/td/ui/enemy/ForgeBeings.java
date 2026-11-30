package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/**
 * The natives of the forge, in iron and fire: {@link EnemyLook#COLOSSUS}, {@link EnemyLook#MOLTEN_CORE}, {@link
 * EnemyLook#EMBER}. Until a look's being is here, it keeps its outline.
 */
final class ForgeBeings {

    private ForgeBeings() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of();
    }
}
