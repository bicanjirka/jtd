package td.ui.hud;

import td.path.PathColor;
import td.ui.board.GroundMarkPainter;
import td.ui.paint.KeptPictures;
import td.ui.render.PathMarkerBrightness;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PathMarkerShape;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.util.List;

/** Tells a lane's enemies by its colour: a chevron drawn like the board's path markers. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LaneChevron {

    private final GroundMarkPainter marks = new GroundMarkPainter();
    private final KeptPictures pictures = new KeptPictures();

    /** Centred on ({@code x}, {@code y}). */
    void paint(Graphics2D g2, PathColor color, float x, float y, float size) {
        PathMarkerDraw chevron = new PathMarkerDraw(PathMarkerShape.CHEVRON, PathMarkerBrightness.MOVING, color, x, y, 0.0,
                size, 1f, false);
        this.pictures.paint(() -> this.marks.paintPathMarkers(g2, List.of(chevron)));
    }
}
