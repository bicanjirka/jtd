package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/** The Runner's boss, the Last Lap. */
final class LastLapBeing {

    private LastLapBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.LAST_LAP, HostSoldierBeings::runner);
    }
}
