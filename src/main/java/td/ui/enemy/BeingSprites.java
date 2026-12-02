package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Keeps the pictures of the painted beings. A being is many fills, so each pose of it is drawn once per size, zoom,
 * facing and light and kept: its stride in a few poses chosen by the distance walked, a cast's wind-up in a few steps,
 * its death in a few more. Poses a design draws alike (a rank that adds nothing, a stride of something that never
 * steps) share one picture. A hidden being is a second picture, its ghost: its silhouette in one pale tone.
 */
final class BeingSprites {

    /** A being turns in this many steps; between two of them it shows the nearer. */
    static final int FACINGS = 32;
    /** One stride is this many poses. */
    static final int GAIT_POSES = 6;
    /** A cast's wind-up shows in this many steps past none. */
    static final int CAST_STEPS = 3;
    /** A death shows in this many steps before it is gone. */
    static final int DEATH_STEPS = 4;
    /** One stride covers this many body radii walked. */
    private static final float STRIDE_RADII = 2.4f;
    private static final float SCALE_STEPS_PER_PIXEL = 4f;
    /**
     * Past this many kept pixels the pictures shown least lately are dropped, one at a time: dropping them all at once
     * would draw every body on the board again in one frame.
     */
    private static final long PIXEL_BUDGET = 12_000_000L;
    /** Past this many kept outlines the one used least lately is dropped. */
    private static final int OUTLINE_BUDGET = 4096;
    /**
     * A kept outline is a polygon this close to its curves, its corners at least {@link #OUTLINE_STEP} apart, in board
     * pixels: a rim stroked round a being every frame costs its corners, and finer than this it looks no different.
     */
    private static final double OUTLINE_FLATNESS = 0.2;
    private static final double OUTLINE_STEP = 0.5;
    private static final int PADDING = 2;
    private static final float HALO_STEPS_PER_RADIUS = 8f;
    /** A halo's soft layers, widest first: each its share of the halo's reach and its opacity. */
    private static final float[][] HALO_LAYERS = {{1f, 0.2f}, {0.65f, 0.4f}, {0.38f, 0.82f}};
    private static final int GHOST_FILL_ALPHA = 90;
    private static final float GHOST_RIM_SHARE = 0.1f;

    private static final Map<Pose, Integer> ARTS_BY_POSE = new ConcurrentHashMap<>();
    private static final Map<Being, Integer> ART_IDS = new ConcurrentHashMap<>();
    private static final Map<Integer, Being> ARTS = new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT_ART = new AtomicInteger();
    /** The kept pictures, the one shown least lately first; guarded by itself. */
    private static final Map<Key, EnemySprites.Sprite> PICTURES = new LinkedHashMap<>(256, 0.75f, true);
    /** The kept outlines, the one used least lately first; guarded by itself. */
    private static final Map<Outline, Shape> OUTLINES = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Outline, Shape> eldest) {
            return this.size() > OUTLINE_BUDGET;
        }
    };
    /** The kept skeletons, keyed as the outlines are, the one used least lately first; guarded by itself. */
    private static final Map<Outline, Shape> SKELETONS = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Outline, Shape> eldest) {
            return this.size() > OUTLINE_BUDGET;
        }
    };
    private static final AtomicLong KEPT_PIXELS = new AtomicLong();

    private BeingSprites() {
    }

    /** One pose of one look's being: its rank, and its stride, cast and death steps packed into one number. */
    private record Pose(EnemyLook look, RankLook rank, int steps) {
    }

    /** A picture's size: the body's size and the zoom, each in steps. */
    private record Size(int scaleSteps, int deviceSteps) {
    }

    private record Key(int art, Size size, int facing, Coat coat, SceneLight light) {

        static Key of(int art, Size size, int facing, Coat coat, SceneLight light) {
            return new Key(art, size, facing, coat, light);
        }
    }

    /** What a picture shows of its being. */
    private sealed interface Coat permits Skin, Halo {

        /** How far past the being's outline the picture reaches, in body radii. */
        float reach();
    }

    /** The being itself, solid or as its ghost. */
    private enum Skin implements Coat {
        SOLID, GHOST;

        @Override
        public float reach() {
            return 0f;
        }
    }

    /** A soft glow of colour {@code rgb} round the being's outline, reaching {@code reachSteps} out from it. */
    private record Halo(int rgb, int reachSteps) implements Coat {

        @Override
        public float reach() {
            return this.reachSteps / HALO_STEPS_PER_RADIUS;
        }
    }

    private record Outline(int art, int scaleSteps, int facing) {
    }

    /** The live {@code body} as {@code design} draws it, ghosted by its cloak. */
    static void paint(Graphics2D g2, EnemyBodyDraw body, BeingDesign design, SceneLight light) {
        int art = art(design, body.look(), body.rank(), gaitStep(body) + GAIT_POSES * castStep(body));
        paintArt(g2, body, art, light, 1f - body.cloakProgress(), 1f);
    }

    /** {@code body} {@code gone} of the way through dying (0 to 1), fading as it goes. */
    static void paintDeath(Graphics2D g2, EnemyBodyDraw body, BeingDesign design, SceneLight light, float gone) {
        int step = Math.clamp((int) (gone * DEATH_STEPS) + 1, 1, DEATH_STEPS);
        int art = art(design, body.look(), body.rank(), GAIT_POSES * (CAST_STEPS + 1) * step);
        paintArt(g2, body, art, light, 1f, 1f - gone * gone);
    }

    /**
     * A soft glow of {@code color} round {@code body}'s outline and never over it, reaching {@code reach} body radii out,
     * {@code alpha} opaque.
     */
    static void paintHalo(Graphics2D g2, EnemyBodyDraw body, BeingDesign design, Color color, float reach, float alpha) {
        int art = art(design, body.look(), body.rank(), gaitStep(body) + GAIT_POSES * castStep(body));
        AffineTransform board = g2.getTransform();
        boolean plain = EnemySprites.plain(board);
        float device = EnemySprites.keptDevice(board, plain);
        Size size = new Size(scaleSteps(body.scale()), Math.round(device * EnemySprites.DEVICE_STEPS_PER_UNIT));
        Halo halo = new Halo(color.getRGB() & 0xffffff, Math.max(1, Math.round(reach * HALO_STEPS_PER_RADIUS)));
        EnemySprites.place(g2, picture(Key.of(art, size, facing(body.headingRadians()), halo, SceneLight.none()), device,
                body.look().ordinal()), body.x(), body.y(), plain, alpha);
    }

    /** What {@code body} covers on the board, in board pixels, for what is laid over it. */
    static Shape silhouette(EnemyBodyDraw body, BeingDesign design) {
        int art = art(design, body.look(), body.rank(), gaitStep(body) + GAIT_POSES * castStep(body));
        int scaleSteps = scaleSteps(body.scale());
        int facing = facing(body.headingRadians());
        Outline key = new Outline(art, scaleSteps, facing);
        Shape outline;
        synchronized (OUTLINES) {
            outline = OUTLINES.get(key);
        }
        if (outline == null) {
            // One contour, not its parts: what strokes it rims the outside only, and it is merged once, not every frame.
            outline = traced(BeingPainter.contour(ARTS.get(art), facingRadians(facing), scaleSteps / SCALE_STEPS_PER_PIXEL,
                    body.look().ordinal()));
            synchronized (OUTLINES) {
                OUTLINES.putIfAbsent(key, outline);
            }
        }
        return AffineTransform.getTranslateInstance(body.x(), body.y()).createTransformedShape(outline);
    }

    /** {@code body}'s bones as an x-ray shows them, in board pixels, facing as its picture does. */
    static Shape skeleton(EnemyBodyDraw body, BeingDesign design) {
        int art = art(design, body.look(), body.rank(), gaitStep(body) + GAIT_POSES * castStep(body));
        int scaleSteps = scaleSteps(body.scale());
        int facing = facing(body.headingRadians());
        Outline key = new Outline(art, scaleSteps, facing);
        Shape bones;
        synchronized (SKELETONS) {
            bones = SKELETONS.get(key);
        }
        if (bones == null) {
            bones = BeingSkeleton.of(ARTS.get(art), facingRadians(facing), scaleSteps / SCALE_STEPS_PER_PIXEL);
            synchronized (SKELETONS) {
                SKELETONS.putIfAbsent(key, bones);
            }
        }
        return AffineTransform.getTranslateInstance(body.x(), body.y()).createTransformedShape(bones);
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

    /** The art at {@code body}: {@code visibility} of it solid and the rest its ghost, all {@code alpha} opaque. */
    private static void paintArt(Graphics2D g2, EnemyBodyDraw body, int art, SceneLight light, float visibility, float alpha) {
        AffineTransform board = g2.getTransform();
        boolean plain = EnemySprites.plain(board);
        float device = EnemySprites.keptDevice(board, plain);
        Size size = new Size(scaleSteps(body.scale()), Math.round(device * EnemySprites.DEVICE_STEPS_PER_UNIT));
        int facing = facing(body.headingRadians());
        long seed = body.look().ordinal();
        if (visibility > 0f) {
            EnemySprites.place(g2, picture(Key.of(art, size, facing, Skin.SOLID, light), device, seed), body.x(), body.y(), plain,
                    visibility * alpha);
        }
        if (visibility < 1f) {
            EnemySprites.place(g2, picture(Key.of(art, size, facing, Skin.GHOST, light), device, seed), body.x(), body.y(), plain,
                    (1f - visibility) * alpha);
        }
    }

    private static int scaleSteps(float scale) {
        return Math.max(1, Math.round(scale * SCALE_STEPS_PER_PIXEL));
    }

    private static int facing(double radians) {
        return Math.floorMod(Math.round((float) (radians / (2 * Math.PI) * FACINGS)), FACINGS);
    }

    private static double facingRadians(int facing) {
        return facing * 2 * Math.PI / FACINGS;
    }

    /** Where in its stride {@code body} is, as a step: a function of how far it has walked, so standing holds it. */
    private static int gaitStep(EnemyBodyDraw body) {
        double strides = body.walked() / (Math.max(body.scale(), 1f) * STRIDE_RADII);
        return Math.floorMod((int) Math.floor(strides * GAIT_POSES), GAIT_POSES);
    }

    private static int castStep(EnemyBodyDraw body) {
        return Math.clamp(Math.round(body.cast() * CAST_STEPS), 0, CAST_STEPS);
    }

    /** The one id of the art {@code design} draws in this pose, shared by every pose it draws alike. */
    private static int art(BeingDesign design, EnemyLook look, RankLook rank, int steps) {
        return ARTS_BY_POSE.computeIfAbsent(new Pose(look, rank, steps), pose -> {
            int gait = pose.steps() % GAIT_POSES;
            int cast = pose.steps() / GAIT_POSES % (CAST_STEPS + 1);
            int death = pose.steps() / (GAIT_POSES * (CAST_STEPS + 1));
            Being being = design.drawn(BeingPose.standing(rank).withGait((double) gait / GAIT_POSES)
                    .withCast((double) cast / CAST_STEPS).withDeath((double) death / (DEATH_STEPS + 1)));
            return ART_IDS.computeIfAbsent(being, drawn -> {
                int id = NEXT_ART.getAndIncrement();
                ARTS.put(id, drawn);
                return id;
            });
        });
    }

    private static EnemySprites.Sprite picture(Key key, float device, long seed) {
        synchronized (PICTURES) {
            EnemySprites.Sprite kept = PICTURES.get(key);
            if (kept != null) {
                return kept;
            }
        }
        EnemySprites.Sprite drawn = draw(ARTS.get(key.art()), key, device, seed);
        synchronized (PICTURES) {
            if (PICTURES.putIfAbsent(key, drawn) == null) {
                KEPT_PIXELS.addAndGet(pixels(drawn));
                Iterator<EnemySprites.Sprite> eldest = PICTURES.values().iterator();
                while (KEPT_PIXELS.get() > PIXEL_BUDGET && eldest.hasNext()) {
                    EnemySprites.Sprite dropped = eldest.next();
                    if (dropped == drawn) {
                        break;
                    }
                    KEPT_PIXELS.addAndGet(-pixels(dropped));
                    eldest.remove();
                }
            }
        }
        return drawn;
    }

    private static long pixels(EnemySprites.Sprite sprite) {
        return (long) sprite.image().getWidth() * sprite.image().getHeight();
    }

    private static EnemySprites.Sprite draw(Being being, Key key, float device, long seed) {
        float scale = key.size().scaleSteps() / SCALE_STEPS_PER_PIXEL;
        double facing = facingRadians(key.facing());
        Shape silhouette = BeingPainter.silhouette(being, facing, scale, seed);
        Rectangle2D reach = BeingPainter.bounds(being, silhouette, facing, scale);
        if (key.coat().reach() > 0f) {
            double out = key.coat().reach() * scale / 2 + 1;
            reach = new Rectangle2D.Double(reach.getX() - out, reach.getY() - out, reach.getWidth() + out * 2,
                    reach.getHeight() + out * 2);
        }
        int centreX = (int) Math.ceil(-reach.getMinX() * device) + PADDING;
        int centreY = (int) Math.ceil(-reach.getMinY() * device) + PADDING;
        int width = centreX + (int) Math.ceil(reach.getMaxX() * device) + PADDING;
        int height = centreY + (int) Math.ceil(reach.getMaxY() * device) + PADDING;
        BufferedImage image = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(centreX, centreY);
        g.scale(device, device);
        switch (key.coat()) {
            case Skin.SOLID -> BeingPainter.paint(g, being, facing, scale, key.light(), seed);
            case Skin.GHOST -> ghost(g, BeingPainter.contour(being, facing, scale, seed),
                    Math.max(1f / device, scale * GHOST_RIM_SHARE));
            case Halo halo -> halo(g, BeingPainter.contour(being, facing, scale, seed), new Color(halo.rgb()),
                    halo.reach() * scale);
        }
        g.dispose();
        return new EnemySprites.Sprite(image, centreX, centreY);
    }

    /** Soft strokes of {@code whole}'s edge, widest faintest, {@code reach} pixels out, then its inside cut away. */
    private static void halo(Graphics2D g, Area whole, Color color, float reach) {
        for (float[] layer : HALO_LAYERS) {
            g.setStroke(new BasicStroke(reach * layer[0], BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.round(layer[1] * 255)));
            g.draw(whole);
        }
        g.setComposite(AlphaComposite.DstOut);
        g.setColor(Color.BLACK);
        g.fill(whole);
    }

    /** A hidden being: its silhouette in one pale tone, no light or shadow, its edge drawn whole. */
    private static void ghost(Graphics2D g, Area whole, float rim) {
        Color tone = EnemyLooks.hiddenTone();
        g.setColor(new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), GHOST_FILL_ALPHA));
        g.fill(whole);
        g.setColor(tone);
        g.setStroke(new BasicStroke(rim, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(whole);
    }
}
