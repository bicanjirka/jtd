package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Every look's being: each family's designs, every look in exactly one family, checked when this class loads.
 */
final class EnemyBeings {

    private static final Map<EnemyLook, BeingDesign> DESIGNS = gathered(List.of(
            HostSoldierBeings.designs(),
            HostBeastBeings.designs(),
            HiveBeings.designs(),
            SandsBeings.designs(),
            StormBeings.designs(),
            ForgeBeings.designs(),
            BronzeBeings.designs(),
            TalosBeing.designs(),
            RiftBeings.designs(),
            MonolithBeing.designs(),
            LongWinterBeing.designs(),
            CalderaBeing.designs(),
            CitadelBeing.designs(),
            LandslideBeing.designs(),
            UntouchableBeing.designs(),
            VigilBeing.designs(),
            PilgrimageBeing.designs(),
            GrandmasterBeing.designs(),
            RegrowthBeing.designs(),
            LastLapBeing.designs(),
            HauntingBeing.designs(),
            BlackoutBeing.designs(),
            ImmaculateBeing.designs(),
            MinotaurBeing.designs(),
            WardenBeing.designs()));

    private EnemyBeings() {
    }

    static BeingDesign of(EnemyLook look) {
        return DESIGNS.get(look);
    }

    private static Map<EnemyLook, BeingDesign> gathered(List<Map<EnemyLook, BeingDesign>> families) {
        Map<EnemyLook, BeingDesign> designs = new EnumMap<>(EnemyLook.class);
        for (Map<EnemyLook, BeingDesign> family : families) {
            family.forEach((look, design) -> {
                if (designs.putIfAbsent(look, design) != null) {
                    throw new IllegalStateException("Two families draw the look " + look);
                }
            });
        }
        Set<EnemyLook> missing = EnumSet.allOf(EnemyLook.class);
        missing.removeAll(designs.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Enemy looks without a being: " + missing);
        }
        return designs;
    }
}
