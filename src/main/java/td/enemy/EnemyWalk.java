package td.enemy;

/** What a mob's walk tells the towers and the economy once it ends: what it was worth and where it went. */
public interface EnemyWalk extends WalkReach {

    /** Its bounty, which weighs its score and a tower's experience, whether this walk ended in a kill or a leak. */
    int getBounty();

    /** The credits a kill pays: its bounty, less where its wave pays only a share of it. */
    int credits();

    /** What a kill scores: its bounty weighed by its rank, or a Boss's own score, more the earlier it falls. */
    int score();

    /** How the walk went: {@code ALIVE} while it lasts, then killed, leaked or hatched. */
    EnemyInspection.Fate fate();

    /** The lives reaching the end of the path takes, before the economy holds it to what is left. */
    int livesOnLeak();
}
