package td.ui.render;

import td.board.BoardGround;
import td.board.BoardShow;

import java.util.List;
import java.util.Optional;

/**
 * Everything needed to draw one frame of the board, without AWT, plus the selected enemy's
 * inspector sheet, so the EDT never reads a live mob. {@code cellGrid} is present only while the
 * dev panel's grid is on. Over the ground, the path marks, the cell highlight and the zone patches, {@code scene} holds
 * everything else already in paint order. {@code shadows} are the settled towers' shadows, which lie in the ground's kept
 * picture. {@code boardFlash} is present while a Nuke's light lies over the board, over everything else.
 * {@code thump} is how many pixels down the board the whole of it is thrown, by a stone that just struck it; up when negative.
 * {@code dark} is what a boss's fight has made of the ground, {@code plan} what a maze's lanes run between and what the level's sign lays in its ground.
 */
public record RenderFrame(int scale, int maxX, int maxY,
                          List<CellDraw> cells,
                          List<ZonePatchDraw> zones,
                          List<PathMarkerDraw> pathMarkers,
                          List<BoardDraw> scene,
                          Optional<InfoSheet> enemyInspection,
                          Optional<TowerSheet> towerSheet,
                          Optional<CellGridDraw> cellGrid,
                          BoardGround ground,
                          List<TowerShadowDraw> shadows,
                          Optional<BoardLightDraw> boardFlash,
                          float thump,
                          BoardDark dark,
                          GroundPlanDraw plan) {

    /** What it shows of the board that is heard too, its ground's mood being the one it is in or is still turning to. */
    public BoardShow boardShow() {
        Optional<PlaceDraw> place = this.plan.place();
        return new BoardShow(this.dark.mood().asked(), place.isPresent() ? place.get().stirs() : List.of());
    }

    /** Whether neither a boss's dark still sweeps over the ground nor the place still turns over. */
    public boolean isAtRest() {
        Optional<PlaceDraw> place = this.plan.place();
        return this.dark.isSettled() && (place.isEmpty() || place.get().isTold());
    }

    /** The towers in the scene, back to front. */
    public List<TowerSpriteDraw> towerSprites() {
        return this.scene.stream().filter(TowerSpriteDraw.class::isInstance).map(TowerSpriteDraw.class::cast).toList();
    }

    /** The enemy bodies, corpses and emissions in the scene, back to front. */
    public List<EnemyDraw> enemies() {
        return this.scene.stream().map(BoardDraw::unedged).filter(EnemyDraw.class::isInstance).map(EnemyDraw.class::cast).toList();
    }
}
