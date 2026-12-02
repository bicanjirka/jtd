package td.ui.tower;

import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The table of tower works: which family draws each look, one line per family, and every work built, kept per pose. A
 * look no family draws yet is painted by its foundation ({@link TowerFoundations}) until its family is ported.
 *
 * <p>A family ports its looks by filling its {@code *Works.designs()}; nothing else here changes.
 */
final class TowerWorks {

    /** Past this many kept works every one is dropped and built again as it is needed. */
    private static final int KEPT_WORKS = 2048;

    private static final Map<TowerLook, Optional<WorkDesign>> DESIGNS = table(List.of(
            SniperWorks.designs(),
            BurstWorks.designs(),
            MortarWorks.designs(),
            ScorcherWorks.designs(),
            AerieWorks.designs(),
            ObeliskWorks.designs(),
            BeaconWorks.designs()));
    private static final Map<WorkPose, Work> KEPT = new ConcurrentHashMap<>();

    private TowerWorks() {
    }

    /** The design that draws {@code look}; empty while no family draws it. */
    static Optional<WorkDesign> designOf(TowerLook look) {
        return DESIGNS.get(look);
    }

    /** The work in {@code pose}, built once. {@code pose}'s look must have a design. Any thread. */
    static Work of(WorkPose pose) {
        Work kept = KEPT.get(pose);
        if (kept != null) {
            return kept;
        }
        if (KEPT.size() > KEPT_WORKS) {
            KEPT.clear();
        }
        Work design = DESIGNS.get(pose.look()).orElseThrow().built(pose);
        Work built = pose.stance() == WorkPose.Stance.ASLEEP ? WorkLifeArt.glowingAsleep(design, pose.tier()) : design;
        Work raced = KEPT.putIfAbsent(pose, built);
        return raced != null ? raced : built;
    }

    /** {@code look} at {@code tier} awake in {@code pose}, for a look with a design: where its transients start. */
    static WorkAnchors anchorsOf(WorkDesign design, TowerLook look, int tier, TowerPose pose) {
        return of(WorkPose.of(look, tier, pose, WorkPose.Stance.AWAKE, design)).anchors();
    }

    /** One line per family; a look two families claim fails when this class loads. */
    static Map<TowerLook, Optional<WorkDesign>> table(List<Map<TowerLook, WorkDesign>> families) {
        Map<TowerLook, Optional<WorkDesign>> designs = new EnumMap<>(TowerLook.class);
        for (TowerLook look : TowerLook.values()) {
            designs.put(look, Optional.empty());
        }
        for (Map<TowerLook, WorkDesign> family : families) {
            family.forEach((look, design) -> {
                if (designs.put(look, Optional.of(design)).isPresent()) {
                    throw new IllegalStateException("Tower look drawn by two families: " + look);
                }
            });
        }
        return designs;
    }
}
