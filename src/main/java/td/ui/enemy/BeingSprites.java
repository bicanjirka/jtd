package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingArt;
import td.ui.being.BeingPictures;
import td.ui.being.Coat;
import td.ui.being.Flat;
import td.ui.being.Halo;
import td.ui.being.Heat;
import td.ui.being.Lit;
import td.ui.being.Placement;
import td.ui.being.Rimmed;
import td.ui.being.Skin;
import td.ui.paint.BodyPicturesTally;
import td.ui.paint.KeptPictures;
import td.ui.paint.SceneLight;
import td.ui.render.AffixLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Turns an enemy's pose into the art its pictures are kept by: its stride in a few poses chosen by the distance walked,
 * a cast's wind-up in a few steps, its death in a few more. Poses a design draws alike (a rank that adds nothing, a
 * stride of something that never steps) share one art. A hidden being is a second picture, its ghost. What it keeps is
 * the painter's: a part of the {@link KeptPictures} of the paint.
 */
final class BeingSprites {

    /** A being turns in this many steps; between two of them it shows the nearer. */
    static final int FACINGS = 32;
    /** A cast's wind-up shows in this many steps past none. */
    private static final int CAST_STEPS = 3;
    /** A death shows in this many steps before it is gone. */
    private static final int DEATH_STEPS = 4;
    /** Past this many poses the one drawn least lately is forgotten: far more than a frame shows, which would build them anew. */
    private static final int POSE_BUDGET = 4096;
    /** Past this many kept skeletons the one used least lately is dropped. */
    private static final int SKELETON_BUDGET = 4096;
    private static final long PIXEL_BUDGET = 16_000_000L;
    /** More coated pictures than bodies: a body shows one plain picture a pose, and one more for each rim, glow and fire on it. */
    private static final long COAT_PIXEL_BUDGET = 16_000_000L;

    private static final KeptPictures.Part<Kept> KEPT = KeptPictures.Part.of(Kept::in);

    private BeingSprites() {
    }

    /**
     * What a painter keeps of beings: their pictures, the art of each pose and the skeletons, both the one used least
     * lately first.
     */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Kept {

        private final BeingPictures pictures;
        private final Map<Pose, BeingArt> arts = new LinkedHashMap<>(256, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Pose, BeingArt> eldest) {
                return this.size() > POSE_BUDGET;
            }
        };
        private final Map<Bones, Shape> skeletons = new LinkedHashMap<>(256, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Bones, Shape> eldest) {
                return this.size() > SKELETON_BUDGET;
            }
        };

        private Kept(BeingPictures pictures) {
            this.pictures = pictures;
        }

        static Kept in(KeptPictures kept) {
            return new Kept(BeingPictures.keptIn(kept, PIXEL_BUDGET, COAT_PIXEL_BUDGET));
        }

        BeingPictures pictures() {
            return this.pictures;
        }

        Map<Pose, BeingArt> arts() {
            return this.arts;
        }

        Map<Bones, Shape> skeletons() {
            return this.skeletons;
        }
    }

    /**
     * One pose of one look's being: its rank, the affix it shows, which of its bodies it wears, and its stride, cast and death steps packed into one
     * number.
     */
    private record Pose(EnemyLook look, RankLook rank, AffixLook affix, int body, int steps) {

        static Pose of(EnemyBodyDraw body, int steps) {
            return new Pose(body.look(), body.rank(), body.affix(), body.body(), steps);
        }
    }

    private record Bones(int art, int scaleSteps, int facing) {
    }

    /** The live {@code body} as {@code design} draws it, ghosted by its cloak. */
    static void paint(Graphics2D g2, EnemyBodyDraw body, WalkingDesign design, SceneLight light) {
        Placement at = placement(body);
        float visibility = 1f - body.cloakProgress();
        if (visibility > 0f) {
            placed(g2, body, design, at, Skin.SOLID, light, visibility);
        }
        if (visibility < 1f) {
            placed(g2, body, design, at, Skin.GHOST, light, 1f - visibility);
        }
    }

    /**
     * {@code body} turned over by {@code radians} round its ground point and at {@code size} of itself, {@code darkness}
     * of the way to {@code dark}: one kept picture for all of it.
     */
    static void paintTumbling(Graphics2D g2, EnemyBodyDraw body, WalkingDesign design, float radians, float size,
                              SceneLight light, Color dark, float darkness) {
        Placement at = placement(body).squashed(size, size).turned(radians);
        placed(g2, body, design, at, Skin.SOLID, light, 1f - body.cloakProgress());
        placed(g2, body, design, at, Flat.of(dark), SceneLight.none(), darkness * (1f - body.cloakProgress()));
    }

    /**
     * {@code body} as a loose thing nobody holds up: {@code wide} and {@code tall} of itself, {@code lift} board pixels over
     * its ground point and turned over by {@code radians} round there, {@code alpha} opaque.
     */
    static void paintSlumped(Graphics2D g2, EnemyBodyDraw body, WalkingDesign design, float wide, float tall, float lift, float radians,
            SceneLight light, float alpha) {
        placed(g2, body, design, placement(body).squashed(wide, tall).turned(radians).slid(0f, -lift), Skin.SOLID, light, alpha);
    }

    /** {@code body} {@code gone} of the way through dying (0 to 1), fading as it goes. */
    static void paintDeath(Graphics2D g2, EnemyBodyDraw body, WalkingDesign design, SceneLight light, float gone) {
        int step = Math.clamp((int) (gone * DEATH_STEPS) + 1, 1, DEATH_STEPS);
        BeingArt art = art(design, body, Gait.STEPS * (CAST_STEPS + 1) * step);
        pictures().paint(g2, art, placement(body), Skin.SOLID, light, 1f - gone * gone);
    }

    /**
     * A soft glow of {@code color} round {@code body}'s outline and never over it, reaching {@code reach} body radii out,
     * {@code alpha} opaque.
     */
    static void paintHalo(Graphics2D g2, EnemyBodyDraw body, WalkingDesign design, Color color, float reach, float alpha) {
        placed(g2, body, design, placement(body), Halo.of(color, reach), SceneLight.none(), alpha);
    }

    /** {@code body}'s outline in one flat {@code color}, {@code alpha} opaque, as it is drawn now. */
    static void paintFlat(Graphics2D g2, EnemyBodyDraw body, WalkingDesign design, Color color, float alpha) {
        placed(g2, body, design, placement(body), Flat.of(color), SceneLight.none(), alpha);
    }

    /** {@code body} burning in {@code heat}, in the pose it is drawn in now, laid over its own picture and as cloaked as it. */
    static void paintHeat(Graphics2D g2, EnemyBodyDraw body, WalkingDesign design, Heat heat, SceneLight light) {
        float visibility = 1f - body.cloakProgress();
        if (visibility > 0f) {
            placed(g2, body, design, placement(body), heat, light, visibility);
        }
    }

    /** What {@code body} covers on the board, in board pixels, for what is laid over it. */
    static Shape silhouette(EnemyBodyDraw body, WalkingDesign design) {
        return AffineTransform.getTranslateInstance(body.x(), body.y()).createTransformedShape(outline(body, design));
    }

    /** {@code body}'s silhouette round the point it stands on: one shape for as long as it is kept, so it names itself. */
    static Shape outline(EnemyBodyDraw body, WalkingDesign design) {
        BeingArt art = art(design, body);
        return pictures().outline(art, BeingPictures.scaleSteps(body.scale()), facing(body.headingRadians()), FACINGS);
    }

    /** What {@code kept} holds of beings. */
    static BodyPicturesTally tally(KeptPictures kept) {
        return kept.part(KEPT).pictures().tally();
    }

    /** A number for the picture {@code body} is drawn from now, the same for every body drawn from that picture. */
    static long pictureId(EnemyBodyDraw body, WalkingDesign design) {
        long art = art(design, body).number();
        return art << 32 | (long) BeingPictures.scaleSteps(body.scale()) << 8 | facing(body.headingRadians());
    }

    /** {@code body}'s bones as an x-ray shows them, in board pixels, facing as its picture does. */
    static Shape skeleton(EnemyBodyDraw body, WalkingDesign design) {
        BeingArt art = art(design, body);
        int scaleSteps = BeingPictures.scaleSteps(body.scale());
        int facing = facing(body.headingRadians());
        Bones key = new Bones(art.number(), scaleSteps, facing);
        Kept kept = KeptPictures.current().part(KEPT);
        Shape bones = kept.skeletons().get(key);
        if (bones == null) {
            bones = BeingSkeleton.of(art.being(), facing * 2 * Math.PI / FACINGS,
                    BeingPictures.keptScale(scaleSteps));
            kept.skeletons().put(key, bones);
        }
        return AffineTransform.getTranslateInstance(body.x(), body.y()).createTransformedShape(bones);
    }

    /**
     * The rim of {@code rgb} on {@code body}'s outline in the pose it is drawn in now, alone, laid over its own picture
     * {@code alpha} opaque.
     */
    static void paintRimmed(Graphics2D g2, EnemyBodyDraw body, WalkingDesign design, int rgb, SceneLight light, float alpha) {
        placed(g2, body, design, placement(body), new Rimmed(rgb), light, alpha);
    }

    /** The rim of {@code body} as it is drawn now on its side toward a light at {@code lit}, laid over its own picture. */
    static void paintLit(Graphics2D g2, EnemyBodyDraw body, WalkingDesign design, Lit lit, float alpha) {
        placed(g2, body, design, placement(body), lit, SceneLight.none(), alpha);
    }

    /** {@code body} as it is drawn now, shifted {@code dx, dy}: a picture of it left behind as it moves. */
    static void paintEcho(Graphics2D g2, EnemyBodyDraw body, WalkingDesign design, float dx, float dy, SceneLight light,
            float alpha) {
        BeingArt art = art(design, body);
        pictures().paint(g2, art, placement(body).slid(dx, dy), Skin.SOLID, light, alpha);
    }

    /**
     * Places {@code body}'s picture in {@code coat} as it is drawn now; while that picture waits, a pose of its stride much
     * like it that is kept.
     */
    private static void placed(Graphics2D g2, EnemyBodyDraw body, WalkingDesign design, Placement at, Coat coat,
            SceneLight light, float alpha) {
        BeingPictures pictures = pictures();
        BeingArt art = art(design, body);
        if (!pictures.paintKept(g2, art, at, coat, light, alpha)) {
            pictures.paint(g2, art, at, coat, light, alpha, neighbours(design, body));
        }
    }

    /** The arts of the poses {@code body} goes through just before and after this one, those named so far, the nearest first. */
    private static BeingArt[] neighbours(WalkingDesign design, EnemyBodyDraw body) {
        Map<Pose, BeingArt> arts = KeptPictures.current().part(KEPT).arts();
        int cast = Gait.STEPS * castStep(body);
        return design.gait().stepsLike(gaitStep(design, body))
                .mapToObj(step -> arts.get(Pose.of(body, step + cast)))
                .filter(Objects::nonNull).toArray(BeingArt[]::new);
    }

    private static Placement placement(EnemyBodyDraw body) {
        return Placement.at(body.x(), body.y(), body.scale(), facing(body.headingRadians()), FACINGS);
    }

    private static BeingPictures pictures() {
        return KeptPictures.current().part(KEPT).pictures();
    }

    private static int facing(double radians) {
        return Math.floorMod(Math.round((float) (radians / (2 * Math.PI) * FACINGS)), FACINGS);
    }

    /** Where in its stride {@code body} is, as a step: a function of how far it has walked, so standing holds it. */
    private static int gaitStep(WalkingDesign design, EnemyBodyDraw body) {
        return design.gait().stepAt(body.walked(), body.scale());
    }

    private static int castStep(EnemyBodyDraw body) {
        return Math.clamp(Math.round(body.cast() * CAST_STEPS), 0, CAST_STEPS);
    }

    /** The art of {@code body} as it is drawn now, alive. */
    private static BeingArt art(WalkingDesign design, EnemyBodyDraw body) {
        return art(design, body, gaitStep(design, body) + Gait.STEPS * castStep(body));
    }

    /**
     * The one art {@code design} draws in this pose, shared by every pose it draws alike; painted from the
     * look's own seed.
     */
    private static BeingArt art(WalkingDesign design, EnemyBodyDraw body, int steps) {
        Kept kept = KeptPictures.current().part(KEPT);
        return kept.arts().computeIfAbsent(Pose.of(body, steps), pose -> {
            int gait = pose.steps() % Gait.STEPS;
            int cast = pose.steps() / Gait.STEPS % (CAST_STEPS + 1);
            int death = pose.steps() / (Gait.STEPS * (CAST_STEPS + 1));
            Being being = design.drawn(design.pose(pose.rank()).withAffix(pose.affix()).withBody(pose.body())
                    .withGait((double) gait / Gait.STEPS).withCast((double) cast / CAST_STEPS).withDeath((double) death / (DEATH_STEPS + 1)));
            return kept.pictures().art(being, pose.look().ordinal());
        });
    }
}
