package td.result;

/**
 * One Boss fight of a level, whatever bodies it went on in.
 *
 * @param enemy the id of the enemy it began with
 * @param ticks game ticks from its first body entering to its end, or to the level's while it still stands; time it spent
 *              away from the board included
 * @param score what its kill scored; 0 for one that was not killed
 */
public record BossRow(String enemy, End end, int ticks, int score) {

    public enum End {
        KILLED,
        /** One of its bodies reached the end of its path, whatever became of the others. */
        GOT_THROUGH,
        /** It was on the board as the level ended. */
        STANDING
    }
}
