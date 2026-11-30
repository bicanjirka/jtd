package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/**
 * The natives of the labyrinth, cast in bronze: {@link EnemyLook#BRONZE_BULL}, {@link EnemyLook#TALOS}, {@link
 * EnemyLook#MINOTAUR}. Until a look's being is here, it keeps its outline.
 */
final class BronzeBeings {

    private BronzeBeings() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of();
    }
}
