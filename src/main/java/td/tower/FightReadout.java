package td.tower;

import java.util.List;

/**
 * What a tower's own fight holds now, as its sheet shows it: the buffs and debuffs of its rhythms and mechanics, how
 * far its own counting nodes are toward their next go, and the counts it holds in places. A tower's whole readout holds
 * every buff and debuff it carries and every counting node it owns the same way. It holds the lists it is handed, which
 * no one changes after.
 */
public record FightReadout(List<TowerBuffState> conditions, List<NodeProgress> progress, List<HeldCount> counts) {

    private static final FightReadout NONE = new FightReadout(List.of(), List.of(), List.of());

    /** A fight that holds nothing the sheet shows. */
    public static FightReadout none() {
        return NONE;
    }

    /** A fight whose own state shows as {@code conditions} and that counts toward no node. */
    public static FightReadout of(List<TowerBuffState> conditions) {
        return new FightReadout(conditions, List.of(), List.of());
    }

    public FightReadout withProgress(List<NodeProgress> progress) {
        return new FightReadout(this.conditions, progress, this.counts);
    }

    public FightReadout withCounts(List<HeldCount> counts) {
        return new FightReadout(this.conditions, this.progress, counts);
    }
}
