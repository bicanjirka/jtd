package td.ui.upgrade;

import td.tower.TowerFactory;

import static td.ui.upgrade.UpgradeTreePlan.cluster;
import static td.ui.upgrade.UpgradeTreePlan.node;
import static td.ui.upgrade.UpgradeTreePlan.row;
import static td.ui.upgrade.UpgradeTreePlan.tier;

/**
 * Every tower's hand-placed Upgrades panel. Nodes of several tiers share a column where they can, and a lone node over
 * or under a cluster stands on its middle or on a member. Where a tree's builds are the members of a cluster, their nodes
 * may share slots, so each tier keeps to one row; so may the members of a cluster that follows one, each placed on its
 * own. A tier's own node comes first in its tier's bottom row, Tier 0's too, and stays empty where the tree gives none.
 * A tier with no node yet has an empty row.
 */
final class UpgradeTreePlans {

    /** The column of every tier's own node. */
    private static final float FREE = 55f;

    private static final UpgradeTreePlan SNIPER = UpgradeTreePlan.of(
            tier(row(node("tier.0", FREE), node("sniper.rifling", 119f), cluster("Ricochet", 182f))),
            tier(row(node("tier.1", FREE), node("sniper.deadeye", 119f), cluster("Aim", 182f),
                    node("sniper.fourth_shot", 321f))),
            tier(row(node("tier.2", FREE), node("sniper.exposing_crits", 119f), node("sniper.hard_rounds", 207f),
                    cluster("Ammo", 296f))),
            tier(row(node("tier.3", FREE), cluster("Rounds", 182f), node("sniper.snap_shot", 321f))),
            tier(row(node("tier.4", FREE), cluster("Finisher", 182f), node("sniper.long_shot", 321f))));

    private static final UpgradeTreePlan BURST = UpgradeTreePlan.of(
            tier(row(node("tier.0", FREE), node("burst.flint_stones", 119f), node("base.range", 177f))),
            tier(row(node("tier.1", FREE), cluster("Stormcaller or Hexer", 119f), node("burst.arc", 235f),
                    cluster("Hex", 298f))),
            tier(row(node("tier.2", FREE), node("base.range.2", 119f), node("burst.conductor", 235f),
                    node("burst.contagion", 235f), cluster("Arc's path", 298f), node("burst.reckoning", 298f),
                    node("burst.blight_cloud", 347f))),
            tier(row(node("tier.3", FREE), node("burst.hard_stones", 119f), node("burst.high_voltage", 177f),
                    node("burst.soul_harvest", 177f), node("burst.feedback", 235f), node("burst.twin_hex", 235f),
                    cluster("Storm", 298f), cluster("Hex's Grip", 298f))),
            tier(row(node("tier.4", FREE), node("burst.charged_stones", 119f), node("burst.storm_cloud", 323f),
                    node("burst.effigy", 323f))));

    private static final UpgradeTreePlan MORTAR = UpgradeTreePlan.of(
            tier(row(node("tier.0", FREE), node("mortar.big_bore", 119f), cluster("Shell charge", 182f),
                    node("mortar.predictive_fire", 343f))),
            tier(row(node("tier.1", FREE), node("mortar.flare", 119f), cluster("Heavy shell", 167f),
                    cluster("Payload", 268f))),
            tier(row(node("tier.2", FREE), node("mortar.overcharge", 119f), cluster("Heavy or Normal", 182f),
                    node("mortar.deep_crack", 290f), node("mortar.coated_shells", 343f))),
            tier(row(node("tier.3", FREE), cluster("Loading", 158f), node("mortar.lasting_mix", 343f))),
            tier(row(node("tier.4", FREE), node("mortar.fire_for_effect", 119f), cluster("Order", 182f),
                    node("mortar.air_strike", 343f))));

    private static final UpgradeTreePlan SCORCHER = UpgradeTreePlan.of(
            tier(row(node("tier.0", FREE), node("scorcher.hot_flame", 119f), node("scorcher.long_stream", 177f))),
            tier(row(node("tier.1", FREE), node("scorcher.core", 119f), node("scorcher.wide_nozzle", 211f),
                    node("base.range", 269f))),
            tier(row(node("tier.2", FREE), node("scorcher.hot_flame_2", 119f), cluster("Captive", 191f))),
            tier(row(node("tier.3", FREE), node("scorcher.blue_flame", 119f), node("scorcher.torment", 240f),
                    node("scorcher.terror", 240f), node("scorcher.cold_snap", 240f))),
            tier(row(node("tier.4", FREE), node("scorcher.blue_flame_2", 119f), node("scorcher.possession", 240f),
                    node("scorcher.scorched_earth", 240f), node("scorcher.shatter", 240f),
                    node("scorcher.unchained", 334f))));

    private static final UpgradeTreePlan AERIE = UpgradeTreePlan.of(
            tier(row(node("tier.0", FREE), node("aerie.deep_freeze", 177f), node("aerie.wide_comb", 235f))),
            tier(row(node("tier.1", FREE), node("aerie.release", 119f), node("aerie.sharp_sting", 177f),
                    node("aerie.wide_comb_2", 235f))),
            tier(row(node("tier.2", FREE), node("aerie.feeding", 119f), node("aerie.deep_freeze_2", 177f),
                    node("base.range.2", 235f), cluster("Missile", 298f))),
            tier(row(node("tier.3", FREE), cluster("Apex", 119f), cluster("Around the ice", 235f),
                    node("aerie.rich_brood", 347f))),
            tier(row(node("tier.4", FREE), cluster("Gem", 298f))));

    private static final UpgradeTreePlan OBELISK = UpgradeTreePlan.of(
            tier(row(node("tier.0", FREE), node("base.range", 119f), node("obelisk.hum", 177f))),
            tier(row(node("tier.1", FREE), node("obelisk.quick_toll", 119f), node("obelisk.deep_pull", 177f),
                    node("obelisk.hush", 235f), node("obelisk.sundial", 293f))),
            tier(row(node("tier.2", FREE), cluster("Runestone", 146f))),
            tier(row(node("tier.3", FREE), node("base.range.2", 119f), node("obelisk.moon_shadow", 293f))),
            tier(row(node("tier.4", FREE), cluster("Payoff", 146f), node("obelisk.yesterday", 293f),
                    node("obelisk.menhir", 351f))));

    private static final UpgradeTreePlan BEACON = UpgradeTreePlan.of(
            tier(row(node("tier.0", FREE), node("beacon.afterglow", 119f))),
            tier(row(node("tier.1", FREE), cluster("Lessons", 164f), node("beacon.spotlight", 339f))),
            tier(row(node("tier.2", FREE), cluster("Edge of light", 213f))),
            tier(row(node("tier.3", FREE), node("beacon.sanctuary", 119f))),
            tier(row(node("tier.4", FREE), node("beacon.watchman", 119f), node("beacon.prism", 213f),
                    node("beacon.lightfall", 339f))));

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
