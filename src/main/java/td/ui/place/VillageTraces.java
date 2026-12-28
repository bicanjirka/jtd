package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;

import java.awt.geom.AffineTransform;
import java.util.List;

/** The traces of those who live in the village, by their doors and at the pond: kept while they are there, left as it fell once they have fled. */
final class VillageTraces {

    private final HiveMap map;
    private final boolean lives;

    VillageTraces(HiveMap map, boolean swarms) {
        this.map = map;
        this.lives = !swarms;
    }

    void lay(LaidPieces relief) {
        List<Landmark> houses = this.map.all(LandmarkKind.HOUSE, LandmarkKind.MILL);
        for (int i = 0; i < houses.size(); i++) {
            this.household(relief, i, HiveMap.foot(houses.get(i)));
        }
        this.map.all(LandmarkKind.CART).forEach(cart -> relief.lay(Gardens.gourds(this.lives), cart.x() - 0.48, cart.y() + 1.7));
        this.map.all(LandmarkKind.POND).forEach(pond -> this.pond(relief, pond));
    }

    /** What lies about the door of the house number {@code house}, the mill among them: each has its own trade. */
    private void household(LaidPieces relief, int house, Vec2 door) {
        double x = door.x();
        double y = door.y();
        boolean on = this.lives;
        switch (house) {
            case 0 -> {
                relief.lay(YardThings.woodpile(on), x - 0.92, y - 0.32);
                relief.lay(YardThings.choppingBlock(on), x - 0.82, y + 0.3);
            }
            case 1 -> {
                relief.lay(YardThings.washing(0.95, on), x - 1.75, y - 0.68);
                relief.lay(YardThings.basket(on), x - 0.62, y - 0.02);
            }
            case 2 -> {
                relief.lay(Gardens.rows(on), x - 0.35, y - 1.22);
                relief.lay(YardThings.fence(5, on), x - 0.9, y - 1.08);
                relief.lay(YardThings.barrel(on), x + 0.52, y - 0.12);
                relief.lay(YardThings.barrow(on), x - 0.5, y + 0.6);
            }
            case 3 -> {
                // Young trees, lower than the house they stand by.
                AffineTransform beside = AffineTransform.getTranslateInstance(x + 0.8, y - 0.3);
                beside.scale(0.75, 0.75);
                relief.lay(Gardens.orchard(on), beside);
                relief.lay(YardThings.barrel(true), x - 0.52, y - 0.16);
            }
            case 4 -> {
                relief.lay(Gardens.beans(on), x + 1.15, y - 0.5);
                relief.lay(YardThings.woodpile(on), x - 0.95, y - 0.42);
            }
            default -> relief.lay(YardThings.barrel(on), x - 0.51, y - 0.13);
        }
    }

    /** The boat at the landing, or adrift with its oar beside it, and what grows on the water. */
    private void pond(LaidPieces relief, Landmark pond) {
        Vec2 foot = HiveMap.foot(pond);
        Vec2 middle = HiveMap.middle(pond);
        relief.lay(YardThings.lilies(2), middle.x() - 0.95, middle.y() - 0.62);
        relief.lay(YardThings.lilies(3), middle.x() + 0.88, middle.y() - 0.8);
        AffineTransform moored = AffineTransform.getTranslateInstance(this.lives ? foot.x() + 0.42 : middle.x() - 0.45, this.lives ? foot.y() - 0.62 : middle.y() - 0.05);
        moored.rotate(this.lives ? -1.35 : 0.42);
        relief.lay(YardThings.boat(this.lives), moored);
        if (!this.lives) {
            AffineTransform lost = AffineTransform.getTranslateInstance(middle.x() + 0.25, middle.y() + 0.28);
            lost.rotate(-0.5);
            relief.lay(YardThings.oar(false), lost);
        }
    }
}
