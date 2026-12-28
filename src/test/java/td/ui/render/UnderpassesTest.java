package td.ui.render;

import org.junit.jupiter.api.Test;
import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Path;
import td.path.Vec2;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UnderpassesTest {

    private static final int SCALE = 10;
    /** A road down the board through the cell 5, 5, and one across the board through it. */
    private static final Path DOWN = new Path(List.of(new Vec2(55, 5), new Vec2(55, 105)));
    private static final Path ACROSS = new Path(List.of(new Vec2(5, 55), new Vec2(105, 55)));
    /** A piece three cells wide on the row of that cell, standing over the cell itself. */
    private static final SceneryPiece PIECE = SceneryPiece.of(Landmark.at(LandmarkKind.BRIDGE, 4, 5).over(3, 1));
    private static final SceneryPiece.Cover CELL = SceneryPiece.Cover.of(5, 5, 1, 1);

    private static float rowOf(Scenery scenery, SceneryDraw.Part part) {
        return scenery.draws().stream().filter(placed -> ((SceneryDraw) placed.draw()).part() == part).findFirst().orElseThrow().foot();
    }

    @Test
    void aWalkerOnCoveredGroundSortsBetweenThePiecesBackAndItsFrontAndOutsideItAtItsOwnRow() {
        Scenery scenery = Scenery.of(List.of(PIECE.over(CELL)), List.of(DOWN), SCALE);
        float back = rowOf(scenery, SceneryDraw.Part.BACK);
        float front = rowOf(scenery, SceneryDraw.Part.FRONT);

        float inFarHalf = scenery.underpasses().inside(DOWN, 55, 51, 51).foot();
        float inNearHalf = scenery.underpasses().inside(DOWN, 55, 59, 59).foot();

        assertThat(back).isLessThan(front);
        assertThat(inFarHalf).isStrictlyBetween(back, front);
        assertThat(inNearHalf).isStrictlyBetween(inFarHalf, front);
        assertThat(scenery.underpasses().inside(DOWN, 55, 49, 49).foot()).isEqualTo(49);
        assertThat(scenery.underpasses().inside(DOWN, 55, 61, 61).foot()).isEqualTo(61);
    }

    @Test
    void aBodyThatIsNeverHiddenSortsAfterTheFrontOfThePieceItIsUnder() {
        Scenery scenery = Scenery.of(List.of(PIECE.over(CELL)), List.of(DOWN), SCALE);
        float front = rowOf(scenery, SceneryDraw.Part.FRONT);

        assertThat(scenery.underpasses().before(DOWN, 55, 51, 51).foot()).isGreaterThan(front);
        assertThat(scenery.underpasses().before(DOWN, 55, 59, 59).foot()).isGreaterThan(front).isGreaterThanOrEqualTo(59);
        assertThat(scenery.underpasses().before(DOWN, 55, 49, 49).foot()).isEqualTo(49);
    }

    @Test
    void ofTwoRoadsThroughTheSameCellsOnlyTheOneThatRunsTheCoversWayIsUnderThePiece() {
        Underpasses underpasses = Underpasses.of(List.of(ACROSS, DOWN), List.of(PIECE.over(CELL.of(SceneryPiece.Cover.Way.DOWN))), SCALE);

        assertThat(underpasses.inside(DOWN, 55, 55, 55).foot()).isLessThan(PIECE.frontRow(SCALE));
        assertThat(underpasses.inside(ACROSS, 55, 55, 55).foot()).isEqualTo(55);
    }

    @Test
    void everyRoadOverAMouthsGroundIsInsideItAndARoadThatMissesItIsNot() {
        Path beside = new Path(List.of(new Vec2(75, 5), new Vec2(75, 105)));

        Underpasses underpasses = Underpasses.of(List.of(ACROSS, DOWN, beside), List.of(PIECE.over(CELL)), SCALE);

        assertThat(underpasses.inside(DOWN, 55, 55, 55).foot()).isLessThan(PIECE.frontRow(SCALE));
        assertThat(underpasses.inside(ACROSS, 55, 55, 55).foot()).isLessThan(PIECE.frontRow(SCALE));
        assertThat(underpasses.inside(beside, 55, 55, 55).foot()).isEqualTo(55);
    }

    @Test
    void whatStandsWithoutCoveringARoadHidesNoWalker() {
        Scenery scenery = Scenery.of(List.of(PIECE), List.of(DOWN), SCALE);

        assertThat(scenery.underpasses().inside(DOWN, 55, 55, 55).foot()).isEqualTo(55);
        assertThat(scenery.draws()).singleElement().satisfies(placed -> assertThat(((SceneryDraw) placed.draw()).part()).isEqualTo(SceneryDraw.Part.FRONT));
    }
}
