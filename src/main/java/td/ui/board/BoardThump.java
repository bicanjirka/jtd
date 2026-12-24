package td.ui.board;

import td.ui.render.RenderFrame;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/**
 * The board thrown out of its place by what struck it. It moves by whole device pixels, since kept pictures land on those
 * and what is filled live does not: moved by less, the two would shiver against each other.
 */
final class BoardThump {

    private BoardThump() {
    }

    /** Runs {@code painting}, which paints all of {@code frame}, as far off its place as the frame's thump says. */
    static void paint(Graphics2D g2, RenderFrame frame, Runnable painting) {
        AffineTransform board = g2.getTransform();
        long thrown = Math.round(frame.thump() * board.getScaleY());
        if (thrown == 0) {
            painting.run();
            return;
        }
        // The strip it bares at the edge takes the floor's colour.
        g2.setColor(new Color(frame.ground().floorRgb()));
        int bared = (int) Math.ceil(Math.abs(frame.thump())) + 1;
        g2.fillRect(0, thrown > 0 ? 0 : frame.maxY() - bared, frame.maxX(), bared);
        AffineTransform moved = AffineTransform.getTranslateInstance(0, thrown);
        moved.concatenate(board);
        g2.setTransform(moved);
        painting.run();
        g2.setTransform(board);
    }
}
