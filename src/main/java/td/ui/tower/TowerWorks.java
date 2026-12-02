package td.ui.tower;

import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The table of tower works: which family draws each look, one line per family, and every work built, kept per pose.
 * Every look is drawn by exactly one family, checked when this class loads.
 */
final class TowerWorks {

    /** Past this many kept works every one is dropped and built again as it is needed. */
    private static final int KEPT_WORKS = 2048;

    private static final Map<TowerLook, WorkDesign> DESIGNS = table(List.of(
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

    /** The design that draws {@code look}. */
    static WorkDesign designOf(TowerLook look) {
        return DESIGNS.get(look);
    }

    /** The work in {@code pose}, built once. Any thread. */
    static Work of(WorkPose pose) {
        Work kept = KEPT.get(pose);
        if (kept != null) {
            return kept;
        }
        if (KEPT.size() > KEPT_WORKS) {
            KEPT.clear();
        }
        Work design = DESIGNS.get(pose.look()).built(pose);
        Work built = pose.stance() == WorkPose.Stance.ASLEEP ? WorkLifeArt.glowingAsleep(design, pose.tier()) : design;
        Work raced = KEPT.putIfAbsent(pose, built);
        return raced != null ? raced : built;
    }

    /** {@code look} at {@code tier} awake in {@code pose}: where its transients start. */
    static WorkAnchors anchorsOf(WorkDesign design, TowerLook look, int tier, TowerPose pose) {
        return of(WorkPose.of(look, tier, pose, WorkPose.Stance.AWAKE, design)).anchors();
    }

    /** One line per family; a look no family draws, or two do, fails when this class loads. */
    static Map<TowerLook, WorkDesign> table(List<Map<TowerLook, WorkDesign>> families) {
        Map<TowerLook, WorkDesign> designs = new EnumMap<>(TowerLook.class);
        for (Map<TowerLook, WorkDesign> family : families) {
            family.forEach((look, design) -> {
                if (designs.put(look, design) != null) {
                    throw new IllegalStateException("Tower look drawn by two families: " + look);
                }
            });
        }
        Set<TowerLook> missing = EnumSet.allOf(TowerLook.class);
        missing.removeAll(designs.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Tower looks no family draws: " + missing);
        }
        return designs;
    }
}
