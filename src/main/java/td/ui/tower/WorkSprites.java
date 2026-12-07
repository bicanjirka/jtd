package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPictures;
import td.ui.being.Halo;
import td.ui.being.Placement;
import td.ui.being.Skin;
import td.ui.paint.KeptPictures;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.render.TowerLife;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;
import td.util.ThreadConfined;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Paints a tower drawn as a {@link Work}, in layers of kept pictures: its shadow on the ground, its body (the footing
 * in it), the head turned to its aim, the marks of the cues it holds now, and its lamps as stamps. A moment moves a
 * picture rather than making one: a shot slides the head back and swells it, a tower placed or a tier bought squashes
 * the whole and lets it rise, a jam sags the head and gutters the lamp. Between the two stances it fades from the one
 * asleep to the one awake. What it keeps is the painter's: a part of the {@link KeptPictures} of the paint.
 */
final class WorkSprites {

    private static final long PIXEL_BUDGET = 16_000_000L;
    /** Every work's picture is painted from one seed. */
    private static final long SEED = 7;
    /** Past this many beings known by their identity the memo starts over. */
    private static final int KNOWN_BEINGS = 4096;
    /** One tower in this many asks in a paint for the pictures its head will want next. */
    private static final int WANTING_EVERY = 8;

    /** The head settles past where it rests by this share of its slide before it comes back. */
    private static final double SETTLE_OVERSHOOT = 0.12;
    /** A jammed head sags this far, in cells. */
    private static final double SAG = 0.035;
    /** A head whose pick changed a cue dips this far and rises, in cells. */
    private static final double DIP = 0.12;
    /** A part a node changed swells this much once. */
    private static final double GLINT_SWELL = 0.06;
    /** Between the stances only a wake this far from either end is painted as both. */
    private static final float FADE_EDGE = 0.02f;
    private static final float FULL = 1f;

    /** An icon shows the tower at this tier, a step under it, so it reads as standing; its ground lies this far down. */
    private static final int ICON_TIER = 1;
    private static final double ICON_GROUND = 0.62;
    private static final double ICON_CELL = 0.62;
    /** What fainter than this at an icon's edge is a soft rim, cropped away. */
    private static final int ICON_EDGE_ALPHA = 40;
    private static final int KEPT_ICONS = 64;

    private static final KeptPictures.Part<Kept> KEPT = KeptPictures.Part.of(Kept::new);

    private WorkSprites() {
    }

    /**
     * What a painter keeps of works: their pictures, the art of each being it has met (by identity, so a family's stable
     * marks cost no hashing of their masses), the icons a panel shows, the one used least lately first, and each
     * shadow's box for the board's scale of the last one asked, by whether it is ringed and by its spread.
     */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Kept {

        private final BeingPictures pictures;
        private final KeptPictures in;
        private final Map<Being, Integer> arts = new IdentityHashMap<>();
        private final Map<IconKey, BufferedImage> icons = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<IconKey, BufferedImage> eldest) {
                return this.size() > KEPT_ICONS;
            }
        };
        private final Rectangle2D[][] shadowBoxes = new Rectangle2D[2][ShadowLook.STEPS * 2];
        private int shadowBoxScale;
        /** The pictures' forgotten ids when {@link #arts} was started: once they move, every id in it is stale. */
        private int idsForgotten;

        Kept(KeptPictures in) {
            this.in = in;
            this.pictures = BeingPictures.keptIn(in, PIXEL_BUDGET);
        }

        int artOf(Being being) {
            if (this.idsForgotten != this.pictures.idsForgotten()) {
                this.idsForgotten = this.pictures.idsForgotten();
                this.arts.clear();
            }
            Integer known = this.arts.get(being);
            if (known != null) {
                return known;
            }
            if (this.arts.size() > KNOWN_BEINGS) {
                this.arts.clear();
            }
            int art = this.pictures.art(being, SEED);
            this.arts.put(being, art);
            return art;
        }
    }

    private static Kept kept() {
        return KeptPictures.current().part(KEPT);
    }

    /** {@code tower}, which {@code design} draws, as it stands this frame. */
    static void paint(Graphics2D g2, TowerSpriteDraw tower, WorkDesign design, int scale, SceneLight light) {
        TowerLife life = tower.life();
        WorkPose pose = WorkPose.of(tower, design);
        Work work = TowerWorks.of(pose);
        WorkDress dress = design.dressed(work, pose, tower);
        Squash squash = Squash.of(tower);
        float alpha = squash.alpha();
        float glint = WorkLifeArt.glintSwell(life);
        // A head the node changed swells on its own; a work with no head swells whole.
        boolean headSwells = life.glintPart() == TowerLife.GlintPart.HEAD && work.head().isPresent();
        float bodySwell = (float) (1 + GLINT_SWELL * (headSwells ? 0 : glint));
        Placement body = Placement.at(tower.centerX(), tower.centerY(), scale, 0, 1)
                .squashed(squash.wide() * bodySwell, squash.high() * bodySwell);
        Kept kept = kept();
        kept.pictures.paint(g2, kept.artOf(work.body()), body, Skin.SOLID, light, alpha);
        Placement head = headPlacement(tower, work, dress, squash, scale);
        boolean facesViewer = Math.sin(tower.headingRadians()) > 0;
        paintMarks(g2, kept, dress.marks(), head, light, alpha, facesViewer, true);
        work.head().ifPresent(turning -> paintHead(g2, kept, tower, pose, turning, head, light, alpha));
        paintMarks(g2, kept, dress.marks(), head, light, alpha, facesViewer, false);
        work.front().ifPresent(standing -> kept.pictures.paint(g2, kept.artOf(standing), body, Skin.SOLID, light,
                alpha));
        WorkLifeArt.lamps(g2, tower, work, dress.lamps(), head, scale);
        WorkLifeArt.moments(g2, tower, work, head, scale, light);
        if ((kept.in.boardPaints() + tower.boardX() * 31L + tower.boardY()) % WANTING_EVERY == 0) {
            want(kept, tower, design, pose, work, head, light);
        }
    }

    /**
     * A glow of colour {@code rgb} reaching {@code reachSteps} of a halo round {@code tower}'s body and footing, never over
     * them: only the body, so a long barrel never drags it along.
     */
    static void paintGlow(Graphics2D g2, TowerSpriteDraw tower, WorkDesign design, int rgb, int reachSteps, float alpha,
            int scale) {
        Work work = TowerWorks.of(WorkPose.of(tower, design));
        Squash squash = Squash.of(tower);
        Placement body = Placement.at(tower.centerX(), tower.centerY(), scale, 0, 1)
                .squashed(squash.wide(), squash.high());
        Kept kept = kept();
        kept.pictures.paint(g2, kept.artOf(work.body()), body, new Halo(rgb, reachSteps), SceneLight.none(),
                alpha * squash.alpha());
    }

    /** The soft shadow a work casts on the ground, as wide as its footing, spreading as a placed tower lands. */
    static void paintShadow(Graphics2D g2, TowerSpriteDraw tower, int scale, SceneLight light) {
        paintShadow(g2, tower.centerX(), tower.centerY(), tower.tier(), Squash.of(tower).wide(), tower.life().sanctuary(),
                scale, light);
    }

    /** The shadow of a work on {@code tier} at ({@code x}, {@code y}), {@code wide} of its settled width. */
    static void paintShadow(Graphics2D g2, float x, float y, int tier, float wide, boolean sanctuary, int scale,
                            SceneLight light) {
        int spread = (int) Math.round(WorkFooting.footprint(tier) * wide * ShadowLook.STEPS);
        double footprint = spread / (double) ShadowLook.STEPS;
        Rectangle2D box = shadowBox(kept(), spread, scale, sanctuary);
        Stamps.paint(g2, new ShadowLook(spread, scale, light, sanctuary), x, y, box.getMinX(),
                box.getMinY(), box.getMaxX(), box.getMaxY(), g -> {
                    BeingPainter.paint(g, new Being(List.of(), 0, footprint), 0, scale, light, SEED);
                    if (sanctuary) {
                        WorkLifeArt.sanctuary(g, footprint, scale);
                    }
                });
    }

    /** What the settled shadow of a work on {@code tier} holds at {@code scale}, in board pixels round its centre. */
    static Rectangle2D shadowBounds(int tier, boolean sanctuary, int scale) {
        int spread = (int) Math.round(WorkFooting.footprint(tier) * ShadowLook.STEPS);
        return (Rectangle2D) shadowBox(kept(), spread, scale, sanctuary).clone();
    }

    /**
     * What a shadow spreading {@code spread} steps holds at {@code scale}, a sheltering ring with it or not, in board
     * pixels round the tower's centre: only the flat ellipse it is, so placing it blends no empty square round it.
     */
    private static Rectangle2D shadowBox(Kept kept, int spread, int scale, boolean sanctuary) {
        Rectangle2D[][] boxes = kept.shadowBoxes;
        if (scale != kept.shadowBoxScale) {
            Arrays.fill(boxes[0], null);
            Arrays.fill(boxes[1], null);
            kept.shadowBoxScale = scale;
        }
        int at = Math.clamp(spread, 0, boxes[0].length - 1);
        Rectangle2D known = boxes[sanctuary ? 1 : 0][at];
        if (known != null) {
            return known;
        }
        double footprint = at / (double) ShadowLook.STEPS;
        Rectangle2D box = BeingPainter.bounds(new Being(List.of(), 0, footprint), new Rectangle2D.Double(), 0, scale);
        if (sanctuary) {
            double ring = WorkLifeArt.sanctuaryReach(footprint) * scale;
            double high = ring * WorkLifeArt.SANCTUARY_SQUASH;
            box.add(new Rectangle2D.Double(-ring, -high, 2 * ring, 2 * high));
        }
        boxes[sanctuary ? 1 : 0][at] = box;
        return box;
    }

    /**
     * One kept shadow: how far it spreads in steps, the board's scale, the light it falls in, and whether a sheltering
     * light rings it, which rides in the shadow's own picture so it costs no placing of its own.
     */
    private record ShadowLook(int spread, int scale, SceneLight light, boolean sanctuary) {

        static final int STEPS = 32;
    }

    /**
     * {@code look} at {@code tier} at rest, its head turned to {@code heading}, its ground centre at the pen's origin,
     * a cell a unit: what a panel or a sheet shows. Painted whole, not kept: a panel paints it into a picture it keeps.
     */
    static void paintStill(Graphics2D g2, TowerLook look, WorkDesign design, int tier, double heading, SceneLight light) {
        Work work = TowerWorks.of(WorkPose.of(look, tier, TowerPose.idle(), WorkPose.Stance.AWAKE, design));
        AffineTransform pen = g2.getTransform();
        // A being is painted at its size in pixels, not drawn small and blown up, so its edges stay fine.
        double cell = Math.max(1e-6, Math.hypot(pen.getScaleX(), pen.getShearY()));
        g2.scale(1 / cell, 1 / cell);
        BeingPainter.paint(g2, new Being(List.of(), 0, work.footprint()), 0, cell, light, SEED);
        paintStanding(g2, work, heading, cell, light);
        g2.setTransform(pen);
    }

    /** {@code work}'s body, its head turned to {@code heading}, and what stands before them, at a cell {@code cell} wide. */
    private static void paintStanding(Graphics2D g2, Work work, double heading, double cell, SceneLight light) {
        BeingPainter.paint(g2, work.body(), 0, cell, light, SEED);
        work.head().ifPresent(turning -> BeingPainter.paint(g2, turning, facingOf(heading, work.headFacings())
                * 2 * Math.PI / work.headFacings(), cell, light, SEED));
        work.front().ifPresent(standing -> BeingPainter.paint(g2, standing, 0, cell, light, SEED));
    }

    /**
     * {@code look}'s board picture as an icon, centred on the pen and fitted into a square {@code box} wide: what the
     * toolbar's tile and the Info pane show. Kept per look and size, since a panel paints it again and again.
     */
    static void paintIcon(Graphics2D g2, TowerLook look, WorkDesign design, double box) {
        AffineTransform pen = g2.getTransform();
        double device = box * Math.max(1.0, Math.hypot(pen.getScaleX(), pen.getShearY()));
        IconKey key = new IconKey(look, (int) Math.ceil(device));
        BufferedImage icon = kept().icons.computeIfAbsent(key, k -> drawnIcon(look, design, k.side()));
        double fit = box / Math.max(icon.getWidth(), icon.getHeight());
        g2.scale(fit, fit);
        g2.drawImage(icon, -icon.getWidth() / 2, -icon.getHeight() / 2, null);
        g2.setTransform(pen);
    }

    private record IconKey(TowerLook look, int side) {
    }

    /** The still picture of {@code look} cropped to what it paints, about {@code side} device pixels across. */
    private static BufferedImage drawnIcon(TowerLook look, WorkDesign design, int side) {
        int room = side * 2;
        BufferedImage canvas = new BufferedImage(room, room, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(room / 2.0, room * ICON_GROUND);
        Work work = TowerWorks.of(WorkPose.of(look, ICON_TIER, TowerPose.idle(), WorkPose.Stance.AWAKE, design));
        paintStanding(g, work, TowerSprites.STILL_HEADING, side * ICON_CELL, SceneLight.none());
        g.dispose();
        Rectangle painted = paintedBounds(canvas);
        return painted.isEmpty() ? canvas
                : canvas.getSubimage(painted.x, painted.y, painted.width, painted.height);
    }

    private static Rectangle paintedBounds(BufferedImage image) {
        int left = image.getWidth();
        int right = -1;
        int top = image.getHeight();
        int bottom = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (image.getRGB(x, y) >>> 24 > ICON_EDGE_ALPHA) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = y;
                }
            }
        }
        return right < 0 ? new Rectangle() : new Rectangle(left, top, right - left + 1, bottom - top + 1);
    }

    /**
     * {@code look} at {@code tier} sinking into its footing {@code gone} of the way (0 standing, 1 gone), centred at
     * {@code x, y}, its head turned to {@code heading}: a tower sold, or the look a pick left.
     */
    static void paintSinking(Graphics2D g2, TowerLook look, WorkDesign design, int tier, float x, float y, double heading,
                             float gone, int scale, SceneLight light) {
        Work work = TowerWorks.of(WorkPose.of(look, tier, TowerPose.idle(), WorkPose.Stance.AWAKE, design));
        float alpha = Math.clamp(1.6f * (1f - gone), 0f, 1f);
        float wide = 1f + 0.25f * gone;
        float high = 1f - 0.6f * gone;
        Kept kept = kept();
        kept.pictures.paint(g2, kept.artOf(work.body()), Placement.at(x, y, scale, 0, 1).squashed(wide, high),
                Skin.SOLID, light, alpha);
        work.head().ifPresent(turning -> kept.pictures.paint(g2, kept.artOf(turning), Placement.at(x, y, scale,
                facingOf(heading, work.headFacings()), work.headFacings()).squashed(wide, high), Skin.SOLID, light,
                alpha));
    }

    /**
     * The head as this frame places it: turned to its aim; slid back and swelled by a shot, settling with one small
     * overshoot; shaken, sagged by a jam, dipped by a pick, sunk as its work squats; squashed with the whole.
     */
    private static Placement headPlacement(TowerSpriteDraw tower, Work work, WorkDress dress, Squash squash, int scale) {
        TowerPose pose = tower.pose();
        TowerLife life = tower.life();
        double heading = tower.headingRadians();
        double settle = pose.reload() < 1f
                ? SETTLE_OVERSHOOT * Math.sin(Math.PI * Math.clamp((pose.reload() - 0.2) / 0.5, 0, 1)) : 0;
        double back = (pose.recoil() - settle) * dress.kick() * work.anchors().recoilSlide();
        double along = dress.shakeAlong() - back;
        double across = dress.shakeAcross();
        double down = SAG * Math.max(life.drained(), life.blinded() ? 1f : 0f)
                + (life.changedFrom().isEmpty() ? DIP * Math.sin(Math.PI * life.change()) : 0)
                + TowerAnchors.LIFT * dress.sink();
        // A recoil only slides the head: a swollen picture is a scaled blit, many times dearer than a placed one.
        float swell = (float) (1 + GLINT_SWELL * (life.glintPart() == TowerLife.GlintPart.HEAD
                ? WorkLifeArt.glintSwell(life) : 0));
        double cos = Math.cos(heading);
        double sin = Math.sin(heading);
        return Placement.at(tower.centerX(), tower.centerY(), scale, facingOf(heading, work.headFacings()),
                        work.headFacings())
                .squashed(squash.wide() * swell, squash.high() * swell)
                .slid((float) ((along * cos - across * sin) * scale),
                        (float) ((along * sin + across * cos + down) * scale));
    }

    /** The head in its stance; while it wakes or falls asleep, the one asleep under the one awake fading in. */
    private static void paintHead(Graphics2D g2, Kept kept, TowerSpriteDraw tower, WorkPose pose, Being turning,
                                  Placement at, SceneLight light, float alpha) {
        float wake = tower.life().wake();
        if (wake <= FADE_EDGE || wake >= FULL - FADE_EDGE) {
            kept.pictures.paint(g2, kept.artOf(turning), at, Skin.SOLID, light, alpha);
            return;
        }
        TowerWorks.of(pose.in(WorkPose.Stance.ASLEEP)).head()
                .ifPresent(asleep -> kept.pictures.paint(g2, kept.artOf(asleep), at, Skin.SOLID, light, alpha));
        TowerWorks.of(pose.in(WorkPose.Stance.AWAKE)).head()
                .ifPresent(awake -> kept.pictures.paint(g2, kept.artOf(awake), at, Skin.SOLID, light, alpha * wake));
    }

    /**
     * The marks under the head ({@code under}: those beyond it, and those that trail behind it while it faces the
     * viewer) or over it (every other), each moved off the head's place as far as it stands off it.
     */
    private static void paintMarks(Graphics2D g2, Kept kept, List<WorkMark> marks, Placement at, SceneLight light,
                                   float alpha, boolean facesViewer, boolean under) {
        for (int i = 0; i < marks.size(); i++) {
            WorkMark mark = marks.get(i);
            if (mark.beneath(facesViewer) == under) {
                Placement placed = mark.moved() ? at.slid((float) (mark.x() * at.scale()),
                        (float) ((mark.y() - TowerAnchors.LIFT * mark.z() * at.scaleY()) * at.scale())) : at;
                kept.pictures.paint(g2, kept.artOf(mark.being()), placed, Skin.SOLID, light, alpha);
            }
        }
    }

    /** Asks for the head's neighbouring turns, and near a new tier for its body and head, before they are shown. */
    private static void want(Kept kept, TowerSpriteDraw tower, WorkDesign design, WorkPose pose, Work work,
                             Placement head, SceneLight light) {
        work.head().ifPresent(turning -> {
            int art = kept.artOf(turning);
            kept.pictures.want(art, turned(head, 1), Skin.SOLID, light);
            kept.pictures.want(art, turned(head, -1), Skin.SOLID, light);
        });
        if (tower.life().nextTierNear() && pose.tier() < WorkPose.TIERS - 1) {
            Work next = TowerWorks.of(WorkPose.of(tower.look(), pose.tier() + 1, tower.pose(), pose.stance(), design));
            kept.pictures.want(kept.artOf(next.body()), Placement.at(head.x(), head.y(), head.scale(), 0, 1), Skin.SOLID,
                    light);
            next.head().ifPresent(turning -> kept.pictures.want(kept.artOf(turning), head, Skin.SOLID, light));
        }
    }

    private static Placement turned(Placement at, int by) {
        return Placement.at(at.x(), at.y(), at.scale(), Math.floorMod(at.facing() + by, at.facings()), at.facings());
    }

    /** The step of {@code facings} nearest {@code heading}. */
    static int facingOf(double heading, int facings) {
        return Math.floorMod((int) Math.round(heading / (2 * Math.PI) * facings), facings);
    }

    /**
     * How a moment squashes the whole work round its ground centre ({@code wide} across, {@code high} up) and how
     * opaque it is: a tower placed lands squat and wide, rises past its height and settles; a tier bought does the
     * same; a pick that changed the look rises out of the footing.
     */
    record Squash(float wide, float high, float alpha) {

        private static final Squash NONE = new Squash(1f, 1f, 1f);
        /** A landing's shape at its start and at its peak, and where its peak falls. */
        private static final float LANDED_WIDE = 1.12f;
        private static final float LANDED_HIGH = 0.72f;
        private static final float PEAK_WIDE = 0.96f;
        private static final float PEAK_HIGH = 1.08f;
        private static final float PEAK_AT = 0.55f;
        /** A tower placed is fully there by this share of its landing. */
        private static final float FADE_IN = 0.2f;

        static Squash of(TowerSpriteDraw tower) {
            if (tower.buildProgress() < 1f) {
                return landing(tower.buildProgress(), Math.min(1f, tower.buildProgress() / FADE_IN));
            }
            if (tower.riseProgress() < 1f) {
                return landing(tower.riseProgress(), 1f);
            }
            TowerLife life = tower.life();
            if (life.changedFrom().isPresent() && life.change() < 1f) {
                return new Squash(1f, 0.3f + 0.7f * life.change(), 1f);
            }
            return NONE;
        }

        private static Squash landing(float t, float alpha) {
            if (t < PEAK_AT) {
                float s = smooth(t / PEAK_AT);
                return new Squash(LANDED_WIDE + (PEAK_WIDE - LANDED_WIDE) * s, LANDED_HIGH + (PEAK_HIGH - LANDED_HIGH) * s,
                        alpha);
            }
            float s = smooth((t - PEAK_AT) / (1f - PEAK_AT));
            return new Squash(PEAK_WIDE + (1f - PEAK_WIDE) * s, PEAK_HIGH + (1f - PEAK_HIGH) * s, alpha);
        }

        private static float smooth(float t) {
            return t * t * (3f - 2f * t);
        }
    }
}
