package td.ui.board;

import td.ui.enemy.EnemySprites;
import td.ui.tower.TowerSprites;

/**
 * The one bracket round a paint of the board. Every kept picture seen for the first time in it, an enemy's or a
 * tower's, draws from the board's one allowance, which the bracket opens once and closes once; what time the paint
 * left goes to pictures wanted soon.
 */
public final class BoardPaint {

    private BoardPaint() {
    }

    /** Opens a paint of the board. */
    public static void begin() {
        EnemySprites.beginPaint();
        TowerSprites.beginPaint();
    }

    /** Ends the paint {@link #begin} opened. */
    public static void end() {
        TowerSprites.endPaint();
        EnemySprites.endPaint();
    }
}
