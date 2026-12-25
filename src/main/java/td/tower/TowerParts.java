package td.tower;

import td.tower.upgrade.UpgradeCeiling;
import td.tower.upgrade.UpgradeTree;

/**
 * The parts of a tower its kind's behaviour may be handed. A kind's factory picks from here what each part of the kind
 * uses; nothing else of a kind takes this.
 */
public final class TowerParts {

    private final TowerSite site;
    private final TurnClock clock;
    private final TowerStatPublisher published;
    private final TowerHits hits;
    private final TowerStatuses statuses;
    private final ShotArming arming;
    private final AbilityBars abilityBars;
    private final SpellCooldowns cooldowns;
    private final UpgradeTree tree;

    TowerParts(TowerSite site, TurnClock clock, TowerStatPublisher published, TowerHits hits, TowerStatuses statuses,
               ShotArming arming, AbilityBars abilityBars, SpellCooldowns cooldowns, UpgradeTree tree) {
        this.site = site;
        this.clock = clock;
        this.published = published;
        this.hits = hits;
        this.statuses = statuses;
        this.arming = arming;
        this.abilityBars = abilityBars;
        this.cooldowns = cooldowns;
        this.tree = tree;
    }

    /** Where it stands and what is measured from there. */
    public TowerSite site() {
        return this.site;
    }

    /** The tick of its latest turn. */
    public TurnClock clock() {
        return this.clock;
    }

    /** Its stats and the nodes they were worked out for, as published. */
    public TowerStatPublisher published() {
        return this.published;
    }

    /** How its hits and effects land on an enemy. */
    public TowerHits hits() {
        return this.hits;
    }

    /** The statuses it holds, a shot's charges among them. */
    public TowerStatuses statuses() {
        return this.statuses;
    }

    /** What its nodes arm each of its shots and hits with. */
    public ShotArming arming() {
        return this.arming;
    }

    /** The bars of the abilities it owns. */
    public AbilityBars abilityBars() {
        return this.abilityBars;
    }

    /** The cooldowns of the spells the player casts through it. */
    public SpellCooldowns cooldowns() {
        return this.cooldowns;
    }

    /** The tree its nodes come from, for a kind that words a node with the nodes before it. */
    public UpgradeTree tree() {
        return this.tree;
    }

    /** The most flat {@code stat} its nodes and tiers can give it at once. */
    public float mostUpgrades(TowerStat stat) {
        return UpgradeCeiling.flat(this.tree, stat);
    }
}
