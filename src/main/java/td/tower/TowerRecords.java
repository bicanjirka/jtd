package td.tower;

/** Takes what a tower carries between waves out of its parts for a saved game, and puts a saved game's back. */
final class TowerRecords {

    private final TowerAccounting accounting;
    private final TowerExperience experience;
    private final TowerGrowth growth;
    private final TowerPurchases purchases;
    private final TowerStatPublisher published;
    private final AbilityBars abilityBars;

    TowerRecords(TowerAccounting accounting, TowerExperience experience, TowerGrowth growth, TowerPurchases purchases,
                 TowerStatPublisher published, AbilityBars abilityBars) {
        this.accounting = accounting;
        this.experience = experience;
        this.growth = growth;
        this.purchases = purchases;
        this.published = published;
        this.abilityBars = abilityBars;
    }

    TowerRecord record() {
        TowerAccount account = this.accounting.now();
        TowerTally tally = TowerTally.of(this.experience.xp(), account.damageDealt(), account.kills())
                .withXpCarried(this.growth.xpCarried()).withCharges(this.abilityBars.kept())
                .withBests(account.bests());
        return new TowerRecord(tally, this.purchases.paid(), this.purchases.use());
    }

    void restore(TowerTally tally, TowerUse use) {
        this.purchases.restore(use, this.published.upgrades().owned());
        this.accounting.restore(tally.damageDealt(), tally.kills(), tally.bests());
        this.growth.restore(tally.xp(), tally.xpCarried());
        this.abilityBars.restoreKept(tally.charges());
    }
}
