package td.tower.beacon;

import td.tower.TierRise;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeTree;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** What the towers in a Beacon's own light learn from it: Kinship, Mentor's lesson, Head Start and Breakthrough. */
final class BeaconLessons {

    private BeaconLessons() {
    }

    /** The XP bonus {@code earner}, a tower in a light of {@code spec} with {@code lit}, has: Kinship and Mentor. */
    static float xpFor(Tower earner, LightSpec spec, List<Tower> lit) {
        float kinship = spec.kinship() ? KinshipMechanic.xpFor(otherTypesFor(earner, lit)) : 0f;
        float lesson = switch (spec.lesson()) {
            case MENTOR -> apprentice(lit).filter(apprentice -> apprentice == earner).isPresent() ? MentorMechanic.XP : 0f;
            case NONE, BREAKTHROUGH -> 0f;
        };
        return kinship + lesson;
    }

    /** The tower types in {@code lit} other than {@code earner}'s. */
    private static int otherTypesFor(Tower earner, List<Tower> lit) {
        // Membership only: the count is all that is read.
        Set<TowerFactory.Type> types = EnumSet.noneOf(TowerFactory.Type.class);
        for (Tower tower : lit) {
            types.add(tower.getType());
        }
        types.remove(earner.getType());
        return types.size();
    }

    /** The tower of {@code lit} with the least XP, the earliest built on a tie; empty when there is none. */
    static Optional<Tower> apprentice(List<Tower> lit) {
        return lit.stream().min(Comparator.comparingInt(tower -> tower.experience().xp()));
    }

    /**
     * Head Start: a Lit tower under the floor earns what it lacks, every tick, so one built or lit later is lifted too.
     * Whether it lifted any.
     */
    static boolean liftToFloor(int floor, List<Tower> lit) {
        boolean lifted = false;
        for (Tower tower : lit) {
            int lacking = floor - tower.experience().xp();
            if (lacking > 0) {
                tower.earnXp(lacking);
                lifted = true;
            }
        }
        return lifted;
    }

    /**
     * Breakthrough: a Lit tower whose tier rose this tick, beyond what Head Start's {@code floor} gives, teaches every
     * other Lit tower. Only a tier that gives or holds a node teaches. Each tower opens each tier once, so the chain
     * ends by itself. Whether any taught.
     */
    static boolean teachBreakthroughs(int gameTime, List<Tower> lit, int floor) {
        boolean any = false;
        for (Tower opener : lit) {
            TierRise rise = opener.tierRise();
            UpgradeTree tree = opener.upgradeTree();
            int taught = Math.min(rise.to(), tree.lastGivingTier());
            // A tier the light's own XP floor opens teaches no one, or building and selling towers would farm XP.
            if (rise.ticksSince(gameTime, 0).isPresent() && taught > rise.from() && tree.tiers().get(taught).xp() > floor) {
                lit.stream().filter(tower -> tower != opener).forEach(tower -> tower.earnXp(BreakthroughMechanic.XP));
                any = true;
            }
        }
        return any;
    }
}
