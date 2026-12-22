package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Every look's being: each family's designs, every look in exactly one family and with a gait, checked when this class
 * loads.
 */
final class EnemyBeings {

    private static final Map<EnemyLook, WalkingDesign> DESIGNS = gathered(List.of(
            HostSoldierBeings.designs(),
            HostBeastBeings.designs(),
            HiveBeings.designs(),
            SandsBeings.designs(),
            StormBeings.designs(),
            ForgeBeings.designs(),
            BronzeBeings.designs(),
            walking(TalosBeing.designs(), Map.of(EnemyLook.TALOS, Gait.of(2.4, 0).fine())),
            RiftBeings.designs(),
            walking(MonolithBeing.designs(), Map.of(EnemyLook.MONOLITH, Gait.of(2.4, 0).fine())),
            walking(LongWinterBeing.designs(), Map.of(EnemyLook.LONG_WINTER, Gait.of(2.4, 0).fine())),
            walking(CalderaBeing.designs(), Map.of(EnemyLook.CALDERA, Gait.of(2.4, 0))),
            walking(CitadelBeing.designs(), Map.of(EnemyLook.CITADEL, Gait.of(2.4, 0).fine())),
            walking(LandslideBeing.designs(), Map.of(EnemyLook.LANDSLIDE, Gait.of(2.4, 0).fine())),
            walking(UntouchableBeing.designs(), Map.of(EnemyLook.UNTOUCHABLE, Gait.of(2.4, 0).fine())),
            walking(VigilBeing.designs(), Map.of(EnemyLook.VIGIL, Gait.of(2.4, 0).fine())),
            walking(PilgrimageBeing.designs(), Map.of(EnemyLook.PILGRIMAGE, Gait.of(2.4, 0).fine())),
            walking(GrandmasterBeing.designs(), Map.of(EnemyLook.GRANDMASTER, Gait.of(2.4, 0).fine())),
            walking(RegrowthBeing.designs(), Map.of(
                    EnemyLook.REGROWTH, Gait.of(2.4, 0).fine(),
                    EnemyLook.REGROWTH_TAIL, Gait.of(2.4, 0).fine())),
            walking(LastLapBeing.designs(), Map.of(EnemyLook.LAST_LAP, Gait.of(2.4, 0).fine())),
            walking(HauntingBeing.designs(), Map.of(
                    EnemyLook.HAUNTING, Gait.of(2.4, 0).fine(),
                    EnemyLook.SHADE, Gait.of(2.4, 0).fine())),
            walking(BlackoutBeing.designs(), Map.of(EnemyLook.BLACKOUT, Gait.of(2.4, 0).fine())),
            walking(ImmaculateBeing.designs(), Map.of(EnemyLook.IMMACULATE, Gait.of(2.4, 0))),
            walking(MinotaurBeing.designs(), Map.of(EnemyLook.MINOTAUR, Gait.of(2.3, 0.22).fine())),
            walking(WardenBeing.designs(), Map.of(EnemyLook.WARDEN, Gait.of(2.4, 0).fine()))));

    private EnemyBeings() {
    }

    static WalkingDesign of(EnemyLook look) {
        return DESIGNS.get(look);
    }

    /** {@code designs}, each walking by its look's row of {@code gaits}. */
    static Map<EnemyLook, WalkingDesign> walking(Map<EnemyLook, BeingDesign> designs, Map<EnemyLook, Gait> gaits) {
        Map<EnemyLook, WalkingDesign> walking = new EnumMap<>(EnemyLook.class);
        designs.forEach((look, design) -> {
            Gait gait = gaits.get(look);
            if (gait == null) {
                throw new IllegalStateException("No gait for the look " + look);
            }
            walking.put(look, new WalkingDesign(design, gait));
        });
        return walking;
    }

    private static Map<EnemyLook, WalkingDesign> gathered(List<Map<EnemyLook, WalkingDesign>> families) {
        Map<EnemyLook, WalkingDesign> designs = new EnumMap<>(EnemyLook.class);
        for (Map<EnemyLook, WalkingDesign> family : families) {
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
