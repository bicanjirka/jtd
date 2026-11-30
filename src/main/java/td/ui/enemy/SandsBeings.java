package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/**
 * The natives of the sands, in the sands' palette: {@link EnemyLook#SANDLING}, {@link EnemyLook#TIMEKEEPER}, {@link
 * EnemyLook#GLASS_SENTINEL}, {@link EnemyLook#REAVER}, {@link EnemyLook#KEEPER}. Until a look's being is here, it
 * keeps its outline.
 */
final class SandsBeings {

    private SandsBeings() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of();
    }
}
