package td.ui;

import td.ui.render.TowerLook;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneGroundPieceDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The table of zone looks: one row per {@link ZoneLook}, checked complete when this class loads. */
final class ZoneLooks {

    private static final int ZONE_FILL_ALPHA = 80;
    /** An Obelisk's field is fainter than a zone: it lies under every fight it holds. */
    private static final int FIELD_FILL_ALPHA = 41;
    private static final Map<ZoneLook, Row> ROWS = checkedComplete(rows());

    private ZoneLooks() {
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
     * One look: its colour, how opaque its kept fill is, the payload ground painted in place of that fill, what lies
     * or stands on each disc and whether it stands, and the pieces standing on a payload ground.
     */
    record Row(Color color, int fillAlpha, Optional<PayloadGround> payload, DiscDetail detail, boolean stands,
               GroundPieces pieces) {

        private static Row of(Color color, int fillAlpha) {
            return new Row(color, fillAlpha, Optional.empty(), DiscDetail.NONE, false, GroundPieces.NONE);
        }

        private Row withPayload(PayloadGround ground, GroundPieces standing) {
            return new Row(this.color, this.fillAlpha, Optional.of(ground), this.detail, this.stands, standing);
        }

        /** What lies on each disc, painted with its patch. */
        private Row withLying(DiscDetail lying) {
            return new Row(this.color, this.fillAlpha, this.payload, lying, false, this.pieces);
        }

        /** What stands on each disc, painted among the enemies and towers by where it stands. */
        private Row withStanding(DiscDetail standing) {
            return new Row(this.color, this.fillAlpha, this.payload, standing, true, this.pieces);
        }
    }

    static Row of(ZoneLook look) {
        return ROWS.get(look);
    }

    static Color color(ZoneLook look) {
        return of(look).color();
    }

    /** Whether something stands on each disc of a patch of {@code look}, painted among the enemies by where it stands. */
    static boolean stands(ZoneLook look) {
        return of(look).stands();
    }

    private static Map<ZoneLook, Row> checkedComplete(Map<ZoneLook, Row> rows) {
        Set<ZoneLook> missing = EnumSet.allOf(ZoneLook.class);
        missing.removeAll(rows.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Zone looks without a row: " + missing);
        }
        return rows;
    }

    private static Map<ZoneLook, Row> rows() {
        Map<ZoneLook, Row> rows = new EnumMap<>(ZoneLook.class);
        rows.put(ZoneLook.BURNING, Row.of(new Color(239, 132, 73), ZONE_FILL_ALPHA)
                .withPayload(GroundArt::burning, GroundArt.FLAME_PIECES));
        rows.put(ZoneLook.TAR, Row.of(new Color(98, 82, 116), ZONE_FILL_ALPHA)
                .withPayload(GroundArt::tar, GroundPieces.NONE));
        rows.put(ZoneLook.FROST, Row.of(new Color(170, 225, 255), ZONE_FILL_ALPHA)
                .withPayload(GroundArt::frost, GroundArt.SHARD_PIECES));
        rows.put(ZoneLook.FALLOUT, Row.of(new Color(162, 215, 106), ZONE_FILL_ALPHA).withLying(ZonePainter::paintFallout));
        rows.put(ZoneLook.FLARE, Row.of(new Color(255, 240, 190), ZONE_FILL_ALPHA).withStanding(ZonePainter::paintSpark));
        rows.put(ZoneLook.HEALING, Row.of(new Color(114, 215, 133), ZONE_FILL_ALPHA));
        rows.put(ZoneLook.HASTE, Row.of(new Color(130, 240, 180), ZONE_FILL_ALPHA));
        rows.put(ZoneLook.WARD, Row.of(new Color(120, 190, 255), ZONE_FILL_ALPHA).withStanding(ZonePainter::paintMine));
        rows.put(ZoneLook.BLINDING, Row.of(new Color(176, 111, 204), ZONE_FILL_ALPHA));
        rows.put(ZoneLook.FIELD, Row.of(TowerLooks.color(TowerLook.PULSE), FIELD_FILL_ALPHA));
        // A Burden field reads heavier than the others.
        rows.put(ZoneLook.FIELD_BURDEN, Row.of(new Color(0x7a6a52), 2 * FIELD_FILL_ALPHA));
        rows.put(ZoneLook.FIELD_GRAVITY, Row.of(new Color(0x4d6fb8), FIELD_FILL_ALPHA)
                .withLying(ZonePainter::paintGravityWell));
        rows.put(ZoneLook.FIELD_UMBRA, Row.of(new Color(0x5a4f8a), FIELD_FILL_ALPHA));
        return rows;
    }
}
