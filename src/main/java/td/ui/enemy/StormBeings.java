package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/**
 * The natives of the storm, in the storm's palette: {@link EnemyLook#RAINCLOUD}, {@link EnemyLook#RAINDROP}, {@link
 * EnemyLook#GALE}, {@link EnemyLook#THUNDER}, {@link EnemyLook#LIGHTNING}. Until a look's being is here, it keeps its
 * outline.
 */
final class StormBeings {

    private StormBeings() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of();
    }
}
