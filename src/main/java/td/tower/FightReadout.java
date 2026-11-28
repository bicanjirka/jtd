package td.tower;

import java.util.List;

/**
 * What a tower's own fight holds now, as its sheet shows it: the buffs and debuffs of its rhythms and mechanics, and
 * how far its own counting nodes are toward their next go.
 */
public record FightReadout(List<TowerBuffState> conditions, List<NodeProgress> progress) {

    private static final FightReadout NONE = new FightReadout(List.of(), List.of());

    public FightReadout {
        conditions = List.copyOf(conditions);
        progress = List.copyOf(progress);
    }

    /** A fight that holds nothing the sheet shows. */
    public static FightReadout none() {
        return NONE;
    }

    /** A fight whose own state shows as {@code conditions} and that counts toward no node. */
    public static FightReadout of(List<TowerBuffState> conditions) {
        return new FightReadout(conditions, List.of());
    }

    public FightReadout withProgress(List<NodeProgress> progress) {
        return new FightReadout(this.conditions, progress);
    }
}
