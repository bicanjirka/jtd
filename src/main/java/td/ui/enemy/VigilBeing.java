package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/** The Templar's boss, the Vigil: a Champion Templar, enlarged. */
final class VigilBeing {

    private VigilBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.VIGIL, HostSoldierBeings::templar);
    }
}
