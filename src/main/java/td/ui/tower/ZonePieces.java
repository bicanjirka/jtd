package td.ui.tower;

import td.ui.render.EffectLook;
import td.ui.render.StandingMotif;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;
import td.ui.render.ZoneStandingDraw;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What stands on the discs of a zone patch, placed where it stands this frame: a few pieces scattered over each disc,
 * as many as its area holds within a cap, none where an earlier disc of the patch already covers the place, so
 * overlapping zones never pile up their pieces; and the zone's own object at the centre of each disc. One row per
 * {@link ZoneLook}, checked complete when this class loads. Knows nothing of painting.
 */
final class ZonePieces {

    /** A disc holds one piece for about this many square cells of its area, between the bounds below. */
    private static final double SQUARE_CELLS_A_PIECE = 0.9;
    private static final int FEWEST = 2;
    private static final int MOST = 7;
    /** The turn between one piece and the next round a disc's middle: the golden angle, so none line up. */
    private static final double TURN = 2.4;
    /** How far a piece's size wanders round its row's, either way. */
    private static final float SIZE_SPREAD = 0.2f;
    /** How far a wind streak runs across, and how far a drawn-in mote starts and ends, in shares of the radius. */
    private static final float RUN_SHARE = 0.8f;
    private static final float INWARD_FROM = 0.95f;
    private static final float INWARD_TO = 0.15f;
    private static final float INWARD_TURN = 2.5f;
    /** What sets a look's second scattered piece in other places than its first. */
    private static final int KIND_SEED = 31;

    private static final Map<ZoneLook, Row> ROWS = checkedComplete(rows());
    private static final Map<ZoneLook, Map<StandingMotif, Piece>> BY_MOTIF = byMotif();

    private ZonePieces() {
    }

    /** How a piece moves, read from its phase when it is painted; where a moving piece stands is already its place. */
    enum Motion {
        STILL,
        /** It flickers through its poses. */
        FLICKER,
        /** It swells, then pops. */
        SWELL,
        /** It rises off the ground and fades. */
        RISE,
        /** It brightens and dims. */
        TWINKLE,
        /** It runs across the disc, one below another, fading in and out. */
        RUN,
        /** It spirals in toward the middle. */
        INWARD,
        /** It glows up and down slowly. */
        PULSE
    }

    /**
     * One kind of piece: its motif in step {@code toneStep} of {@code tone}'s ramp, {@code sizeCells} as the motif
     * measures it, how it moves, and how strongly it shows at its fullest.
     */
    record Piece(StandingMotif motif, EffectLook tone, int toneStep, float sizeCells, Moving moving, float strength) {

        private static Piece of(StandingMotif motif, EffectLook tone, float sizeCells, Moving moving) {
            return new Piece(motif, tone, 0, sizeCells, moving, 1f);
        }

        private Piece faint(float share) {
            return new Piece(this.motif, this.tone, this.toneStep, this.sizeCells, this.moving, share);
        }

        private Piece deeper(int steps) {
            return new Piece(this.motif, this.tone, this.toneStep + steps, this.sizeCells, this.moving, this.strength);
        }

        Motion motion() {
            return this.moving.motion();
        }
    }

    /** A piece scattered over each disc, out to {@code spread} of its radius, at most {@code most} a disc whatever its area. */
    record Scattered(Piece piece, float spread, int most) {
    }

    /** How a piece moves and how many times a second, and how high it stands or rises, in cells. */
    record Moving(Motion motion, float cyclesPerSecond, float liftCells) {

        private static Moving still() {
            return new Moving(Motion.STILL, 0f, 0f);
        }
    }

    /**
     * One look: the pieces scattered over each disc, and the pieces standing at each disc's centre, which belong to the
     * zone itself.
     */
    record Row(List<Scattered> scattered, List<Piece> centre) {

        private static Row none() {
            return new Row(List.of(), List.of());
        }

        private static Row scattered(Piece piece, float spread, int most) {
            return new Row(List.of(new Scattered(piece, spread, most)), List.of());
        }

        private static Row centred(Piece... pieces) {
            return new Row(List.of(), List.of(pieces));
        }
    }

    /** Everything standing on {@code patch}'s discs this frame, in the discs' order; {@code scale} is a cell. */
    static List<ZoneStandingDraw> on(ZonePatchDraw patch, int scale) {
        Row row = ROWS.get(patch.look());
        List<ZoneStandingDraw> standing = new ArrayList<>();
        List<ZoneDraw> discs = patch.discs();
        for (int i = 0; i < discs.size(); i++) {
            ZoneDraw disc = discs.get(i);
            for (Piece piece : row.centre()) {
                standing.add(new ZoneStandingDraw(patch.look(), piece.motif(), disc.centerX(), disc.centerY(),
                        piece.sizeCells(), 0, disc.fade(), phaseOf(piece, disc, 0)));
            }
            for (int kind = 0; kind < row.scattered().size(); kind++) {
                scatter(patch.look(), row.scattered().get(kind), kind, discs, i, scale, standing);
            }
        }
        return standing;
    }

    /** How many pieces a disc's area holds: one a {@link #SQUARE_CELLS_A_PIECE}, within its bounds. */
    static int capOf(ZoneDraw disc, int scale) {
        double cells = disc.radius() / scale;
        return Math.clamp((int) (Math.PI * cells * cells / SQUARE_CELLS_A_PIECE), FEWEST, MOST);
    }

    /** The piece of {@code look} drawn as {@code motif}. */
    static Piece pieceOf(ZoneLook look, StandingMotif motif) {
        Piece piece = BY_MOTIF.get(look).get(motif);
        if (piece == null) {
            throw new IllegalArgumentException("No " + motif + " stands on " + look);
        }
        return piece;
    }

    /** Each look's pieces by motif: no two pieces of a look share one, so a draw's motif names its piece. */
    private static Map<ZoneLook, Map<StandingMotif, Piece>> byMotif() {
        Map<ZoneLook, Map<StandingMotif, Piece>> byMotif = new EnumMap<>(ZoneLook.class);
        ROWS.forEach((look, row) -> {
            Map<StandingMotif, Piece> pieces = new EnumMap<>(StandingMotif.class);
            row.scattered().forEach(scattered -> pieces.put(scattered.piece().motif(), scattered.piece()));
            row.centre().forEach(piece -> pieces.put(piece.motif(), piece));
            byMotif.put(look, pieces);
        });
        return byMotif;
    }

    /** Scatters a look's {@code kind}-th scattered piece over disc {@code index}, each kind in places of its own. */
    private static void scatter(ZoneLook look, Scattered scattered, int kind, List<ZoneDraw> discs, int index, int scale,
            List<ZoneStandingDraw> standing) {
        Piece piece = scattered.piece();
        ZoneDraw disc = discs.get(index);
        int count = Math.min(scattered.most(), capOf(disc, scale));
        int seed = seedOf(disc) + kind * KIND_SEED;
        for (int k = 0; k < count; k++) {
            float phase = phaseOf(piece, disc, k);
            double x;
            double y;
            if (piece.motion() == Motion.RUN) {
                x = disc.centerX() + (phase - 0.5f) * RUN_SHARE * disc.radius();
                y = disc.centerY() + (2 * (k + 0.5) / count - 1) * scattered.spread() * disc.radius();
            } else {
                double angle = k * TURN + hash(seed, k) * Math.TAU;
                double out = disc.radius() * scattered.spread() * Math.sqrt((k + 0.5) / count);
                if (piece.motion() == Motion.INWARD) {
                    out = disc.radius() * scattered.spread() * (INWARD_FROM - (INWARD_FROM - INWARD_TO) * phase);
                    angle += phase * INWARD_TURN;
                }
                x = disc.centerX() + Math.cos(angle) * out;
                y = disc.centerY() + Math.sin(angle) * out;
            }
            if (!coveredEarlier(discs, index, x, y)) {
                float size = piece.sizeCells() * (1f + SIZE_SPREAD * (2f * (float) hash(seed, k + MOST) - 1f));
                standing.add(new ZoneStandingDraw(look, piece.motif(), (float) x, (float) y, size, k, disc.fade(), phase));
            }
        }
    }

    /** Whether an earlier disc of the patch covers {@code x, y}: a piece there would stand twice over one ground. */
    private static boolean coveredEarlier(List<ZoneDraw> discs, int index, double x, double y) {
        for (int earlier = 0; earlier < index; earlier++) {
            ZoneDraw disc = discs.get(earlier);
            if (Math.hypot(x - disc.centerX(), y - disc.centerY()) < disc.radius()) {
                return true;
            }
        }
        return false;
    }

    /** Where piece {@code k} of a disc is in its motion, each piece out of step with the others. */
    private static float phaseOf(Piece piece, ZoneDraw disc, int k) {
        double cycles = disc.phase() * piece.moving().cyclesPerSecond() + hash(seedOf(disc), k + 2 * MOST);
        return (float) (cycles - Math.floor(cycles));
    }

    /** A disc's own seed: the same while it lies in one place, so its pieces keep their places. */
    private static int seedOf(ZoneDraw disc) {
        return Math.round(disc.centerX() * 7 + disc.centerY() * 13);
    }

    /** A number in 0..1 that looks random but is the same for the same seed and index. */
    private static double hash(int seed, int index) {
        double x = Math.sin(seed * 12.9898 + index * 78.233) * 43758.5453;
        return x - Math.floor(x);
    }

    private static Map<ZoneLook, Row> checkedComplete(Map<ZoneLook, Row> rows) {
        Set<ZoneLook> missing = EnumSet.allOf(ZoneLook.class);
        missing.removeAll(rows.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Zone looks without a pieces row: " + missing);
        }
        return rows;
    }

    private static Map<ZoneLook, Row> rows() {
        Map<ZoneLook, Row> rows = new EnumMap<>(ZoneLook.class);
        rows.put(ZoneLook.BURNING, Row.scattered(
                Piece.of(StandingMotif.FIRE, EffectLook.NAPALM, 0.5f, new Moving(Motion.FLICKER, 1.3f, 0f)), 0.72f, MOST));
        rows.put(ZoneLook.TAR, Row.scattered(
                Piece.of(StandingMotif.CHIP, EffectLook.TAR, 0.15f, new Moving(Motion.SWELL, 0.4f, 0f)), 0.55f, 1));
        rows.put(ZoneLook.FROST, new Row(List.of(
                new Scattered(Piece.of(StandingMotif.SHARD, EffectLook.FROST, 0.38f, Moving.still()).deeper(7), 0.62f, 5),
                new Scattered(Piece.of(StandingMotif.PUFF, EffectLook.FROST, 0.13f, new Moving(Motion.PULSE, 0.12f, 0f))
                        .faint(0.6f), 0.5f, 2)), List.of()));
        rows.put(ZoneLook.FALLOUT, Row.scattered(
                Piece.of(StandingMotif.BEAD, EffectLook.FALLOUT_MOTE, 0.04f, new Moving(Motion.RISE, 0.25f, 0.7f)), 0.8f, MOST));
        rows.put(ZoneLook.FLARE, new Row(
                List.of(new Scattered(
                        Piece.of(StandingMotif.BEAD, EffectLook.FLARE, 0.03f, new Moving(Motion.TWINKLE, 0.5f, 0.3f)), 0.7f, 3)),
                List.of(Piece.of(StandingMotif.FLASH, EffectLook.FLARE, 0.16f, new Moving(Motion.PULSE, 0.4f, 0.25f)))));
        rows.put(ZoneLook.HEALING, Row.scattered(
                Piece.of(StandingMotif.TONGUE, EffectLook.HEALING_LIGHT, 0.34f, new Moving(Motion.RISE, 0.35f, 0.45f)), 0.7f, 6));
        rows.put(ZoneLook.HARDENING, new Row(List.of(
                new Scattered(Piece.of(StandingMotif.TONGUE, EffectLook.HEALING_LIGHT, 0.3f, new Moving(Motion.RISE, 0.3f, 0.45f)),
                        0.7f, 4),
                new Scattered(Piece.of(StandingMotif.CHIP, EffectLook.STONE, 0.08f, Moving.still()), 0.6f, 3)), List.of()));
        rows.put(ZoneLook.RAIN, Row.scattered(
                Piece.of(StandingMotif.BEAD, EffectLook.WARD_RUNE, 0.03f, new Moving(Motion.TWINKLE, 0.7f, 0.5f)), 0.8f, MOST));
        rows.put(ZoneLook.HASTE, Row.scattered(
                Piece.of(StandingMotif.SLIVER, EffectLook.HASTE_WIND, 0.55f, new Moving(Motion.RUN, 0.8f, 0f)).faint(0.7f),
                0.64f, 4));
        rows.put(ZoneLook.WARD, Row.centred(
                Piece.of(StandingMotif.CHIP, EffectLook.RUNE_STONE, 0.17f, Moving.still()),
                Piece.of(StandingMotif.BEAD, EffectLook.WARD_RUNE, 0.05f, new Moving(Motion.PULSE, 0.25f, 0.2f))));
        rows.put(ZoneLook.PARCEL, Row.centred(
                Piece.of(StandingMotif.CHIP, EffectLook.STONE, 0.15f, Moving.still()),
                Piece.of(StandingMotif.BEAD, EffectLook.HASTE_WIND, 0.05f, new Moving(Motion.PULSE, 0.35f, 0.2f))));
        rows.put(ZoneLook.BLINDING, Row.scattered(
                Piece.of(StandingMotif.FLASH, EffectLook.BLINDING_GLINT, 0.13f, new Moving(Motion.TWINKLE, 0.35f, 0.25f)), 0.78f, 4));
        rows.put(ZoneLook.JAMMING, Row.scattered(
                Piece.of(StandingMotif.SHARD, EffectLook.BLINDING_GLINT, 0.2f, new Moving(Motion.PULSE, 0.3f, 0.2f)),
                0.72f, 3));
        rows.put(ZoneLook.FIELD, Row.none());
        rows.put(ZoneLook.FIELD_BURDEN, Row.scattered(
                Piece.of(StandingMotif.CHIP, EffectLook.STONE, 0.07f, Moving.still()), 0.6f, 3));
        rows.put(ZoneLook.FIELD_GRAVITY, Row.scattered(
                Piece.of(StandingMotif.BEAD, EffectLook.GRAVITY_MOTE, 0.03f, new Moving(Motion.INWARD, 0.3f, 0.05f)), 1f, 6));
        rows.put(ZoneLook.FIELD_UMBRA, Row.none());
        return rows;
    }
}
