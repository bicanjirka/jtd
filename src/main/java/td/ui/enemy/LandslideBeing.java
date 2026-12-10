package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/** The Golem's boss, the Landslide: a Champion Golem, enlarged. */
final class LandslideBeing {

    private LandslideBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.LANDSLIDE, HostBeastBeings::golem);
    }
}
