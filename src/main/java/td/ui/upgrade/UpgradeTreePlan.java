package td.ui.upgrade;

import java.util.List;

/**
 * Where one tower's Upgrades panel puts its nodes, by hand: each tier's rows from the bottom, and in each row every
 * single node or whole cluster by the middle of it, or of the cluster's first member, in the panel's pixels.
 * {@link UpgradeTreeLayout} turns it into places.
 *
 * @param tiers every tier's rows, tier 0 first
 */
record UpgradeTreePlan(List<Tier> tiers) {

    UpgradeTreePlan {
        tiers = List.copyOf(tiers);
    }

    /** One tier's rows, the bottom one first. */
    record Tier(List<Row> rows) {

        Tier {
            rows = List.copyOf(rows);
        }
    }

    record Row(List<Slot> slots) {

        Row {
            slots = List.copyOf(slots);
        }
    }

    /** A node by its id, or a cluster by its name, its middle or its first member's at {@code x}. */
    record Slot(String key, boolean cluster, float x) {
    }

    static UpgradeTreePlan of(Tier... tiers) {
        return new UpgradeTreePlan(List.of(tiers));
    }

    static Tier tier(Row... rows) {
        return new Tier(List.of(rows));
    }

    static Row row(Slot... slots) {
        return new Row(List.of(slots));
    }

    static Slot node(String id, float x) {
        return new Slot(id, false, x);
    }

    static Slot cluster(String name, float x) {
        return new Slot(name, true, x);
    }
}
