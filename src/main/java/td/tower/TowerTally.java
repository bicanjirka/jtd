package td.tower;

import td.tower.ability.AbilityUnits;

import java.util.List;

/**
 * What a tower has earned and done so far: what a saved game keeps of it beyond what it bought.
 *
 * @param xpCarried the fraction of a point of XP a bonus left over, which the next earning adds to
 * @param charges   what each of its abilities whose bar is kept holds, in the order bought; none for a tower without
 * @param bests     the most it dealt in one hit and in one blast
 */
public record TowerTally(int xp, long damageDealt, int kills, float xpCarried, List<AbilityUnits> charges,
                         TowerBests bests) {

    public TowerTally {
        charges = List.copyOf(charges);
    }

    public static TowerTally of(int xp, long damageDealt, int kills) {
        return new TowerTally(xp, damageDealt, kills, 0f, List.of(), TowerBests.none());
    }

    public TowerTally withXpCarried(float carried) {
        return new TowerTally(this.xp, this.damageDealt, this.kills, carried, this.charges, this.bests);
    }

    public TowerTally withCharges(List<AbilityUnits> kept) {
        return new TowerTally(this.xp, this.damageDealt, this.kills, this.xpCarried, kept, this.bests);
    }

    public TowerTally withBests(TowerBests most) {
        return new TowerTally(this.xp, this.damageDealt, this.kills, this.xpCarried, this.charges, most);
    }
}
