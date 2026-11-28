package td.tower;

import td.stat.StatModifiers;

import java.util.List;
import java.util.Set;

/** What the statuses a tower holds now add to its own layer, and which they are, as one published value. */
record StatusLayer(StatModifiers<TowerStat> modifiers, Set<TowerCapability> capabilities, List<TowerStatus> held) {

    static final StatusLayer NONE = new StatusLayer(StatModifiers.none(), Set.of(), List.of());
}
