package td.ui.enemy;

import td.ui.being.BodyExtent;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.util.EnumMap;
import java.util.Map;

/**
 * How far each enemy look's being reaches round its point at each rank, measured once from its standing pose: what a
 * frame builder places an enemy's marks, rings and hits by, and its painter sizes its pictures by.
 */
public final class EnemyExtents {

    private static final Map<EnemyLook, BodyExtent[]> EXTENTS = measured();

    private EnemyExtents() {
    }

    /** How far {@code look}'s art reaches round its point at {@code rank}, whichever way it faces. */
    public static BodyExtent of(EnemyLook look, RankLook rank) {
        return EXTENTS.get(look)[rank.ordinal()];
    }

    private static Map<EnemyLook, BodyExtent[]> measured() {
        Map<EnemyLook, BodyExtent[]> extents = new EnumMap<>(EnemyLook.class);
        for (EnemyLook look : EnemyLook.values()) {
            BodyExtent[] byRank = new BodyExtent[RankLook.values().length];
            for (RankLook rank : RankLook.values()) {
                byRank[rank.ordinal()] = EnemyBeings.of(look).drawn(BeingPose.standing(rank)).extent();
            }
            extents.put(look, byRank);
        }
        return extents;
    }
}
