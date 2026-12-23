package td.tower;

/**
 * What a tower has achieved so far.
 *
 * @param damageDealt damage that landed, in hundredths
 * @param bests       the most it dealt in one hit and in one blast
 */
public record TowerFeats(int kills, long damageDealt, TowerBests bests) {

    private static final TowerFeats NONE = new TowerFeats(0, 0L, TowerBests.none());

    public static TowerFeats none() {
        return NONE;
    }
}
