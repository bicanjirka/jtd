package td.ui.board;

import td.ui.render.AimDraw;
import td.ui.render.AimGroundDraw;
import td.ui.render.AimSignDraw;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.Stroke;

/**
 * Paints what the spell in the player's hand would reach, flat on the ground: a rim in the spell's own colour at its
 * strongest, the exact edge a white hairline on it, the inside left clear enough that the enemies in it are seen. Where a
 * cast would land nothing, the same outlines are broken and red, as a blocked placement is.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AimPainter {

    private AimPainter() {
    }

    static void paint(Graphics2D g2, AimDraw aim, int scale) {
        switch (aim) {
            case AimGroundDraw ground -> paintGround(g2, ground, new AimInk(ground.spell(), ground.valid(), scale));
            case AimSignDraw sign -> AimSignArt.paint(g2, sign, scale);
        }
    }

    private static void paintGround(Graphics2D g2, AimGroundDraw draw, AimInk ink) {
        Stroke kept = g2.getStroke();
        double flow = draw.flow();
        for (AimDraw.Ground mark : draw.marks()) {
            switch (mark) {
                case AimDraw.Reach reach -> AimReachArt.paintReach(g2, reach.circle(), ink);
                case AimDraw.Search search -> AimReachArt.paintSearch(g2, search.circle(), ink);
                case AimDraw.Footlight light -> AimReachArt.paintFootlight(g2, light.circle(), ink);
                case AimDraw.Footing footing -> AimReachArt.paintFooting(g2, footing.circle(), ink);
                case AimDraw.Strike strike -> AimWayArt.paintStrike(g2, strike, ink, flow);
                case AimDraw.Flight flight -> AimWayArt.paintFlight(g2, flight, ink, flow);
                case AimDraw.Shot shot -> AimWayArt.paintShot(g2, shot, ink, flow);
                // Where an enemy must be is right however wrong the enemy aimed at is.
                case AimDraw.Trail trail -> AimTrailArt.paintTrail(g2, trail,
                        trail.role() == AimDraw.TrailRole.PREY ? ink.landing() : ink, flow);
            }
        }
        g2.setStroke(kept);
    }
}
