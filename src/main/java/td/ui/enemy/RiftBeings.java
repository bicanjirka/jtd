package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/**
 * The natives of the rift, in its violets and gold: {@link EnemyLook#MIRAGE}, {@link EnemyLook#MIRROR_IMAGE}, {@link
 * EnemyLook#HERALD}, {@link EnemyLook#ECLIPSE}, {@link EnemyLook#MONOLITH}. Until a look's being is here, it keeps its
 * outline.
 */
final class RiftBeings {

    private RiftBeings() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of();
    }
}
