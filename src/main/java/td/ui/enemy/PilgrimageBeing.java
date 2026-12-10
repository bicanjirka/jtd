package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/** The Walker's boss, the Pilgrimage: a Champion Walker, enlarged. */
final class PilgrimageBeing {

    private PilgrimageBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.PILGRIMAGE, HostSoldierBeings::walker);
    }
}
