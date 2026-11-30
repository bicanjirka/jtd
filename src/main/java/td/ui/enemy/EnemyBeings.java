package td.ui.enemy;

import td.ui.render.EnemyLook;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Which looks are painted beings: every family's designs, one look in at most one family, checked when this class
 * loads. A look with no design keeps its outline from {@link EnemyLooks}.
 */
final class EnemyBeings {

    private static final Map<EnemyLook, Optional<BeingDesign>> DESIGNS = gathered(List.of(
            HostSoldierBeings.designs(),
            HostBeastBeings.designs(),
            HiveBeings.designs(),
            SandsBeings.designs(),
            StormBeings.designs(),
            ForgeBeings.designs(),
            BronzeBeings.designs(),
            RiftBeings.designs()));

    private EnemyBeings() {
    }

    /** The design of {@code look}'s being; empty while it keeps its outline. */
    static Optional<BeingDesign> of(EnemyLook look) {
        return DESIGNS.get(look);
    }

    private static Map<EnemyLook, Optional<BeingDesign>> gathered(List<Map<EnemyLook, BeingDesign>> families) {
        Map<EnemyLook, Optional<BeingDesign>> designs = new EnumMap<>(EnemyLook.class);
        for (EnemyLook look : EnemyLook.values()) {
            designs.put(look, Optional.empty());
        }
        for (Map<EnemyLook, BeingDesign> family : families) {
            family.forEach((look, design) -> {
                if (designs.get(look).isPresent()) {
                    throw new IllegalStateException("Two families draw the look " + look);
                }
                designs.put(look, Optional.of(design));
            });
        }
        return designs;
    }
}
