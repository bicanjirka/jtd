package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/** The Knight's boss, the Grandmaster: a Champion Knight, enlarged. */
final class GrandmasterBeing {

    private GrandmasterBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.GRANDMASTER, HostSoldierBeings::knight);
    }
}
