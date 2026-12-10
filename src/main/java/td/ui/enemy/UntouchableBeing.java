package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/** The Skirmisher's boss, the Untouchable: a Champion Skirmisher, enlarged. */
final class UntouchableBeing {

    private UntouchableBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.UNTOUCHABLE, HostSoldierBeings::skirmisher);
    }
}
