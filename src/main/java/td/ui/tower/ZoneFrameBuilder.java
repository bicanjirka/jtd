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
import td.ui.paint.MomentLength;
import td.ui.render.FlatPiece;
import td.ui.render.PlacedDraw;
import td.ui.render.TowerSpriteDraw;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;
import td.ui.render.ZoneStandingDraw;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZoneRoster;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Describes the zones on the board as patches, one per cluster of touching discs of a kind, and every Obelisk field
 * likewise per stone: a field is a tower's range, not a zone, but it lies on the ground as one. Zones of one kind never
 * stack in play, so a patch has one even fill and one outline, and a change to one disc redraws only its own cluster's
 * kept picture. What stands on a disc (a rune stone, a flare, flames, shards) is a scene draw of its own at its foot,
 * so it stands among what stands there. Ground that burns in plates is {@link ScorchFrameBuilder}'s.
 */
public final class ZoneFrameBuilder {

    /** The last share of a zone's life, over which what stands on it dies down. */
    private static final float ENDING_SHARE = 0.25f;
    private static final Set<ZoneKind> PAYLOAD_GROUNDS = EnumSet.of(ZoneKind.BURNING_GROUND, ZoneKind.TAR, ZoneKind.FROST_GROUND);
    /** How long after a Mortar's ground is laid the blast that leaves it has run out over it. */
    private static final int HIDDEN_TICKS = 6;
    /** From when and for how long what stands on a payload's ground grows, as the blast over it dies down. */
    private static final int GROWS_AFTER_TICKS = 8;
    private static final float GROWS_FOR_TICKS = 12f;
    /** For how long what stands on a ground an enemy left grows. */
    private static final float LEFT_GROWS_FOR_TICKS = MomentLength.QUICK.ticks();

    /** How far from a tower's middle the pieces of a field that works on towers keep, in cells. */
    private static final float TOWER_CLEAR_CELLS = 0.85f;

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

    public static List<ZonePatchDraw> build(GameWorld world, int gameTime, double interpolationAlpha, double animationSeconds) {
        ZoneStir stir = new ZoneStir(world.enemies().getEnemies(), world.towers().all(), gameTime, interpolationAlpha);
        Map<ZoneLook, List<ZoneDraw>> discsByLook = new EnumMap<>(ZoneLook.class);
        for (Zone zone : world.zones().zones()) {
            if (zone.heat().isPresent() || hiddenByItsBlast(zone)) {
                continue;
            }
            discsByLook.computeIfAbsent(lookFor(zone), _ -> new ArrayList<>()).add(discOf(zone, stir, interpolationAlpha, animationSeconds));
        }
        for (Tower tower : world.towers().all()) {
            Optional<Field> shown = tower.accept(FIELD);
            if (shown.isPresent()) {
                Field field = shown.get();
                discsByLook.computeIfAbsent(field.look(), _ -> new ArrayList<>())
                        .add(new ZoneDraw(field.x(), field.y(), field.radius(), 1f, (float) animationSeconds, 0f));
            }
        }
        List<ZonePatchDraw> patches = new ArrayList<>();
        for (Map.Entry<ZoneLook, List<ZoneDraw>> discs : discsByLook.entrySet()) {
            for (List<ZoneDraw> cluster : ZoneOutlineTracer.clusters(discs.getValue())) {
                patches.add(new ZonePatchDraw(discs.getKey(), List.copyOf(cluster)));
            }
        }
        return List.copyOf(patches);
    }

    /**
     * Adds to {@code placed} what stands on the discs of {@code zones}, each at its foot, so it is painted among what stands
     * there. None stands at the foot of one of {@code towers}, where it would pass for a part of it or of its shot.
     */
    public static void placeStanding(List<ZonePatchDraw> zones, List<TowerSpriteDraw> towers, int scale, List<PlacedDraw> placed) {
        for (ZonePatchDraw patch : zones) {
            boolean underTowers = patch.look() == ZoneLook.BLINDING || patch.look() == ZoneLook.JAMMING;
            for (ZoneStandingDraw standing : ZonePieces.on(patch, scale)) {
                if (!underTowers || !standsAtTower(standing, towers, scale)) {
                    placed.add(PlacedDraw.of(standing, standing.y() - behindBy(standing) * scale));
                }
            }
        }
    }

    private static boolean standsAtTower(ZoneStandingDraw standing, List<TowerSpriteDraw> towers, int scale) {
        for (TowerSpriteDraw tower : towers) {
            if (Math.hypot(standing.x() - tower.centerX(), standing.y() - tower.centerY()) < TOWER_CLEAR_CELLS * scale) {
                return true;
            }
        }
        return false;
    }

    /** How far behind its foot a piece is painted, in cells: a whirlwind wholly behind whoever runs through it, or it would hide them. */
    private static float behindBy(ZoneStandingDraw standing) {
        return standing.piece() == FlatPiece.WIND ? standing.sizeCells() : 0f;
    }

    /** Whether {@code x, y} lies on burning ground, from the tick it is laid. */
    static boolean burningAt(ZoneRoster roster, double x, double y) {
        for (Zone zone : roster.zones()) {
            if (zone.kind() == ZoneKind.BURNING_GROUND && zone.covers(x, y)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A zone's disc as drawn: its whole reach for as long as it works, which is to its end, so the ground shown is the
     * ground that pulses. Its end is told by what stands on it dying down, or the marks round it.
     */
    private static ZoneDraw discOf(Zone zone, ZoneStir stir, double interpolationAlpha, double animationSeconds) {
        float fade = Math.min(grownShare(zone, (float) (zone.ageTicks() + interpolationAlpha)), zone.lifeLeft() / ENDING_SHARE);
        return new ZoneDraw((float) zone.x(), (float) zone.y(), zone.radius(), fade, (float) animationSeconds, stir.of(zone));
    }

    /** How far what stands on {@code zone}, {@code age} ticks old, has come up: a mine's as it arms. */
    private static float grownShare(Zone zone, float age) {
        return switch (zone.kind()) {
            case BURNING_GROUND, TAR, FROST_GROUND -> Math.clamp((age - GROWS_AFTER_TICKS) / GROWS_FOR_TICKS, 0f, 1f);
            case HEALING_GROUND, HARDENING_GROUND, HASTE_GROUND, RAIN, BLINDING_FIELD, JAMMING_FIELD ->
                    Math.min(1f, age / LEFT_GROWS_FOR_TICKS);
            case WARD_MINE, PARCEL -> zone.armedShare();
            case FALLOUT, FLARE -> 1f;
        };
    }

    /** Whether {@code zone} would still lie round the blast that leaves it, which shows its ground until then. */
    private static boolean hiddenByItsBlast(Zone zone) {
        return (zone.kind() == ZoneKind.FALLOUT || PAYLOAD_GROUNDS.contains(zone.kind())) && zone.ageTicks() < HIDDEN_TICKS;
    }

    /** The ground an Obelisk's field lies on: each stone its own patch. */
    static ZoneLook fieldLookFor(StoneLook look) {
        return switch (look) {
            case PLAIN -> ZoneLook.FIELD;
            case STILLNESS -> ZoneLook.FIELD_STILLNESS;
            case AGES -> ZoneLook.FIELD_AGES;
            case SHADOW -> ZoneLook.FIELD_SHADOW;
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
            case HARDENING_GROUND -> ZoneLook.HARDENING;
            case RAIN -> ZoneLook.RAIN;
            case PARCEL -> ZoneLook.PARCEL;
            case JAMMING_FIELD -> ZoneLook.JAMMING;
        };
    }

    private record Field(ZoneLook look, float x, float y, float radius) {
    }
}
