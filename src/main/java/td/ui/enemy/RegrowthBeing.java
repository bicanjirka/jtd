package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/** The Salamander's boss, the Regrowth: a Champion Salamander, enlarged. */
final class RegrowthBeing {

    private RegrowthBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.REGROWTH, HostBeastBeings::salamander);
    }
}
