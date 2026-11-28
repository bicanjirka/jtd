package td.dev;

/** The dev panel's readout of the board cell last clicked and the one under the pointer. */
public interface CellReadout {

    void showClickedCell(int cellX, int cellY);

    void showPointerCell(int cellX, int cellY);

    /** The pointer is off the board. */
    void clearPointerCell();
}
