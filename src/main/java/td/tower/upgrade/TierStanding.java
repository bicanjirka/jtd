package td.tower.upgrade;

import java.util.OptionalInt;

/**
 * How far a tower's XP has brought it up its tiers.
 *
 * @param xp   the XP it has earned
 * @param tier the tier that XP has opened
 * @param next the XP the tier above opens at; empty at the top
 */
public record TierStanding(int xp, int tier, OptionalInt next) {

    /** A tower that has earned nothing yet and has no tier to earn. */
    public static TierStanding none() {
        return new TierStanding(0, 0, OptionalInt.empty());
    }

    /** How far {@code xp} brings a tower up {@code tree}'s tiers. */
    public static TierStanding of(UpgradeTree tree, int xp) {
        int tier = tree.tiersEarned(xp);
        return new TierStanding(xp, tier, tree.tiers().stream().skip(tier + 1L).mapToInt(UpgradeTier::xp).findFirst());
    }
}
