package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.Map;

/** The Ghost's boss, the Haunting. */
final class HauntingBeing {

    private HauntingBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.HAUNTING, HostBeastBeings::ghost);
    }
}
