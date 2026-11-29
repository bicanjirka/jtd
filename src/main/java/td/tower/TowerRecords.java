package td.tower;

/** Takes what a tower carries between waves out of its parts for a saved game, and puts a saved game's back. */
final class TowerRecords {

    private final TowerAccounting accounting;
    private final TowerExperience experience;
    private final TowerGrowth growth;
    private final TowerPurchases purchases;
    private final TowerStatPublisher published;

    TowerRecords(TowerAccounting accounting, TowerExperience experience, TowerGrowth growth, TowerPurchases purchases,
                 TowerStatPublisher published) {
        this.accounting = accounting;
        this.experience = experience;
        this.growth = growth;
        this.purchases = purchases;
        this.published = published;
    }

    TowerRecord record() {
        TowerAccount account = this.accounting.now();
        TowerTally tally = TowerTally.of(this.experience.xp(), account.damageDealt(), account.kills())
                .withXpCarried(this.growth.xpCarried());
        return new TowerRecord(tally, this.purchases.paid(), this.purchases.use());
    }

    /** What the tower was bought for is fixed when it is built, so {@code record}'s price is not read. */
    void restore(TowerRecord record) {
        TowerTally tally = record.tally();
        this.purchases.restore(record.use(), this.published.upgrades().owned());
        this.accounting.restore(tally.damageDealt(), tally.kills());
        this.growth.restore(tally.xp(), tally.xpCarried());
    }
}
