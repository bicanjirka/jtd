package td.ui.tower;

import td.ui.paint.SceneLight;
import td.ui.paint.ZoneLooks;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneGroundPieceDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;

import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * What is painted on a zone beyond its fill: one row per {@link ZoneLook}, checked complete when this class loads. A
 * look's colour is its {@link ZoneLooks} row.
 */
final class ZoneDetails {

    private static final Map<ZoneLook, Row> ROWS = checkedComplete(rows());

    private ZoneDetails() {
    }


    /** A payload's own ground, painted in place of the kept translucent fill, given its discs and outline as paths. */
    @FunctionalInterface
    interface PayloadGround {
        void paint(Graphics2D g2, ZonePatchDraw patch, Path2D ground, Path2D edge, int unit);
    }

    /** What lies or stands on one disc of a patch. */
    @FunctionalInterface
    interface DiscDetail {
        DiscDetail NONE = (g2, zone, light) -> {
        };

        void paint(Graphics2D g2, ZoneDraw zone, SceneLight light);
    }

    /** The pieces that stand on each disc of a payload ground, each painted among the enemies by where it stands. */
    interface GroundPieces {
        GroundPieces NONE = new GroundPieces() {
            @Override
            public int count(ZoneDraw zone, int unit) {
                return 0;
            }

            @Override
            public double[] at(ZoneGroundPieceDraw piece) {
                return new double[] {piece.zone().centerX(), piece.zone().centerY()};
            }

            @Override
            public void paint(Graphics2D g2, ZoneGroundPieceDraw piece, int unit) {
                // No pieces, so none is ever painted.
            }
        };

        /** How many stand on {@code zone}, {@code unit} pixels to a cell. */
        int count(ZoneDraw zone, int unit);

        /** Where a piece stands: its foot on the ground. */
        double[] at(ZoneGroundPieceDraw piece);

        void paint(Graphics2D g2, ZoneGroundPieceDraw piece, int unit);
    }


    /**
     * One look: the payload ground painted in place of its kept fill, what lies or stands on each disc and whether it
     * stands, and the pieces standing on a payload ground.
     */
    record Row(Optional<PayloadGround> payload, DiscDetail detail, boolean stands, GroundPieces pieces) {

        private static Row plain() {
            return new Row(Optional.empty(), DiscDetail.NONE, false, GroundPieces.NONE);
        }

        private static Row payload(PayloadGround ground, GroundPieces standing) {
            return new Row(Optional.of(ground), DiscDetail.NONE, false, standing);
        }

        /** What lies on each disc, painted with its patch. */
        private static Row lying(DiscDetail lying) {
            return new Row(Optional.empty(), lying, false, GroundPieces.NONE);
        }

        /** What stands on each disc, painted among the enemies and towers by where it stands. */
        private static Row standing(DiscDetail standing) {
            return new Row(Optional.empty(), standing, true, GroundPieces.NONE);
        }
    }

    static Row of(ZoneLook look) {
        return ROWS.get(look);
    }

    /** Whether something stands on each disc of a patch of {@code look}, painted among the enemies by where it stands. */
    static boolean stands(ZoneLook look) {
        return of(look).stands();
    }

    private static Map<ZoneLook, Row> checkedComplete(Map<ZoneLook, Row> rows) {
        Set<ZoneLook> missing = EnumSet.allOf(ZoneLook.class);
        missing.removeAll(rows.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Zone looks without a detail row: " + missing);
        }
        return rows;
    }

    private static Map<ZoneLook, Row> rows() {
        Map<ZoneLook, Row> rows = new EnumMap<>(ZoneLook.class);
        rows.put(ZoneLook.BURNING, Row.payload(GroundArt::burning, GroundArt.FLAME_PIECES));
        rows.put(ZoneLook.TAR, Row.payload(GroundArt::tar, GroundPieces.NONE));
        rows.put(ZoneLook.FROST, Row.payload(GroundArt::frost, GroundArt.SHARD_PIECES));
        rows.put(ZoneLook.FALLOUT, Row.lying(ZonePainter::paintFallout));
        rows.put(ZoneLook.FLARE, Row.standing(ZonePainter::paintSpark));
        rows.put(ZoneLook.HEALING, Row.plain());
        rows.put(ZoneLook.HASTE, Row.plain());
        rows.put(ZoneLook.WARD, Row.standing(ZonePainter::paintMine));
        rows.put(ZoneLook.BLINDING, Row.plain());
        rows.put(ZoneLook.FIELD, Row.plain());
        rows.put(ZoneLook.FIELD_BURDEN, Row.plain());
        rows.put(ZoneLook.FIELD_GRAVITY, Row.lying(ZonePainter::paintGravityWell));
        rows.put(ZoneLook.FIELD_UMBRA, Row.plain());
        return rows;
    }
}
