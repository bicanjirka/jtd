package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/** The Mender's boss, the Immaculate. */
final class ImmaculateBeing {

    private ImmaculateBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.IMMACULATE, HostSoldierBeings::mender);
    }
}
