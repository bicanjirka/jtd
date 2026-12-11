package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/** The Relay's boss, the Blackout. */
final class BlackoutBeing {

    private BlackoutBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.BLACKOUT, HostSoldierBeings::relay);
    }
}
