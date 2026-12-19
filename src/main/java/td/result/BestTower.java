package td.result;

import td.tower.TowerFactory;

/**
 * The tower that dealt the most.
 *
 * @param cellX  its column
 * @param cellY  its row
 * @param tier   the highest of its tiers that is open
 * @param damage damage that landed, in hundredths
 */
public record BestTower(TowerFactory.Type type, int cellX, int cellY, int tier, long damage, int kills) {

    /** One that dealt nothing yet. */
    public static BestTower of(TowerFactory.Type type, int cellX, int cellY, int tier) {
        return new BestTower(type, cellX, cellY, tier, 0L, 0);
    }

    public BestTower withDealt(long dealt, int killed) {
        return new BestTower(this.type, this.cellX, this.cellY, this.tier, dealt, killed);
    }
}
