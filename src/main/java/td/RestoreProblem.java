package td;

import td.path.Point;
import td.tower.TowerFactory;

/** One part of a saved game that could not be put back on the board, since the level or a tower changed after it. */
sealed interface RestoreProblem {

    /** Names the part and why, as the load's report lists it. */
    String text();

    private static String where(TowerFactory.Type type, Point cell) {
        return type.displayName() + " at " + cell.x() + "," + cell.y();
    }

    /** The tower's cell is not on the board. */
    record OffTheBoard(TowerFactory.Type type, Point cell) implements RestoreProblem {
        @Override
        public String text() {
            return where(this.type, this.cell) + " (off the board)";
        }
    }

    /** A tower restored earlier already stands on the cell. */
    record CellTaken(TowerFactory.Type type, Point cell) implements RestoreProblem {
        @Override
        public String text() {
            return where(this.type, this.cell) + " (another tower is on the cell)";
        }
    }

    /** The cell refused the tower. */
    record CellUnbuildable(TowerFactory.Type type, Point cell) implements RestoreProblem {
        @Override
        public String text() {
            return where(this.type, this.cell) + " (the cell takes no tower)";
        }
    }

    /** The tower's tree has no upgrade of that id. */
    record NoSuchUpgrade(TowerFactory.Type type, Point cell, String node) implements RestoreProblem {
        @Override
        public String text() {
            return where(this.type, this.cell) + ": upgrade " + this.node + " (no such upgrade)";
        }
    }

    /** The upgrade exists but the rebuilt tower may not buy it. */
    record UpgradeNotOnOffer(TowerFactory.Type type, Point cell, String node) implements RestoreProblem {
        @Override
        public String text() {
            return where(this.type, this.cell) + ": upgrade " + this.node + " (not on offer)";
        }
    }

    /** The level has no such wall. */
    record NoSuchWall(int lane, int wall) implements RestoreProblem {
        @Override
        public String text() {
            return "Wall " + this.wall + " on lane " + this.lane + " (no such wall)";
        }
    }

    /** The spell bar's slot names no spell there is. */
    record NoSuchSpell(String word) implements RestoreProblem {
        @Override
        public String text() {
            return "Spell " + this.word + " (no such spell)";
        }
    }

    /** The level gives no such spell of its own. */
    record NoSuchLevelSpell(String word) implements RestoreProblem {
        @Override
        public String text() {
            return "Spell " + this.word + " (the level gives no such spell)";
        }
    }

    /** No Mortar took the saved magazine. */
    record MagazineNotLoaded(Point mortar) implements RestoreProblem {
        @Override
        public String text() {
            return "Magazine of the Mortar at " + this.mortar.x() + "," + this.mortar.y();
        }
    }
}
