package td.ui.place;

import td.board.Landmark;
import td.path.Vec2;

import java.util.ArrayList;
import java.util.List;

/** Where a part of the place has room for what lies on it: the spots farthest from every road, from what stands there and from one another. */
final class Clearings {

    /** In cells: how finely the ground is searched. */
    private static final double FINE = 0.2;
    /** How far from another spot counts as far as a cell from a road. */
    private static final double APART = 0.6;

    private Clearings() {
    }

    /** The {@code many} roomiest spots of the block {@code wide} by {@code tall} from {@code x, y} on, the roomiest first; none of a block with no ground. */
    static List<Vec2> of(HiveMap map, double x, double y, double wide, double tall, int many) {
        if (wide <= 0 || tall <= 0) {
            return List.of();
        }
        List<Landmark> standing = map.stage().landmarks();
        double[][] room = new double[(int) (wide / FINE) + 1][(int) (tall / FINE) + 1];
        for (int i = 0; i < room.length; i++) {
            for (int j = 0; j < room[i].length; j++) {
                double px = x + i * FINE;
                double py = y + j * FINE;
                room[i][j] = Math.min(map.gap(px, py), HiveMap.toNearest(standing, px, py));
            }
        }
        List<Vec2> found = new ArrayList<>();
        while (found.size() < many) {
            int column = 0;
            int row = 0;
            for (int i = 0; i < room.length; i++) {
                for (int j = 0; j < room[i].length; j++) {
                    if (room[i][j] > room[column][row]) {
                        column = i;
                        row = j;
                    }
                }
            }
            found.add(new Vec2(x + column * FINE, y + row * FINE));
            take(room, column, row);
        }
        return found;
    }

    /** Leaves less room round the spot at {@code column, row}, and none on it. */
    private static void take(double[][] room, int column, int row) {
        for (int i = 0; i < room.length; i++) {
            for (int j = 0; j < room[i].length; j++) {
                room[i][j] = Math.min(room[i][j], APART * FINE * Math.hypot(i - column, j - row));
            }
        }
    }
}
