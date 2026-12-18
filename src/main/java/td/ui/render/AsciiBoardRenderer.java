package td.ui.render;

import java.util.Arrays;
import java.util.Map;

/**
 * A minimal text backend for {@link RenderFrame}: enemies and towers as an ASCII grid. Used for
 * debug logging, and proves the frame model is backend-independent.
 */
public final class AsciiBoardRenderer {

    private static final char EMPTY = '.';
    private static final char UNKNOWN = '?';
    /** The looks a board text tells apart; every other enemy reads as unknown. */
    private static final Map<EnemyLook, Character> ENEMY_CHARS = Map.of(
            EnemyLook.CIRCLE, 'c', EnemyLook.GHOST, 'g', EnemyLook.SQUARE, 's', EnemyLook.TRIANGLE, 't');

    private static int cellOf(float pixel, int scale) {
        return (int) (pixel / scale);
    }

    private static void place(char[][] grid, int x, int y, char c) {
        if (y >= 0 && y < grid.length && x >= 0 && x < grid[0].length) {
            grid[y][x] = c;
        }
    }

    private static char towerChar(TowerLook look) {
        return switch (look) {
            case SNIPER -> '1';
            case BURST, STORMCALLER, HEXER -> '2';
            case OBELISK, RUNE_OF_STILLNESS, RUNE_OF_AGES, RUNE_OF_SHADOW -> '4';
            case BEACON -> 'A';
            case MORTAR -> 'M';
            case AERIE, RUBY, SHADE, MOONSTONE, BLOODSTONE -> 'K';
            case SCORCHER, SOULFIRE -> 'N';
        };
    }

    private static char enemyChar(EnemyLook look, boolean fading) {
        char c = ENEMY_CHARS.getOrDefault(look, UNKNOWN);
        return fading ? Character.toUpperCase(c) : c;
    }

    public String render(RenderFrame frame) {
        int scale = frame.scale();
        int width = (frame.maxX() + 1) / scale;
        int height = (frame.maxY() + 1) / scale;
        char[][] grid = new char[height][width];
        for (char[] row : grid) {
            Arrays.fill(row, EMPTY);
        }

        for (TowerSpriteDraw sprite : frame.towerSprites()) {
            place(grid, sprite.boardX() / scale, sprite.boardY() / scale, towerChar(sprite.look()));
        }
        for (EnemyDraw enemy : frame.enemies()) {
            switch (enemy) {
                case EnemyBodyDraw body ->
                        place(grid, cellOf(body.x(), scale), cellOf(body.y(), scale), enemyChar(body.look(), false));
                case EnemyFadeDraw fade ->
                        place(grid, cellOf(fade.body().x(), scale), cellOf(fade.body().y(), scale), enemyChar(fade.body().look(), true));
                case EnemyEmissionDraw ignored -> {
                }
            }
        }

        StringBuilder sb = new StringBuilder();
        for (char[] row : grid) {
            sb.append(row).append('\n');
        }
        return sb.toString();
    }
}
