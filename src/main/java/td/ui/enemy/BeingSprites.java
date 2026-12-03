package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPictures;
import td.ui.being.Halo;
import td.ui.being.Heat;
import td.ui.being.Lit;
import td.ui.being.Placement;
import td.ui.being.Rimmed;
import td.ui.being.Skin;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns an enemy's pose into the art its pictures are kept by: its stride in a few poses chosen by the distance walked,
 * a cast's wind-up in a few steps, its death in a few more. Poses a design draws alike (a rank that adds nothing, a
 * stride of something that never steps) share one art. A hidden being is a second picture, its ghost.
 */
final class BeingSprites {

    /** A being turns in this many steps; between two of them it shows the nearer. */
    private static final int FACINGS = 32;
    /** One stride is this many poses. */
    private static final int GAIT_POSES = 6;
    /** A cast's wind-up shows in this many steps past none. */
    private static final int CAST_STEPS = 3;
    /** A death shows in this many steps before it is gone. */
    private static final int DEATH_STEPS = 4;
    /** One stride covers this many body radii walked. */
    private static final float STRIDE_RADII = 2.4f;
    /** Past this many kept skeletons the one used least lately is dropped. */
    private static final int SKELETON_BUDGET = 4096;
    private static final long PIXEL_BUDGET = 16_000_000L;
    /** A paint that took less than this leaves the frame time to paint wanted pictures, up to {@link #WARM_NANOS}. */
    private static final long WARM_BELOW_NANOS = 8_000_000L;
    private static final long WARM_NANOS = 2_000_000L;

    private static final BeingPictures PICTURES = new BeingPictures(PIXEL_BUDGET);
    private static final Map<Pose, Integer> ARTS_BY_POSE = new ConcurrentHashMap<>();
    /** The kept skeletons, the one used least lately first; guarded by itself. */
    private static final Map<Bones, Shape> SKELETONS = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Bones, Shape> eldest) {
            return this.size() > SKELETON_BUDGET;
        }
    };
    private static volatile long paintStart;

    private BeingSprites() {
    }

    /** One pose of one look's being: its rank, and its stride, cast and death steps packed into one number. */
    private record Pose(EnemyLook look, RankLook rank, int steps) {
    }

    private record Bones(int art, int scaleSteps, int facing) {
    }

    /** Opens a paint of the board: what it shows for the first time may take only so long. */
    static void beginPaint() {
        paintStart = System.nanoTime();
        PICTURES.beginPaint();
    }

    /** Ends a paint of the board, giving what is left of a quick frame to pictures wanted before they are shown. */
    static void endPaint() {
        PICTURES.warm(System.nanoTime() - paintStart < WARM_BELOW_NANOS ? WARM_NANOS : 0L);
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
        PICTURES.paint(g2, art, placement(body), Halo.of(color, reach), SceneLight.none(), alpha);
    }

    /**
     * {@code body} burning in {@code heat}, laid over its own picture. Kept in its still pose, whatever its stride, so a
     * crowd in a fire walks through far fewer pictures than it would.
     */
    static void paintHeat(Graphics2D g2, EnemyBodyDraw body, BeingDesign design, Heat heat, SceneLight light) {
        int art = art(design, body.look(), body.rank(), GAIT_POSES * castStep(body));
        PICTURES.paint(g2, art, placement(body), heat, light, 1f);
    }

    /** What {@code body} covers on the board, in board pixels, for what is laid over it. */
    static Shape silhouette(EnemyBodyDraw body, BeingDesign design) {
        int art = art(design, body.look(), body.rank(), gaitStep(body) + GAIT_POSES * castStep(body));
        Shape outline = PICTURES.outline(art, BeingPictures.scaleSteps(body.scale()), facing(body.headingRadians()), FACINGS,
                body.look().ordinal());
        return AffineTransform.getTranslateInstance(body.x(), body.y()).createTransformedShape(outline);
    }

    /** A number for the picture {@code body} is drawn from now, the same for every body drawn from that picture. */
    static long pictureId(EnemyBodyDraw body, BeingDesign design) {
        long art = art(design, body.look(), body.rank(), gaitStep(body) + GAIT_POSES * castStep(body));
        return art << 32 | (long) BeingPictures.scaleSteps(body.scale()) << 8 | facing(body.headingRadians());
    }

    /** {@code body}'s bones as an x-ray shows them, in board pixels, facing as its picture does. */
    static Shape skeleton(EnemyBodyDraw body, BeingDesign design) {
        int art = art(design, body.look(), body.rank(), gaitStep(body) + GAIT_POSES * castStep(body));
        int scaleSteps = BeingPictures.scaleSteps(body.scale());
        int facing = facing(body.headingRadians());
        Bones key = new Bones(art, scaleSteps, facing);
        Shape bones;
        synchronized (SKELETONS) {
            bones = SKELETONS.get(key);
        }
        if (bones == null) {
            bones = BeingSkeleton.of(PICTURES.being(art), facing * 2 * Math.PI / FACINGS, BeingPictures.keptScale(scaleSteps));
            synchronized (SKELETONS) {
                SKELETONS.putIfAbsent(key, bones);
            }
        }
        return AffineTransform.getTranslateInstance(body.x(), body.y()).createTransformedShape(bones);
    }

    /**
     * {@code body} in the pose it is drawn in now, its solid picture with a rim of {@code rgb} on its outline, laid over
     * its own picture {@code alpha} opaque.
     */
    static void paintRimmed(Graphics2D g2, EnemyBodyDraw body, BeingDesign design, int rgb, SceneLight light, float alpha) {
        int art = art(design, body.look(), body.rank(), gaitStep(body) + GAIT_POSES * castStep(body));
        PICTURES.paint(g2, art, placement(body), new Rimmed(rgb), light, alpha);
    }

    /** The rim of {@code body} as it is drawn now on its side toward a light at {@code lit}, laid over its own picture. */
    static void paintLit(Graphics2D g2, EnemyBodyDraw body, BeingDesign design, Lit lit, float alpha) {
        int art = art(design, body.look(), body.rank(), gaitStep(body) + GAIT_POSES * castStep(body));
        PICTURES.paint(g2, art, placement(body), lit, SceneLight.none(), alpha);
    }

    /** {@code body} as it is drawn now, shifted {@code dx, dy}: a picture of it left behind as it moves. */
    static void paintEcho(Graphics2D g2, EnemyBodyDraw body, BeingDesign design, float dx, float dy, SceneLight light,
            float alpha) {
        int art = art(design, body.look(), body.rank(), gaitStep(body) + GAIT_POSES * castStep(body));
        PICTURES.paint(g2, art, placement(body).slid(dx, dy), Skin.SOLID, light, alpha);
    }

    /** The art at {@code body}: {@code visibility} of it solid and the rest its ghost, all {@code alpha} opaque. */
    private static void paintArt(Graphics2D g2, EnemyBodyDraw body, int art, SceneLight light, float visibility, float alpha) {
        Placement at = placement(body);
        if (visibility > 0f) {
            PICTURES.paint(g2, art, at, Skin.SOLID, light, visibility * alpha);
        }
        if (visibility < 1f) {
            PICTURES.paint(g2, art, at, Skin.GHOST, light, (1f - visibility) * alpha);
        }
    }

    private static Placement placement(EnemyBodyDraw body) {
        return Placement.at(body.x(), body.y(), body.scale(), facing(body.headingRadians()), FACINGS, body.look().ordinal());
    }

    private static int facing(double radians) {
        return Math.floorMod(Math.round((float) (radians / (2 * Math.PI) * FACINGS)), FACINGS);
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
            return PICTURES.art(being);
        });
    }
}
