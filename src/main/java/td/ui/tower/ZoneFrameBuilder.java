package td.ui.tower;

import td.tower.Tower;
import td.tower.TowerVisitor;
import td.tower.aerie.AerieTower;
import td.tower.beacon.BeaconTower;
import td.tower.burst.BurstTower;
import td.tower.mortar.MortarTower;
import td.tower.obelisk.ObeliskTower;
import td.tower.obelisk.StoneLook;
import td.tower.scorcher.ScorcherTower;
import td.tower.sniper.SniperTower;
import td.ui.render.PlacedDraw;
import td.ui.render.ZoneDetailDraw;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneGroundPieceDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;
import td.zone.Zone;
import td.zone.ZoneRoster;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Describes the zones on the board as one patch per kind, and every Obelisk field as one patch per stone: a field is a
 * tower's range, not a zone, but it lies on the ground as one. Zones of one kind never stack in play, so a patch has
 * one even fill and one outline; what stands on a disc (a mine's casing, a flare's spark, flames, shards) is a scene
 * draw of its own at its foot, so it stands among what stands there.
 */
public final class ZoneFrameBuilder {

    /** The last share of a zone's life, over which it shrinks away: a fade would stack where it overlaps its kind. */
    private static final float ENDING_SHARE = 0.25f;

    private static final TowerVisitor<Optional<Field>> FIELD = new TowerVisitor<>() {
        public Optional<Field> visitSniperTower(Tower tower, SniperTower sniper) {
            return Optional.empty();
        }

        public Optional<Field> visitBurstTower(Tower tower, BurstTower burst) {
            return Optional.empty();
        }

        public Optional<Field> visitObeliskTower(Tower tower, ObeliskTower obelisk) {
            return Optional.of(new Field(fieldLookFor(obelisk.stoneLook()), tower.getX(), tower.getY(),
                    tower.getRangeReal()));
        }

        public Optional<Field> visitBeaconTower(Tower tower, BeaconTower beacon) {
            return Optional.empty();
        }

        public Optional<Field> visitMortarTower(Tower tower, MortarTower mortar) {
            return Optional.empty();
        }

        public Optional<Field> visitAerieTower(Tower tower, AerieTower aerie) {
            return Optional.empty();
        }

        public Optional<Field> visitScorcherTower(Tower tower, ScorcherTower scorcher) {
            return Optional.empty();
        }
    };

    private ZoneFrameBuilder() {
    }

    public static List<ZonePatchDraw> build(ZoneRoster roster, List<Tower> towers, double animationSeconds) {
        Map<ZoneLook, List<ZoneDraw>> discsByLook = new EnumMap<>(ZoneLook.class);
        for (Zone zone : roster.zones()) {
            discsByLook.computeIfAbsent(lookFor(zone), look -> new ArrayList<>()).add(discOf(zone, animationSeconds));
        }
        for (Tower tower : towers) {
            tower.accept(FIELD).ifPresent(field -> discsByLook.computeIfAbsent(field.look(), look -> new ArrayList<>())
                    .add(new ZoneDraw(field.x(), field.y(), field.radius(), 1f, (float) animationSeconds)));
        }
        return discsByLook.entrySet().stream()
                .map(entry -> new ZonePatchDraw(entry.getKey(), List.copyOf(entry.getValue()),
                        ZoneOutlineTracer.trace(entry.getValue())))
                .toList();
    }

    /** Adds to {@code placed} what stands on the discs of {@code zones}, each at its foot, so it is painted among what stands there. */
    public static void placeStanding(List<ZonePatchDraw> zones, int scale, List<PlacedDraw> placed) {
        for (ZonePatchDraw patch : zones) {
            for (ZoneDraw zone : patch.discs()) {
                if (ZoneDetails.stands(patch.look())) {
                    placed.add(PlacedDraw.of(new ZoneDetailDraw(patch.look(), zone), zone.centerY()));
                }
                int count = GroundArt.pieces(patch.look(), zone, scale);
                for (int i = 0; i < count; i++) {
                    ZoneGroundPieceDraw piece = new ZoneGroundPieceDraw(patch.look(), zone, i, count);
                    placed.add(PlacedDraw.of(piece, (float) GroundArt.pieceAt(piece)[1]));
                }
            }
        }
    }

    private static ZoneDraw discOf(Zone zone, double animationSeconds) {
        float fade = Math.min(1f, zone.lifeLeft() / ENDING_SHARE);
        return new ZoneDraw((float) zone.x(), (float) zone.y(), zone.radius() * fade, fade, (float) animationSeconds);
    }

    /** The ground an Obelisk's field lies on: each stone its own patch. */
    static ZoneLook fieldLookFor(StoneLook look) {
        return switch (look) {
            case PLAIN -> ZoneLook.FIELD;
            case BURDEN -> ZoneLook.FIELD_BURDEN;
            case GRAVITY -> ZoneLook.FIELD_GRAVITY;
            case UMBRA -> ZoneLook.FIELD_UMBRA;
        };
    }

    private static ZoneLook lookFor(Zone zone) {
        return switch (zone.kind()) {
            case BURNING_GROUND -> ZoneLook.BURNING;
            case TAR -> ZoneLook.TAR;
            case FROST_GROUND -> ZoneLook.FROST;
            case FALLOUT -> ZoneLook.FALLOUT;
            case FLARE -> ZoneLook.FLARE;
            case HEALING_GROUND -> ZoneLook.HEALING;
            case HASTE_GROUND -> ZoneLook.HASTE;
            case WARD_MINE -> ZoneLook.WARD;
            case BLINDING_FIELD -> ZoneLook.BLINDING;
        };
    }

    private record Field(ZoneLook look, float x, float y, float radius) {
    }
}
