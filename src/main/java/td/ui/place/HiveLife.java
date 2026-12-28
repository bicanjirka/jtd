package td.ui.place;

import td.board.Landmark;
import td.ui.render.PlaceDraw;

import java.awt.Graphics2D;

/** What lives on the hive's place between waves, on the side that lives and on the one that does not. */
interface HiveLife {

    /** Paints what of it is on the ground, at the moment {@code place} describes; {@code g} draws in cells. */
    void paintGround(Graphics2D g, PlaceDraw place);

    /** Paints what of it is behind {@code at}, which stands, before that is painted. */
    void paintBehind(Graphics2D g, Landmark at, PlaceDraw place);

    /** Paints what of it is on {@code at} or before it, after that is painted. */
    void paintOn(Graphics2D g, Landmark at, PlaceDraw place);
}
