package td.ui;


import td.ui.enemy.EnemyPainter;

import td.ui.paint.SceneLight;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyOverlayDraw;

import java.awt.Graphics2D;
import java.util.List;

/**
 * The previews' way into the game's own enemy painter, which is package-private: they draw enemies through here, so a
 * preview shows what the game paints.
 */
public final class EnemyArtGame {

    private static final EnemyPainter PAINTER = new EnemyPainter();
    private static final td.ui.paint.KeptPictures PICTURES = new td.ui.paint.KeptPictures();

    private EnemyArtGame() {
    }

    /** Enemy bodies, then their rank badges and affix pips, as the wave preview paints them. */
    public static void paintEnemies(Graphics2D g, List<EnemyDraw> enemies, List<EnemyOverlayDraw> badges) {
        PICTURES.paint(() -> PAINTER.paintEnemies(g, enemies, badges));
    }

    /** One body, fade or emission under a level's light, as the board paints it. */
    public static void paintEnemy(Graphics2D g, EnemyDraw enemy, SceneLight light) {
        PICTURES.paint(() -> PAINTER.paintEnemy(g, enemy, light));
    }
}
