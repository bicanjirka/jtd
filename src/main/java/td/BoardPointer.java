package td;

import td.board.BoardGeometry;
import td.dev.CellReadout;
import td.spell.SpellSource;
import td.tower.Tower;
import td.util.ThreadConfined;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * What a click or a move of the pointer at a board pixel means: casting the spell in hand, placing a tower, selecting
 * one, or asking for the enemy there. Board pixels, not screen ones: 0,0 is the board's top-left.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BoardPointer {

    private final GameEngine engine;
    private final CellReadout readout;
    private final Consumer<Tower> selectTower;
    private final Runnable placingEnded;
    private final Runnable placingGoesOn;
    private final Runnable unSelect;
    private final SpellInput spells;

    // Set by a board click that asked for an enemy; cleared with every deselection.
    private boolean inspectingEnemy = false;
    // Whether the last press on the board was the spell's in hand, so the click it makes is no click of the board's.
    private boolean pressAimed = false;

    /**
     * @param selectTower   shows the tower a click selected
     * @param placingEnded  shows that the click ended placing
     * @param placingGoesOn shows the tower still being placed, after a click it could not pay for
     * @param unSelect      lets go of the selection, as a click on the board does first
     * @param flashSpell    flashes a spell's tile, for a press it could not take
     * @param endPlacing    ends the placing of a tower, which a spell taken in hand takes over
     */
    BoardPointer(GameEngine engine, CellReadout readout, Consumer<Tower> selectTower, Runnable placingEnded,
            Runnable placingGoesOn, Runnable unSelect, Consumer<SpellSource> flashSpell, Runnable endPlacing) {
        this.engine = engine;
        this.readout = readout;
        this.selectTower = selectTower;
        this.placingEnded = placingEnded;
        this.placingGoesOn = placingGoesOn;
        this.unSelect = unSelect;
        this.spells = new SpellInput(engine.getGameWorld().spells(), flashSpell, endPlacing, System::currentTimeMillis);
    }

    /** The player's hand on the spells. */
    SpellInput spells() {
        return this.spells;
    }

    /**
     * The board pressed with the primary button, or the secondary: while a spell is in hand the press is the spell's,
     * and a secondary press puts it down.
     */
    void press(int boardX, int boardY, boolean primary) {
        this.pressAimed = primary ? this.spells.pressed(boardX, boardY) : this.spells.cancel();
    }

    /** The pointer dragged over the board with a button down. */
    void drag(int boardX, int boardY) {
        this.spells.moved(boardX, boardY);
    }

    /** The board let go: a press that was the spell's casts it. */
    void release(int boardX, int boardY, boolean primary) {
        if (primary && this.pressAimed) {
            this.spells.released(boardX, boardY);
        }
    }

    /**
     * A click builds the tower being placed or selects the one on the cell; on nothing, and not placing, it asks for
     * the enemy there. A click whose press was the spell's does none of that, and leaves the selection as it is.
     */
    void click(int boardX, int boardY) {
        if (this.pressAimed) {
            return;
        }
        this.unSelect.run();
        boolean wasPlacing = this.engine.isPlacingTower();
        BoardGeometry board = this.engine.getGameWorld().getBoard();
        if (board.containsPixel(boardX, boardY)) {
            this.readout.showClickedCell(board.cellX(boardX), board.cellY(boardY));
        }
        Optional<Tower> clicked = this.engine.mouseClicked(boardX, boardY);
        clicked.ifPresent(this.selectTower);
        if (clicked.isEmpty() && !wasPlacing) {
            this.engine.requestEnemySelectionAt(boardX, boardY);
            this.inspectingEnemy = true;
        }
        if (wasPlacing && !this.engine.isPlacingTower()) {
            this.placingEnded.run();
        } else if (this.engine.isPlacingTower()) {
            // Refused for want of cash: the shop sheet and the ghost stay up for the next try. The sheet first, since
            // showing it clears the highlight.
            this.placingGoesOn.run();
            this.engine.highlightCell(boardX, boardY);
        }
    }

    /** Moves the placing ghost, and the dev panel's readout, to the cell under the pointer. */
    void move(int boardX, int boardY) {
        this.spells.moved(boardX, boardY);
        if (this.engine.isPlacingTower()) {
            this.engine.highlightCell(boardX, boardY);
        }
        BoardGeometry board = this.engine.getGameWorld().getBoard();
        if (board.containsPixel(boardX, boardY)) {
            this.readout.showPointerCell(board.cellX(boardX), board.cellY(boardY));
        } else {
            this.readout.clearPointerCell();
        }
    }

    /** The pointer left the board. */
    void leave() {
        this.spells.left();
        this.readout.clearPointerCell();
    }

    /**
     * Whether the last click asked for an enemy since the last deselection: until then a published frame's enemy is
     * not shown, so a frame built before a clear can't bring stale text back.
     */
    boolean isInspectingEnemy() {
        return this.inspectingEnemy;
    }

    /** Forgets that a click asked for an enemy, with every deselection. */
    void forgetEnemy() {
        this.inspectingEnemy = false;
    }
}
