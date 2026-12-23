package td.ui.hud;

import td.board.BoardGeometry;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.path.Path;
import td.path.Vec2;
import td.ui.enemy.EnemyBadgeFrameBuilder;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.enemy.EnemySprites;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyOverlayDraw;
import td.world.GameHost;
import td.world.GameWorld;

import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * One enemy of a round as it stands in a preview: a real mob on a stage of its own, as large as its place allows, its
 * signs clear of its body.
 *
 * @param signs its rank badge, and its affix pips where the preview has no room for words
 * @param right the right edge of its body
 */
record StandingEnemy(DefinedEnemyMob mob, List<EnemyOverlayDraw> signs, float right) {

    /** The cell a body is first measured on, and the one its signs are sized for. */
    private static final int MEASURED_CELL = 60;
    private static final int SIGNS_CELL = 40;
    private static final float SIGNS_GAP = 2f;
    /** A body this many cells across or more fills its place; a smaller one stays smaller, down to the least share. */
    private static final float FULL_CELLS = 0.85f;
    private static final float LEAST_SHARE = 0.8f;

    /** Where a body stands: centred on {@code x}, its feet at {@code feet}, within {@code width} by {@code height}. */
    record Place(float x, float feet, float width, float height) {
    }

    /** With its rank badge alone: its affixes are written beside it. */
    static StandingEnemy ranked(EnemyDefinition definition, Rank rank, Place place) {
        Fitted fitted = fitted(definition, rank, place);
        return new StandingEnemy(fitted.mob, EnemyBadgeFrameBuilder.badge(fitted.mob, SIGNS_CELL, place.x, fitted.signsBottom()),
                (float) fitted.outline.getMaxX());
    }

    /** With its rank badge and affix pips. */
    static StandingEnemy signed(EnemyDefinition definition, Rank rank, Place place) {
        Fitted fitted = fitted(definition, rank, place);
        return new StandingEnemy(fitted.mob, EnemyBadgeFrameBuilder.badgeAndPips(fitted.mob, SIGNS_CELL, place.x, fitted.signsBottom()),
                (float) fitted.outline.getMaxX());
    }

    private record Fitted(DefinedEnemyMob mob, Rectangle2D outline) {

        float signsBottom() {
            return (float) this.outline.getMinY() - SIGNS_GAP;
        }
    }

    private static Fitted fitted(EnemyDefinition definition, Rank rank, Place place) {
        Rectangle2D measured = outlineOf(mobAt(definition, rank, MEASURED_CELL, new Vec2(0, 0)));
        double across = Math.max(measured.getWidth(), measured.getHeight()) / MEASURED_CELL;
        double share = Math.clamp(Math.sqrt(across / FULL_CELLS), LEAST_SHARE, 1);
        int cell = Math.max(1, (int) (MEASURED_CELL * share
                * Math.min(place.width / measured.getWidth(), place.height / measured.getHeight())));
        // A body grows in step with its cell, so the one outline measured places it at any size.
        double grown = (double) cell / MEASURED_CELL;
        double x = place.x - measured.getCenterX() * grown;
        double y = place.feet - measured.getMaxY() * grown;
        return new Fitted(mobAt(definition, rank, cell, new Vec2(x, y)), new Rectangle2D.Double(x + measured.getMinX() * grown,
                y + measured.getMinY() * grown, measured.getWidth() * grown, measured.getHeight() * grown));
    }

    /** A mob takes its size and place from its world as it is built, so each has a stage of its own. */
    private static DefinedEnemyMob mobAt(EnemyDefinition definition, Rank rank, int cell, Vec2 at) {
        GameWorld stage = new GameWorld(GameHost.noOp());
        stage.setBoard(BoardGeometry.of(cell, 0, 0));
        stage.setPath(new Path(List.of(at)));
        DefinedEnemyMob mob = PanelEnemy.previewMob(definition, rank, stage);
        mob.doTick(0);
        return mob;
    }

    private static Rectangle2D outlineOf(DefinedEnemyMob mob) {
        EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(mob, 1.0);
        return EnemySprites.silhouette(body).getBounds2D();
    }
}
