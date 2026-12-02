package td.ui.board;

import td.ui.render.CellDraw;

/** What a placement hover tells the player of its cell: a tower builds there, would once credits allow, or never can. */
enum Placing {
    BUILD,
    SHORT,
    BLOCKED;

    /** Where nothing builds is blocked whatever the credits; a free cell they don't cover yet is short. */
    static Placing of(CellDraw cell) {
        if (!cell.buildable()) {
            return BLOCKED;
        }
        return cell.affordable() ? BUILD : SHORT;
    }
}
