package td.ui.upgrade;

import td.tower.TowerFactory;

import static td.ui.upgrade.UpgradeTreePlan.cluster;
import static td.ui.upgrade.UpgradeTreePlan.node;
import static td.ui.upgrade.UpgradeTreePlan.row;
import static td.ui.upgrade.UpgradeTreePlan.tier;

/**
 * Every tower's hand-placed Upgrades panel. Where a tree holds two builds, one build's nodes lean left, the other's
 * right, and what serves both sits between; the lean wins over a straight link. Where the builds are the two members
 * of a cluster, their nodes may share slots instead, so each tier keeps to one row; so may the members of a cluster
 * that follows one, each placed on its own. A tier's own node comes first in its tier's bottom row, Tier 0's too, and
 * stays empty where the tree gives none. A slot runs from 0 to a little over 6. A tier with no node yet has an empty
 * row.
 */
final class UpgradeTreePlans {

    private static final UpgradeTreePlan SNIPER = UpgradeTreePlan.of(
            tier(row(node("tier.0", 0f), cluster("Ricochet", 1.3f), node("sniper.rifling", 3.4f))),
            tier(row(node("tier.1", 0f), node("sniper.fourth_shot", 1.8f), node("sniper.deadeye", 2.9f),
                    cluster("Aim", 3.9f))),
            tier(row(node("tier.2", 0f), cluster("Ammo", 1.3f), node("sniper.exposing_crits", 4f),
                    node("sniper.hard_rounds", 5.2f))),
            tier(row(node("tier.3", 0f), cluster("Rounds", 1.3f), node("sniper.snap_shot", 3.4f))),
            tier(row(node("tier.4", 0f), cluster("Finisher", 1.3f), node("sniper.long_shot", 3.4f))));

    private static final UpgradeTreePlan BURST = UpgradeTreePlan.of(
            tier(row(node("tier.0", 0f), node("base.range", 1.3f), node("burst.flint_stones", 2.7f))),
            tier(row(node("tier.1", 0f), node("burst.arc", 1.3f), cluster("Stormcaller or Hexer", 2.7f),
                    cluster("Hex", 4.9f))),
            tier(row(node("tier.2", 0f), node("base.range.2", 1.3f), node("burst.conductor", 3.7f),
                    node("burst.contagion", 3.7f), cluster("Arc's path", 4.9f), node("burst.reckoning", 4.9f),
                    node("burst.blight_cloud", 5.9f))),
            tier(row(node("tier.3", 0f), node("burst.hard_stones", 1.3f),
                    node("burst.high_voltage", 2.7f), node("burst.soul_harvest", 2.7f), node("burst.feedback", 3.7f),
                    node("burst.twin_hex", 3.7f), cluster("Storm", 4.9f), cluster("Hex's Grip", 4.9f))),
            tier(row(node("tier.4", 0f), node("burst.charged_stones", 1.3f), node("burst.storm_cloud", 2.7f),
                    node("burst.effigy", 2.7f))));

    private static final UpgradeTreePlan MORTAR = UpgradeTreePlan.of(
            tier(row(node("tier.0", 0f), node("mortar.big_bore", 1.3f), node("mortar.predictive_fire", 2.4f),
                    cluster("Shell charge", 3.5f))),
            tier(row(node("tier.1", 0f), cluster("Heavy shell", 1.3f), node("mortar.flare", 3.35f),
                    cluster("Payload", 4.35f))),
            tier(row(node("tier.2", 0f), node("mortar.overcharge", 1.3f), cluster("Heavy or Normal", 2.6f),
                    node("mortar.deep_crack", 4.6f), node("mortar.coated_shells", 6.35f))),
            tier(row(node("tier.3", 0f), cluster("Loading", 1.3f), node("mortar.lasting_mix", 6.35f))),
            tier(row(node("tier.4", 0f), cluster("Order", 1.3f), node("mortar.fire_for_effect", 3.35f),
                    node("mortar.air_strike", 4.5f))));

    private static final UpgradeTreePlan SCORCHER = UpgradeTreePlan.of(
            tier(row(node("tier.0", 0f), node("scorcher.hot_flame", 1.8f), node("scorcher.long_stream", 3.4f))),
            tier(row(node("tier.1", 0f), node("scorcher.core", 1.8f), node("scorcher.wide_nozzle", 3.4f),
                    node("base.range", 4.6f))),
            tier(row(node("tier.2", 0f), cluster("Captive", 1.8f), node("scorcher.hot_flame_2", 5.6f))),
            tier(row(node("tier.3", 0f), node("scorcher.torment", 2.8f), node("scorcher.terror", 2.8f),
                    node("scorcher.cold_snap", 2.8f), node("scorcher.blue_flame", 5.4f))),
            tier(row(node("tier.4", 0f), node("scorcher.possession", 2.8f), node("scorcher.scorched_earth", 2.8f),
                    node("scorcher.shatter", 2.8f), node("scorcher.unchained", 4.1f),
                    node("scorcher.blue_flame_2", 5.4f))));

    private static final UpgradeTreePlan AERIE = UpgradeTreePlan.of(
            tier(row(node("tier.0", 0f), node("aerie.deep_freeze", 1.8f), node("aerie.wide_comb", 3.2f))),
            tier(row(node("tier.1", 0f), node("aerie.release", 1.3f), node("aerie.sharp_sting", 2.4f),
                    node("aerie.wide_comb_2", 3.5f))),
            tier(row(node("tier.2", 0f), node("aerie.feeding", 1.3f), node("base.range.2", 2.5f),
                    node("aerie.deep_freeze_2", 3.6f), cluster("Second missile", 4.7f))),
            tier(row(node("tier.3", 0f), cluster("Around the ice", 1.5f), cluster("Apex", 3.8f),
                    node("aerie.rich_brood", 6.047f))),
            tier(row(node("tier.4", 0f), cluster("Gem", 1.5f))));

    private static final UpgradeTreePlan OBELISK = UpgradeTreePlan.of(
            tier(row(node("tier.0", 0f), node("base.range", 1.8f), node("obelisk.hum", 3.3f))),
            tier(row(node("tier.1", 0f), node("obelisk.sundial", 1.3f), node("obelisk.hush", 3.3f), node("obelisk.quick_toll", 4.5f),
                    node("obelisk.deep_pull", 5.7f))),
            tier(row(node("tier.2", 0f), cluster("Runestone", 1.8f))),
            tier(row(node("tier.3", 0f), node("obelisk.moon_shadow", 1.3f), node("base.range.2", 2.5f))),
            tier(row(node("tier.4", 0f), cluster("Payoff", 1.3f), node("obelisk.yesterday", 3.6f),
                    node("obelisk.menhir", 4.8f))));

    private static final UpgradeTreePlan BEACON = UpgradeTreePlan.of(
            tier(row(node("tier.0", 0f), node("beacon.afterglow", 3.5f))),
            tier(row(node("tier.1", 0f), node("beacon.spotlight", 1.2f), cluster("Lessons", 2.5f))),
            tier(row(node("tier.2", 0f), cluster("Edge of light", 1.2f))),
            tier(row(node("tier.3", 0f), node("beacon.sanctuary", 2.5f))),
            tier(row(node("tier.4", 0f), node("beacon.prism", 2.5f), node("beacon.watchman", 3.5f),
                    node("beacon.lightfall", 4.5f))));

    private UpgradeTreePlans() {
    }

    static UpgradeTreePlan of(TowerFactory.Type type) {
        return switch (type) {
            case SNIPER -> SNIPER;
            case BURST -> BURST;
            case MORTAR -> MORTAR;
            case SCORCHER -> SCORCHER;
            case AERIE -> AERIE;
            case OBELISK -> OBELISK;
            case BEACON -> BEACON;
        };
    }
}
