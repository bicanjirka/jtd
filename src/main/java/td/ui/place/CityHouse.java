package td.ui.place;

import java.awt.Color;
import java.awt.Shape;

/**
 * A house of the city on its {@link CityPlan}: the spot of its near corner, and its measures.
 */
record CityHouse(double along, double behind, Size size) {

    private static final Color WALL = new Color(0x342D28);
    private static final Color WALL_SHADE = new Color(0x211C19);
    private static final double EAVES = 0.04;
    private static final double PANE = 0.08;
    private static final double UNDER_RIDGE = 0.16;

    /** How long it is along the wall and how deep, how high its walls are, and how far its roof rises over them. */
    record Size(double wide, double deep, double high, double rise) {
    }

    /** The tones of a roof: of its plane in the light, of the one in the shade, and of the one turned away. */
    record Roof(Color lit, Color shade, Color far) {
    }

    /** Lays it with the ridge along the gate's wall, so that a whole plane of its roof lies in the light. */
    void layAlong(LaidPieces onto, Roof roof) {
        this.walls(onto);
        this.roofAlong(onto, roof);
    }

    /** Lays that roof alone. */
    void roofAlong(LaidPieces onto, Roof roof) {
        double middle = this.behind + this.size.deep() / 2;
        double top = this.size.high() + this.size.rise();
        double from = this.along - this.size.wide() - EAVES;
        double to = this.along + EAVES;
        double low = this.size.high() - EAVES * 2 * this.size.rise() / this.size.deep();
        CityPlan.lay(onto, WALL_SHADE, this.along, this.behind, this.size.high(), this.along, middle, top, this.along, this.behind + this.size.deep(), this.size.high());
        CityPlan.lay(onto, roof.far(), from, middle, top, to, middle, top, to, this.behind + this.size.deep() + EAVES, low, from, this.behind + this.size.deep() + EAVES, low);
        CityPlan.lay(onto, roof.lit(), from, middle, top, to, middle, top, to, this.behind - EAVES, low, from, this.behind - EAVES, low);
    }

    /** Lays it with a gable toward the gate's side. */
    void layGabled(LaidPieces onto, Roof roof) {
        this.walls(onto);
        double middle = this.along - this.size.wide() / 2;
        double top = this.size.high() + this.size.rise();
        double from = this.behind - EAVES;
        double to = this.behind + this.size.deep() + EAVES;
        double low = this.size.high() - EAVES * 2 * this.size.rise() / this.size.wide();
        CityPlan.lay(onto, roof.far(), middle, from, top, middle, to, top, this.along - this.size.wide() - EAVES, to, low, this.along - this.size.wide() - EAVES, from, low);
        CityPlan.lay(onto, WALL, this.along - this.size.wide(), this.behind, this.size.high(), middle, this.behind, top, this.along, this.behind, this.size.high());
        CityPlan.lay(onto, roof.shade(), middle, from, top, middle, to, top, this.along + EAVES, to, low, this.along + EAVES, from, low);
    }

    /** The window in its other gable, where its ridge lies along the wall. */
    Shape sideWindow() {
        double middle = this.behind + this.size.deep() / 2;
        return CityPlan.east(this.along, middle - 0.035, middle + 0.035, this.sill(), this.sill() + PANE);
    }

    /** The window in the gable toward the gate's side. */
    Shape window() {
        double middle = this.along - this.size.wide() / 2;
        return CityPlan.west(this.behind, middle - 0.035, middle + 0.035, this.sill(), this.sill() + PANE);
    }

    /** How high a window begins, so that the roof that stands out over the gable leaves all of it to be seen. */
    private double sill() {
        return this.size.high() + this.size.rise() - UNDER_RIDGE - PANE;
    }

    private void walls(LaidPieces onto) {
        onto.lay(CityPlan.west(this.behind, this.along - this.size.wide(), this.along, 0, this.size.high()), WALL);
        onto.lay(CityPlan.east(this.along, this.behind, this.behind + this.size.deep(), 0, this.size.high()), WALL_SHADE);
    }
}
