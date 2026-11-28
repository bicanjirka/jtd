package td.tower;

import td.stat.StatBreakdown;
import td.stat.StatPart;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * What a kind of tower brings to its sheet beyond what every tower's shows, one answer per section of it. Every kind
 * gives each answer, its "none" included.
 */
public interface TowerSheetContent {

    /**
     * The rows of how it attacks at {@code stats}, between its range and its other stats, as {@code rows} builds them
     * from {@code parts}; none for a tower that never attacks.
     */
    List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts);

    /** The stats whose rows belong on the sheet of what it fires, not on its own; none when every row may show. */
    Set<TowerStat> unlistedRows();

    /** What its sheet says of it besides its rows. */
    SheetHeading heading();

    /** What it applies on its own, before any upgrade. */
    List<AppliedEffect> baseApplies();

    /** What its own fight holds now, a stat read as its row would read now through {@code live}. Game loop only. */
    FightReadout readout(Function<TowerStat, StatBreakdown> live);
}
