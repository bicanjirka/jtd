package td.tower.beacon;

import td.stat.StatBreakdown;
import td.stat.StatPart;
import td.term.TermText;
import td.tower.AttackRows;
import td.tower.FightReadout;
import td.tower.SheetHeading;
import td.tower.TowerSheetContent;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStats;
import td.tower.TowerTerm;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** What a Beacon's sheet says of it: what it is for, and what its light gives the towers in it. */
final class BeaconSheet implements TowerSheetContent {

    /** What a Beacon is for; it aims at no one, and what it gives follows its light. */
    private static final SheetHeading HEADING = SheetHeading.of("Never attacks; its light shows hidden enemies and "
            + "shields towers from jams. Build it among your towers when enemies hide.", "")
            .withToBuy(TermText.of("Afterglow"), TermText.of(TowerTerm.SPOTLIGHT), TermText.of(TowerTerm.DAYLIGHT),
                    TermText.of("Sanctuary"), TermText.of(TowerTerm.PRISM), TermText.of(TowerTerm.WATCHMAN));

    private final BeaconLight light;

    /** The sheet of the Beacon whose light is {@code light}. */
    BeaconSheet(BeaconLight light) {
        this.light = light;
    }

    @Override
    public SheetHeading heading() {
        return HEADING.withGives(this.light.given());
    }

    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        return List.of();
    }

    @Override
    public Set<TowerStat> unlistedRows() {
        return Set.of();
    }

    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        return FightReadout.none();
    }
}
