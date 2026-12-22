package td.ui.being;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.ui.paint.BodyPicturesTally;
import td.ui.paint.FirstSightAllowance;
import td.ui.paint.KeptPictures;
import td.ui.paint.Picture;
import td.ui.paint.PictureShelf;
import td.ui.paint.SceneLight;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedSet;
import java.util.function.Supplier;

/**
 * Keeps the pictures of painted beings. A being is many fills, so each pose of it is painted once per size, zoom,
 * facing, coat and light and kept; placing a kept picture costs far less than filling its masses again. Equal beings
 * share one art and so one set of pictures.
 *
 * <p>Within a paint, painting pictures not kept yet may take only so long, and a picture expected to take longer than
 * what is left waits. A waiting picture is answered by the likest that is kept, a neighbouring pose or facing of it, so a
 * crowd seen for the first time costs a few frames a little each, not one frame a lot; a coated body by its plain picture;
 * a picture that only lies over a being waits a frame; a being nothing answers for is painted anyway.
 *
 * <p>Coated pictures are kept apart from plain ones, so a crowd in coats never pushes the plain bodies out.
 *
 * <p>Each is a part of one painter's {@link KeptPictures} and draws from its allowance; like them, it is used only on
 * the thread that paints with them.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class BeingPictures {

    private static final Logger LOG = LoggerFactory.getLogger(BeingPictures.class);
    private static final float DEVICE_STEPS_PER_UNIT = 16f;
    private static final float SCALE_STEPS_PER_PIXEL = 4f;
    /**
     * More arts than this means a look hands a new being for what it draws alike, one built from a value that changes
     * every frame, so its pictures are never found again. Past it every id is forgotten and none is given again: the
     * pictures of the old ones are never asked for, so they age out of their shelves.
     */
    private static final int ARTS_EXPECTED = 32_768;
    /**
     * Past this many kept outlines the one used least lately is dropped. More than a crowd of every enemy asks for: an
     * outline is dear to trace and small to keep, and what is kept by it is made again with it.
     */
    private static final int OUTLINE_BUDGET = 16_384;
    /** Past this many wanted pictures the one wanted first is forgotten: what was wanted lately matters more. */
    private static final int WANTED_BUDGET = 1024;
    /** A coat refused this many times is painted late, whatever else the paints were spent on. */
    private static final int MOST_REFUSALS = 4;
    /** Past this many refused coats the one refused first is forgotten: it is no longer asked for. */
    private static final int REFUSED_BUDGET = 256;

    private static final int[] NOTHING_LIKE_IT = {};

    /** Each art's id; asked by the art, never walked. */
    private final Map<Art, Integer> artIds = new HashMap<>();
    /** Each art at its id less {@link #firstId}. */
    private final List<Art> arts = new ArrayList<>();
    private final FirstSightAllowance allowance;
    /** The plain pictures, a being's skin or its ghost. */
    private final PictureShelf<PictureKey> bodies;
    /** The pictures with a coat over or on the being. */
    private final PictureShelf<PictureKey> coats;
    /** The kept outlines, the one used least lately first. */
    private final Map<OutlineKey, Shape> outlines = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<OutlineKey, Shape> eldest) {
            return this.size() > OUTLINE_BUDGET;
        }
    };
    /** Pictures to paint when a frame has time to spare, the first wanted first. */
    private final SequencedSet<PictureKey> wanted = new LinkedHashSet<>();
    /** How often each coat that waits was refused, the one refused first first. */
    private final Map<PictureKey, Integer> refusals = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<PictureKey, Integer> eldest) {
            return this.size() > REFUSED_BUDGET;
        }
    };
    private final Pace bodyPace = new Pace();
    private final Pace coatPace = new Pace();
    private final Pace outlinePace = new Pace();
    /** The zoom of the last picture placed, in steps: what wanted pictures are painted at. */
    private int lastDeviceSteps = Math.round(DEVICE_STEPS_PER_UNIT);
    /** The id of the first art kept since the ids were last forgotten. */
    private int firstId;
    private int idsForgotten;
    private long standIns;

    BeingPictures(long pixelBudget, long coatPixelBudget, FirstSightAllowance allowance) {
        this.allowance = allowance;
        this.bodies = PictureShelf.ofPixels(pixelBudget);
        this.coats = PictureShelf.ofPixels(coatPixelBudget);
    }

    /**
     * New pictures of beings within {@code pixelBudget} pixels, and those in coats within {@code coatPixelBudget}, kept in
     * {@code kept}: they draw from its allowance, and paint what is wanted in the time its paints of the board leave.
     */
    public static BeingPictures keptIn(KeptPictures kept, long pixelBudget, long coatPixelBudget) {
        BeingPictures pictures = new BeingPictures(pixelBudget, coatPixelBudget, kept.allowance());
        kept.warmWith(pictures::warm);
        return pictures;
    }

    /** A being and the seed its uneven paint comes from: what one set of pictures shows; and how far the being reaches. */
    private record Art(Being being, long seed, double reach) {

        static Art of(Being being, long seed) {
            return new Art(being, seed, being.extent().reach());
        }
    }

    private record OutlineKey(int art, int scaleSteps, int facing, int facings) {

        static OutlineKey of(PictureKey key) {
            return new OutlineKey(key.art(), key.scaleSteps(), key.facing(), key.facings());
        }
    }

    /** What the last first sight of one kind took per pixel of its area: what the next is expected to take. */
    private static final class Pace {

        private double nanosPerPixel;

        long expected(double area) {
            return Math.round(this.nanosPerPixel * area);
        }

        void took(long nanos, double area) {
            this.nanosPerPixel = nanos / area;
        }
    }

    /** A body radius of {@code scale} board pixels in the steps a picture is kept at. */
    public static int scaleSteps(float scale) {
        return Math.max(1, Math.round(scale * SCALE_STEPS_PER_PIXEL));
    }

    /** The body radius, in board pixels, a picture kept at {@code scaleSteps} is painted at. */
    public static float keptScale(int scaleSteps) {
        return scaleSteps / SCALE_STEPS_PER_PIXEL;
    }

    /**
     * The one id of {@code being} painted from {@code seed}, shared by equal beings painted from the same seed while
     * {@link #idsForgotten} stays.
     */
    public int art(Being being, long seed) {
        Art art = Art.of(being, seed);
        Integer known = this.artIds.get(art);
        if (known != null) {
            return known;
        }
        if (this.arts.size() == ARTS_EXPECTED) {
            this.forgetIds();
        }
        int id = this.firstId + this.arts.size();
        this.arts.add(art);
        this.artIds.put(art, id);
        return id;
    }

    /**
     * How many times every id given so far was forgotten: a caller keeping ids drops them all when this moves, since an
     * id given before is never valid again.
     */
    public int idsForgotten() {
        return this.idsForgotten;
    }

    private void forgetIds() {
        LOG.warn("Over {} beings kept as pictures: a look hands a new being for what it draws alike", ARTS_EXPECTED);
        this.firstId += this.arts.size();
        this.arts.clear();
        this.artIds.clear();
        this.wanted.clear();
        this.refusals.clear();
        this.idsForgotten++;
    }

    /** The being of {@code art}. */
    public Being being(int art) {
        return this.artAt(art).being();
    }

    private Art artAt(int id) {
        return this.arts.get(id - this.firstId);
    }

    /**
     * Places the kept picture of {@code art} as {@code at} says, {@code alpha} opaque, painting it first when it is not
     * kept and the paint has room for it.
     */
    public void paint(Graphics2D g2, int art, Placement at, Coat coat, SceneLight light, float alpha) {
        this.paint(g2, art, at, coat, light, alpha, NOTHING_LIKE_IT);
    }

    /**
     * As {@link #paint(Graphics2D, int, Placement, Coat, SceneLight, float)}, and while the picture waits a kept one of
     * {@code likest} may answer for it: other arts like this one, the likest first, such as the nearest poses of a stride.
     * A waiting picture asks for each of them in every paint, so they are a few.
     */
    public void paint(Graphics2D g2, int art, Placement at, Coat coat, SceneLight light, float alpha, int[] likest) {
        AffineTransform board = g2.getTransform();
        boolean plain = KeptPictures.plain(board);
        float device = keptDevice(board, plain);
        PictureKey key = this.asked(art, at, coat, light, device);
        this.kept(key).or(() -> this.unkept(key, device, likest)).ifPresent(picture -> place(g2, picture, at, plain, alpha));
    }

    /**
     * Places the picture of {@code art} as {@link #paint(Graphics2D, int, Placement, Coat, SceneLight, float)} does if it is
     * kept, and says whether it was: what a caller asks first where finding the arts like this one takes work.
     */
    public boolean paintKept(Graphics2D g2, int art, Placement at, Coat coat, SceneLight light, float alpha) {
        AffineTransform board = g2.getTransform();
        boolean plain = KeptPictures.plain(board);
        Optional<Picture> kept = this.kept(this.asked(art, at, coat, light, keptDevice(board, plain)));
        kept.ifPresent(picture -> place(g2, picture, at, plain, alpha));
        return kept.isPresent();
    }

    /** The key of a picture asked for at a zoom of {@code device}, which wanted pictures are painted at from now. */
    private PictureKey asked(int art, Placement at, Coat coat, SceneLight light, float device) {
        this.lastDeviceSteps = Math.round(device * DEVICE_STEPS_PER_UNIT);
        return PictureKey.of(art, at, coat, light, this.lastDeviceSteps);
    }

    /**
     * Notes a picture worth having before it is first shown (another heading of a head on the board, a tier about to
     * open), to be painted when a frame has time to spare.
     */
    public void want(int art, Placement at, Coat coat, SceneLight light) {
        this.wanted.add(PictureKey.of(art, at, coat, light, this.lastDeviceSteps));
        if (this.wanted.size() > WANTED_BUDGET) {
            this.wanted.removeFirst();
        }
    }

    /** After a paint of the board: paints wanted pictures, the first wanted first, until {@code until} on the nano clock. */
    private void warm(long until) {
        while (!this.wanted.isEmpty() && System.nanoTime() < until) {
            PictureKey key = this.wanted.removeFirst();
            if (this.kept(key).isEmpty()) {
                this.drawn(key, key.deviceSteps() / DEVICE_STEPS_PER_UNIT);
            }
        }
    }

    /**
     * The outline of {@code art} at a body radius of {@code scaleSteps} and turned to {@code facing} of {@code facings},
     * as a kept polygon in board pixels round its ground centre.
     */
    public Shape outline(int art, int scaleSteps, int facing, int facings) {
        return this.outline(new OutlineKey(art, scaleSteps, facing, facings));
    }

    private Shape outline(OutlineKey key) {
        Shape kept = this.outlines.get(key);
        return kept == null ? this.traced(key) : kept;
    }

    /** Traces and keeps the outline of {@code key}: a first sight of its own. */
    private Shape traced(OutlineKey key) {
        long start = System.nanoTime();
        Art art = this.artAt(key.art());
        Shape outline = OutlineTracer.outline(art.being(), facingRadians(key.facing(), key.facings()), keptScale(key.scaleSteps()),
                art.seed());
        long took = System.nanoTime() - start;
        this.allowance.spend(took);
        this.outlinePace.took(took, this.area(key));
        this.outlines.put(key, outline);
        return outline;
    }

    /**
     * A picture not kept: painted now if the paint can afford it, else the nearest kept one of it and {@code likest}, else
     * what its coat allows. The nearest is looked for only once the paint can't afford it.
     */
    private Optional<Picture> unkept(PictureKey key, float device, int[] likest) {
        if (this.affordable(key, device, false)) {
            return Optional.of(this.drawn(key, device));
        }
        Optional<Picture> near = this.nearest(key, likest);
        // A coat nothing stands in for would go and come again as its being steps, so it doesn't wait its turn either.
        boolean late = near.isEmpty() || this.refusals.getOrDefault(key, 0) >= MOST_REFUSALS;
        if (late && this.affordable(key, device, true)) {
            return Optional.of(this.drawn(key, device));
        }
        if (key.coat() != Skin.SOLID) {
            this.refusals.merge(key, 1, Integer::sum);
        }
        return near.map(this::stoodIn).or(() -> this.waiting(key, device, likest));
    }

    /** Whether the paint can afford the picture of {@code key} and all it is made from, which is kept after a yes. */
    private boolean affordable(PictureKey key, float device, boolean late) {
        return this.madeReady(key, device, late) && this.affords(this.paceOf(key.coat()).expected(this.area(key, device)), late);
    }

    /**
     * Whether all that the picture of {@code key} is made from is kept. What is not is painted now where the paint can
     * afford it: a body, its outline and its coat may come in three paints, none of them long.
     */
    private boolean madeReady(PictureKey key, float device, boolean late) {
        PictureKey plain = key.coated(Skin.SOLID);
        if (liesOnBody(key.coat()) && this.kept(plain).isEmpty()) {
            if (!this.affords(this.bodyPace.expected(this.area(plain, device)), late)) {
                return false;
            }
            this.drawn(plain, device);
        }
        OutlineKey outline = OutlineKey.of(key);
        if (key.coat() != Skin.SOLID && !this.outlines.containsKey(outline)) {
            if (!this.affords(this.outlinePace.expected(this.area(outline)), late)) {
                return false;
            }
            this.traced(outline);
        }
        return true;
    }

    /** Whether the paint may take {@code nanos} more; for what comes {@code late}, also a little past what it was given. */
    private boolean affords(long nanos, boolean late) {
        return this.allowance.affords(nanos) || late && this.allowance.affordsLate();
    }

    /** Whether the picture of a being in {@code coat} holds the being's own. */
    private static boolean liesOnBody(Coat coat) {
        return switch (coat) {
            case Heat _ -> true;
            case Skin _, Halo _, Rimmed _, Edged _, Lit _, Flat _ -> false;
        };
    }

    /**
     * What stands in for a picture that waits and has none like it kept: nothing for what lies over a being; for a body in a
     * coat its plain picture; else the picture itself, painted anyway, since a being never vanishes for a frame.
     */
    private Optional<Picture> waiting(PictureKey key, float device, int[] likest) {
        return switch (key.coat()) {
            case Halo _, Rimmed _, Edged _, Lit _, Flat _ -> Optional.empty();
            case Skin _ -> Optional.of(this.drawn(key, device));
            case Heat _ -> {
                PictureKey plain = key.coated(Skin.SOLID);
                yield this.kept(plain).or(() -> this.nearest(plain, likest)).map(this::stoodIn)
                        .or(() -> Optional.of(this.drawn(key, device)));
            }
        };
    }

    /** {@code picture}, counted as standing in for one not kept yet. */
    private Picture stoodIn(Picture picture) {
        this.standIns++;
        return picture;
    }

    /** What these pictures hold, against their budgets, and how often a stand-in answered for one not kept yet. */
    public BodyPicturesTally tally() {
        return new BodyPicturesTally(this.bodies.tally(), this.coats.tally(), this.standIns, this.arts.size(), this.outlines.size());
    }

    private Optional<Picture> kept(PictureKey key) {
        return this.shelfOf(key.coat()).shown(key);
    }

    /**
     * The kept picture most like {@code key}'s: one of {@code likest} turned as it is, else its own art turned another way,
     * else one of {@code likest} turned another way, since painting a body anyway costs far more than looking for one.
     */
    private Optional<Picture> nearest(PictureKey key, int[] likest) {
        PictureShelf<PictureKey> shelf = this.shelfOf(key.coat());
        for (int art : likest) {
            Optional<Picture> near = shelf.shown(key.showing(art));
            if (near.isPresent()) {
                return near;
            }
        }
        Optional<Picture> turned = this.nearestFacing(key);
        for (int i = 0; turned.isEmpty() && i < likest.length; i++) {
            turned = this.nearestFacing(key.showing(likest[i]));
        }
        return turned;
    }

    /** The kept picture of {@code key}'s art turned the fewest steps from its facing, now the one shown most lately. */
    private Optional<Picture> nearestFacing(PictureKey key) {
        PictureShelf<PictureKey> shelf = this.shelfOf(key.coat());
        for (int away = 1; away <= key.facings() / 2; away++) {
            PictureKey back = key.turnedTo(key.facing() - away);
            Optional<Picture> near = shelf.shown(key.turnedTo(key.facing() + away)).or(() -> shelf.shown(back));
            if (near.isPresent()) {
                return near;
            }
        }
        return Optional.empty();
    }

    private PictureShelf<PictureKey> shelfOf(Coat coat) {
        return switch (coat) {
            case Skin _ -> this.bodies;
            case Halo _, Edged _, Rimmed _, Heat _, Lit _, Flat _ -> this.coats;
        };
    }

    /** Paints and keeps the picture of {@code key}, its coat over what is kept of the plain being, painted first if it isn't. */
    private Picture drawn(PictureKey key, float device) {
        float scale = keptScale(key.scaleSteps());
        return switch (key.coat()) {
            case Skin.SOLID -> {
                Art art = this.artAt(key.art());
                yield this.timed(key, device, () -> PicturePainter.body(art.being(), key, device, art.seed()));
            }
            case Skin.GHOST -> {
                Shape outline = this.outline(OutlineKey.of(key));
                yield this.timed(key, device, () -> PicturePainter.ghost(outline, scale, device));
            }
            case Halo halo -> {
                Shape outline = this.outline(OutlineKey.of(key));
                yield this.timed(key, device, () -> PicturePainter.halo(outline, halo, scale, device));
            }
            case Edged edged -> {
                Shape outline = this.outline(OutlineKey.of(key));
                yield this.timed(key, device, () -> PicturePainter.edged(outline, edged, scale, device));
            }
            case Lit lit -> {
                Shape outline = this.outline(OutlineKey.of(key));
                yield this.timed(key, device, () -> PicturePainter.lit(outline, lit, scale, device));
            }
            case Flat flat -> {
                Shape outline = this.outline(OutlineKey.of(key));
                yield this.timed(key, device, () -> PicturePainter.flat(outline, new Color(flat.rgb()), device));
            }
            case Heat heat -> {
                Shape outline = this.outline(OutlineKey.of(key));
                Picture body = this.bodyOf(key, device);
                yield this.timed(key, device, () -> PicturePainter.heat(body, outline, heat, device));
            }
            case Rimmed rimmed -> {
                Shape outline = this.outline(OutlineKey.of(key));
                yield this.timed(key, device, () -> PicturePainter.rimmed(outline, rimmed, device));
            }
        };
    }

    /** The plain picture {@code key}'s coat lies on: a first sight of its own when it is not kept. */
    private Picture bodyOf(PictureKey key, float device) {
        PictureKey plain = key.coated(Skin.SOLID);
        return this.kept(plain).orElseGet(() -> this.drawn(plain, device));
    }

    private Pace paceOf(Coat coat) {
        return coat == Skin.SOLID ? this.bodyPace : this.coatPace;
    }

    /**
     * Keeps what {@code painting} paints as the picture of {@code key}, counting what it took against the paint's
     * allowance, and per pixel of its area as what the next is expected to take.
     */
    private Picture timed(PictureKey key, float device, Supplier<Picture> painting) {
        long start = System.nanoTime();
        Picture drawn = painting.get();
        long took = System.nanoTime() - start;
        this.allowance.spend(took);
        this.paceOf(key.coat()).took(took, this.area(key, device));
        this.refusals.remove(key);
        this.shelfOf(key.coat()).keep(key, drawn);
        return drawn;
    }

    /**
     * The device pixels a picture of {@code key} is expected to cover before it is painted: the square round all its
     * being reaches, whichever way it faces, and its coat.
     */
    private double area(PictureKey key, float device) {
        double side = 2 * (this.artAt(key.art()).reach() + key.coat().reach()) * keptScale(key.scaleSteps())
                * device + 1;
        return side * side;
    }

    /** The square of board pixels round all that the being of {@code key} reaches, whichever way it faces. */
    private double area(OutlineKey key) {
        double side = 2 * this.artAt(key.art()).reach() * keptScale(key.scaleSteps()) + 1;
        return side * side;
    }

    static double facingRadians(int facing, int facings) {
        return facing * 2 * Math.PI / facings;
    }

    /** The zoom a kept picture is drawn at for this board, in steps. */
    private static float keptDevice(AffineTransform board, boolean plain) {
        float device = plain ? Math.round((float) board.getScaleX() * DEVICE_STEPS_PER_UNIT) / DEVICE_STEPS_PER_UNIT : 1f;
        return Math.max(device, 1f / DEVICE_STEPS_PER_UNIT);
    }

    private static void place(Graphics2D g2, Picture picture, Placement at, boolean plain, float alpha) {
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(alpha, 0f, 1f)));
        }
        float x = at.x() + at.slideX();
        float y = at.y() + at.slideY();
        AffineTransform board = g2.getTransform();
        if (plain) {
            // Device pixel for device pixel, so the picture stays as sharp as the shapes it was drawn from.
            long deviceX = Math.round(board.getTranslateX() + board.getScaleX() * x);
            long deviceY = Math.round(board.getTranslateY() + board.getScaleY() * y);
            g2.setTransform(new AffineTransform());
            if (at.isWarped()) {
                g2.translate(deviceX, deviceY);
                g2.rotate(at.turn());
                g2.scale(at.scaleX(), at.scaleY());
                g2.drawImage(picture.image(), -picture.centreX(), -picture.centreY(), null);
            } else {
                g2.drawImage(picture.image(), (int) deviceX - picture.centreX(), (int) deviceY - picture.centreY(), null);
            }
        } else if (at.isWarped()) {
            g2.translate(x, y);
            g2.rotate(at.turn());
            g2.scale(at.scaleX(), at.scaleY());
            g2.drawImage(picture.image(), -picture.centreX(), -picture.centreY(), null);
        } else {
            g2.drawImage(picture.image(), Math.round(x) - picture.centreX(), Math.round(y) - picture.centreY(), null);
        }
        g2.setTransform(board);
        g2.setComposite(composite);
    }
}
