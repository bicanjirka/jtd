package td.ui.being;

import td.ui.paint.SceneLight;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Keeps the pictures of painted beings. A being is many fills, so each pose of it is painted once per size, zoom,
 * facing, coat and light and kept; placing a kept picture costs far less than filling its masses again. Equal beings
 * share one art and so one set of pictures.
 *
 * <p>Within a paint, painting pictures not kept yet may take only so long. Past that a missing picture is answered by
 * the nearest facing of it that is kept, so a crowd seen for the first time costs a few frames a little each, not one
 * frame a lot; a picture that only lies over a being waits a frame; a being nothing answers for is painted anyway.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class BeingPictures {

    private static final float DEVICE_STEPS_PER_UNIT = 16f;
    private static final float SCALE_STEPS_PER_PIXEL = 4f;
    private static final long FIRST_SIGHT_NANOS = 2_000_000L;
    /** Past this many kept outlines the one used least lately is dropped. */
    private static final int OUTLINE_BUDGET = 4096;
    /** Past this many wanted pictures the one wanted first is forgotten: what was wanted lately matters more. */
    private static final int WANTED_BUDGET = 1024;
    /**
     * A kept outline is a polygon this close to its curves, its corners at least {@link #OUTLINE_STEP} apart, in board
     * pixels: a rim stroked round a being every frame costs its corners, and finer than this it looks no different.
     */
    private static final double OUTLINE_FLATNESS = 0.2;
    private static final double OUTLINE_STEP = 0.5;

    private final Map<Being, Integer> artIds = new ConcurrentHashMap<>();
    private final Map<Integer, Being> arts = new ConcurrentHashMap<>();
    private final AtomicInteger nextArt = new AtomicInteger();
    /** Guarded by itself. */
    private final PictureShelf shelf;
    /** The kept outlines, the one used least lately first; guarded by itself. */
    private final Map<OutlineKey, Shape> outlines = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<OutlineKey, Shape> eldest) {
            return this.size() > OUTLINE_BUDGET;
        }
    };
    /** Pictures to paint when a frame has time to spare, with their seeds, the first wanted first. */
    private final SequencedMap<PictureKey, Long> wanted = new LinkedHashMap<>(64, 0.75f, false) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<PictureKey, Long> eldest) {
            return this.size() > WANTED_BUDGET;
        }
    };
    /** Whether a paint is under way, so its first sights are limited; outside one every picture is painted at once. */
    private boolean painting;
    private long allowanceNanos;
    private long spentNanos;
    /** The zoom of the last picture placed, in steps: what wanted pictures are painted at. */
    private int lastDeviceSteps = Math.round(DEVICE_STEPS_PER_UNIT);

    public BeingPictures(long pixelBudget) {
        this.shelf = new PictureShelf(pixelBudget);
    }

    private record OutlineKey(int art, int scaleSteps, int facing, int facings) {
    }

    /** A body radius of {@code scale} board pixels in the steps a picture is kept at. */
    public static int scaleSteps(float scale) {
        return Math.max(1, Math.round(scale * SCALE_STEPS_PER_PIXEL));
    }

    /** The body radius, in board pixels, a picture kept at {@code scaleSteps} is painted at. */
    public static float keptScale(int scaleSteps) {
        return scaleSteps / SCALE_STEPS_PER_PIXEL;
    }

    /** The one id of {@code being}, shared by equal beings. Any thread. */
    public int art(Being being) {
        return this.artIds.computeIfAbsent(being, drawn -> {
            int id = this.nextArt.getAndIncrement();
            this.arts.put(id, drawn);
            return id;
        });
    }

    /** The being of {@code art}. Any thread. */
    public Being being(int art) {
        return this.arts.get(art);
    }

    /** Opens a paint: from now until {@link #warm} the pictures it paints anew may take only so long. */
    public void beginPaint() {
        this.beginPaint(FIRST_SIGHT_NANOS);
    }

    void beginPaint(long allowance) {
        this.painting = true;
        this.allowanceNanos = allowance;
        this.spentNanos = 0;
    }

    /**
     * Places the kept picture of {@code art} as {@code at} says, {@code alpha} opaque, painting it first when it is not
     * kept and the paint has room for it.
     */
    public void paint(Graphics2D g2, int art, Placement at, Coat coat, SceneLight light, float alpha) {
        AffineTransform board = g2.getTransform();
        boolean plain = plain(board);
        float device = keptDevice(board, plain);
        PictureKey key = PictureKey.of(art, at, coat, light, Math.round(device * DEVICE_STEPS_PER_UNIT));
        this.lastDeviceSteps = key.deviceSteps();
        this.picture(key, device, at.seed()).ifPresent(picture -> place(g2, picture, at, plain, alpha));
    }

    /**
     * Notes a picture worth having before it is first shown (another heading of a head on the board, a tier about to
     * open), to be painted when a frame has time to spare.
     */
    public void want(int art, Placement at, Coat coat, SceneLight light) {
        this.wanted.put(PictureKey.of(art, at, coat, light, this.lastDeviceSteps), at.seed());
    }

    /** After the scene: spends up to {@code nanosLeft} painting wanted pictures, the first wanted first; ends the paint. */
    public void warm(long nanosLeft) {
        this.painting = false;
        long until = System.nanoTime() + nanosLeft;
        while (!this.wanted.isEmpty() && System.nanoTime() < until) {
            Map.Entry<PictureKey, Long> next = this.wanted.pollFirstEntry();
            PictureKey key = next.getKey();
            boolean kept;
            synchronized (this.shelf) {
                kept = this.shelf.shown(key).isPresent();
            }
            if (!kept) {
                this.drawn(key, key.deviceSteps() / DEVICE_STEPS_PER_UNIT, next.getValue());
            }
        }
    }

    /**
     * The outline of {@code art} at a body radius of {@code scaleSteps} and turned to {@code facing} of {@code facings},
     * as a kept polygon in board pixels round its ground centre. Any thread.
     */
    public Shape outline(int art, int scaleSteps, int facing, int facings, long seed) {
        OutlineKey key = new OutlineKey(art, scaleSteps, facing, facings);
        Shape outline;
        synchronized (this.outlines) {
            outline = this.outlines.get(key);
        }
        if (outline == null) {
            // One contour, not its parts: what strokes it rims the outside only, and it is merged once, not every frame.
            outline = traced(BeingPainter.contour(this.arts.get(art), facingRadians(facing, facings),
                    keptScale(scaleSteps), seed));
            synchronized (this.outlines) {
                this.outlines.putIfAbsent(key, outline);
            }
        }
        return outline;
    }

    private Optional<Picture> picture(PictureKey key, float device, long seed) {
        Optional<Picture> kept;
        synchronized (this.shelf) {
            kept = this.shelf.shown(key);
        }
        return kept.or(() -> this.unkept(key, device, seed));
    }

    /** A picture not kept: painted now while the paint has room, else the nearest kept facing, else as its coat allows. */
    private Optional<Picture> unkept(PictureKey key, float device, long seed) {
        if (this.painting && this.spentNanos >= this.allowanceNanos) {
            Optional<Picture> near;
            synchronized (this.shelf) {
                near = this.shelf.nearestFacing(key);
            }
            if (near.isPresent() || mayWait(key.coat())) {
                return near;
            }
        }
        return Optional.of(this.drawn(key, device, seed));
    }

    /** Whether a picture in {@code coat} may be left out of a frame: what lies over a being may, the being may not. */
    private static boolean mayWait(Coat coat) {
        return switch (coat) {
            case Skin _ -> false;
            case Halo _, Rimmed _, Heat _, Lit _ -> true;
        };
    }

    private Picture drawn(PictureKey key, float device, long seed) {
        long start = System.nanoTime();
        Picture drawn = PicturePainter.painted(this.arts.get(key.art()), key, device, seed);
        if (this.painting) {
            this.spentNanos += System.nanoTime() - start;
        }
        synchronized (this.shelf) {
            this.shelf.keep(key, drawn);
        }
        return drawn;
    }

    /** {@code contour} as a polygon of corners no closer than {@link #OUTLINE_STEP}. */
    private static Shape traced(Area contour) {
        PathIterator path = contour.getPathIterator(null, OUTLINE_FLATNESS);
        Path2D.Float traced = new Path2D.Float(path.getWindingRule());
        float[] point = new float[6];
        float lastX = 0f;
        float lastY = 0f;
        for (; !path.isDone(); path.next()) {
            switch (path.currentSegment(point)) {
                case PathIterator.SEG_MOVETO -> traced.moveTo(point[0], point[1]);
                case PathIterator.SEG_LINETO -> {
                    if (Math.hypot(point[0] - lastX, point[1] - lastY) < OUTLINE_STEP) {
                        continue;
                    }
                    traced.lineTo(point[0], point[1]);
                }
                default -> {
                    traced.closePath();
                    continue;
                }
            }
            lastX = point[0];
            lastY = point[1];
        }
        return traced;
    }

    static double facingRadians(int facing, int facings) {
        return facing * 2 * Math.PI / facings;
    }

    /** Whether the board's transform is a plain zoom and shift, so a kept picture can be placed pixel for pixel. */
    private static boolean plain(AffineTransform board) {
        return board.getShearX() == 0 && board.getShearY() == 0 && board.getScaleX() > 0
                && Math.abs(board.getScaleX() - board.getScaleY()) < 1e-6;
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
            if (at.isSquashed()) {
                g2.translate(deviceX, deviceY);
                g2.scale(at.scaleX(), at.scaleY());
                g2.drawImage(picture.image(), -picture.centreX(), -picture.centreY(), null);
            } else {
                g2.drawImage(picture.image(), (int) deviceX - picture.centreX(), (int) deviceY - picture.centreY(), null);
            }
        } else if (at.isSquashed()) {
            g2.translate(x, y);
            g2.scale(at.scaleX(), at.scaleY());
            g2.drawImage(picture.image(), -picture.centreX(), -picture.centreY(), null);
        } else {
            g2.drawImage(picture.image(), Math.round(x) - picture.centreX(), Math.round(y) - picture.centreY(), null);
        }
        g2.setTransform(board);
        g2.setComposite(composite);
    }
}
