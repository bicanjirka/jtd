package td.tower;

import td.tower.upgrade.Mechanic;
import td.tower.upgrade.OwnedMechanics;
import td.world.GameWorld;

import java.util.function.Supplier;

/**
 * One tower's parts, wired to each other: which parts a tower is made of and what each is handed. The kind's
 * behaviour is built in the middle, from the parts a kind may use, and what reads the kind is built after it.
 */
final class TowerAssembly<K extends TowerKind> {

    private final TowerParts parts;
    private final K kind;
    private final TowerExperience experience;
    private final TowerAccounting accounting;
    private final TowerPurchases purchases;
    private final TowerUpgrades upgrades;
    private final TowerGrowth growth;
    private final TowerSheets sheets;
    private final TowerRecords records;

    TowerAssembly(Tower owner, TowerBlueprint<K> blueprint, GameWorld context, int cellX, int cellY, int paid) {
        this.experience = new TowerExperience(context.playtestRules());
        long entriesBeforeBuilt = context.enemies().entries();
        int scale = context.getBoard().scale();
        TowerSite site = new TowerSite(cellX, cellY, scale, context.level().paths(), context.waves());
        TurnClock clock = new TurnClock();
        // Read only once the kind below is built: first to hold what its tiers give from the start.
        Supplier<OwnedMechanics<? extends Mechanic>> mechanics = this::mechanicsOfKind;
        TowerStatPublisher published = new TowerStatPublisher(owner, blueprint.base(), this.experience, context.towers(), scale);
        this.accounting = new TowerAccounting(context.waves(), clock::now);
        TowerStatuses statuses = new TowerStatuses(published, clock::now);
        TowerHits hits = new TowerHits(owner, published, this.accounting, context.economy(), context.random());
        this.purchases = new TowerPurchases(paid, context.economy(), context.waves());
        this.upgrades = new TowerUpgrades(owner, context, published, this.purchases, this.experience, mechanics);
        this.growth = new TowerGrowth(owner, context, this.experience, mechanics, entriesBeforeBuilt);
        ShotArming arming = new ShotArming(this.upgrades, published, statuses, hits);
        SpellCooldowns cooldowns = new SpellCooldowns(mechanics, clock::now, () -> !context.economy().isClosed()
                && (context.waves().clock().out() || context.enemies().aliveCount() > 0),
                context.playtestRules()::spellsWithoutCooldown);
        this.parts = new TowerParts(site, clock, published, hits, statuses, arming,
                new AbilityBars(mechanics), cooldowns, blueprint.tree());
        this.kind = blueprint.kind().apply(this.parts);
        this.growth.holdStartingTiers();
        this.sheets = new TowerSheets(blueprint, context, this.kind, this.parts, owner, this.upgrades, this.experience,
                this.accounting, paid);
        this.records = new TowerRecords(this.accounting, this.experience, this.growth, this.purchases, published);
    }

    private OwnedMechanics<? extends Mechanic> mechanicsOfKind() {
        return this.kind.ownedMechanics();
    }

    TowerParts parts() {
        return this.parts;
    }

    K kind() {
        return this.kind;
    }

    TowerExperience experience() {
        return this.experience;
    }

    TowerAccounting accounting() {
        return this.accounting;
    }

    TowerPurchases purchases() {
        return this.purchases;
    }

    TowerUpgrades upgrades() {
        return this.upgrades;
    }

    TowerGrowth growth() {
        return this.growth;
    }

    TowerSheets sheets() {
        return this.sheets;
    }

    TowerRecords records() {
        return this.records;
    }
}
