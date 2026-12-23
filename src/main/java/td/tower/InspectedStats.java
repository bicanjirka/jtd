package td.tower;

import td.stat.StatModifiers;
import td.stat.StatPart;

import java.util.List;
import java.util.Optional;

/** What a tower publishes of its stats and of the layers they are made of, as its sheet reads them from any thread. */
interface InspectedStats {

    /** Its stats now. */
    TowerStats stats();

    /** The stats its base and its upgrades make alone, whatever else reaches it. */
    TowerStats built();

    /** The statuses it holds, in the order granted, as last published with its stats. */
    List<TowerStatus> heldStatuses();

    /** What its focus adds to {@code stat} now, under the name of what it counts. */
    Optional<StatPart> focusPart(TowerStat stat);

    /** What {@code other} gives it now. */
    StatModifiers<TowerStat> givenBy(BuffEmitter other);
}
