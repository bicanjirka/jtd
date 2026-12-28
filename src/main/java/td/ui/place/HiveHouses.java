package td.ui.place;

import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.geom.Rectangle2D;

/** The houses of the village and those of the city behind its wall: two planes of roof over a low front, no two alike side by side. */
final class HiveHouses {

    private static final Roofs LIVED_IN = new Roofs(new Color(0x543428), new Color(0x40251B), new Color(0x44382D), new Color(0x2A2019));
    private static final Roofs DESERTED = new Roofs(new Color(0x362924), new Color(0x281C18), new Color(0x29231E), new Color(0x1C1612));
    static final Roofs OF_THE_CITY = new Roofs(new Color(0x40332D), new Color(0x2F231F), new Color(0x2C2622), new Color(0x1E1815));
    private static final Color HOLE = new Color(0x120D0A);
    static final Color WINDOW = new Color(0xCA9C4E);
    /** How far a roof stands out past the walls. */
    private static final double EAVES = 0.05;

    private HiveHouses() {
    }

    /** The tones of a house: its roof's lit plane and the other, its front and what of it lies in shade. */
    record Roofs(Color lit, Color body, Color front, Color shade) {
    }

    /** Its measures: half its width, how high its front is, how high its roof rises over that, and how deep it is. */
    record Build(double half, double front, double rise, double deep) {
    }

    /** The house of the village number {@code seed}, lived in or deserted. */
    static StandingPieces ofVillage(int seed, boolean lives) {
        StandingPieces house = new StandingPieces();
        double foot = -0.08;
        house.castFlat(-0.38, foot, 0.4, foot - 0.4, 0.62, foot - 0.3, 0.6, foot - 0.04, 0.46, foot + 0.05, -0.3, foot + 0.05);
        Roofs roofs = lives ? LIVED_IN : DESERTED;
        boolean isGabled = Noise.of(seed, 49) < 0.5;
        Build build = new Build(0.38, 0.23, isGabled ? 0.32 : 0.36, 0.5);
        LaidPieces front = house.front();
        if (isGabled) {
            chimney(front, roofs, 0.2, foot - 0.86);
            gabled(front, roofs, build, 0, foot);
        } else {
            chimney(front, roofs, -0.22, foot - 0.78);
            ridged(front, roofs, build, 0, foot);
        }
        // One window and a door to the side: two alike would look back.
        front.lay(new Rectangle2D.Double(-0.25, foot - 0.18, 0.16, 0.11), lives ? WINDOW : HOLE);
        front.lay(new Rectangle2D.Double(0.09, foot - 0.19, 0.13, 0.19), HOLE);
        return house;
    }

    private static void chimney(LaidPieces onto, Roofs roofs, double x, double top) {
        onto.cut(roofs.front(), x - 0.06, top, x + 0.02, top, x + 0.02, top + 0.3, x - 0.06, top + 0.3);
        onto.cut(roofs.shade(), x + 0.02, top, x + 0.07, top, x + 0.07, top + 0.3, x + 0.02, top + 0.3);
    }

    /** One whose gable faces the viewer. */
    static void gabled(LaidPieces onto, Roofs roofs, Build build, double x, double foot) {
        double half = build.half();
        double eaves = foot - build.front();
        double ridge = eaves - build.rise();
        double back = build.deep() * 0.8;
        double low = 0.05;
        onto.cut(roofs.front(), x - half, foot, x - half, eaves, x, ridge, x + half, eaves, x + half, foot);
        onto.cut(roofs.shade(), x, ridge, x + half, eaves, x + half, eaves + 0.07, x, ridge + 0.09, x - half, eaves + 0.07, x - half, eaves);
        onto.cut(roofs.lit(), x - half - EAVES, eaves + low, x, ridge - 0.02, x, ridge - 0.02 - back, x - half - EAVES, eaves + low - back);
        onto.cut(roofs.body(), x + half + EAVES, eaves + low, x, ridge - 0.02, x, ridge - 0.02 - back, x + half + EAVES, eaves + low - back);
    }

    /** One whose ridge runs across the screen. */
    static void ridged(LaidPieces onto, Roofs roofs, Build build, double x, double foot) {
        double half = build.half();
        double eaves = foot - build.front();
        double ridge = eaves - build.rise();
        onto.cut(roofs.front(), x - half, foot, x - half, eaves, x + half, eaves, x + half, foot);
        onto.cut(roofs.shade(), x - half, eaves, x + half, eaves, x + half, eaves + 0.06, x - half, eaves + 0.06);
        double back = ridge - build.deep() * 0.28;
        onto.cut(roofs.lit(), x - half + 0.01, ridge, x - half + 0.06, back, x + half - 0.06, back, x + half - 0.01, ridge);
        onto.cut(roofs.body(), x - half + 0.01, ridge, x + half - 0.01, ridge, x + half + EAVES, eaves + 0.03, x - half - EAVES, eaves + 0.03);
    }
}
