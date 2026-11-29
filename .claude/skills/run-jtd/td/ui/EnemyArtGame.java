package td.ui;

import td.ui.tower.SpellPainter;

import td.ui.enemy.EnemyPainter;

import td.ui.render.EnemyDraw;
import td.ui.render.EnemyOverlayDraw;

import java.awt.Graphics2D;
import java.util.List;

/**
 * The previews' way into the game's own enemy painter, which is package-private: they draw enemies through here, so a
 * preview shows what the game paints.
 */
public final class EnemyArtGame {

    private EnemyArtGame() {
    }

    /** Enemy bodies, then their rank badges and affix pips, as the wave preview paints them. */
    public static void paintEnemies(Graphics2D g, List<EnemyDraw> enemies, List<EnemyOverlayDraw> badges) {
        new EnemyPainter(SpellPainter::paintRune).paintEnemies(g, enemies, badges);
    }
}
