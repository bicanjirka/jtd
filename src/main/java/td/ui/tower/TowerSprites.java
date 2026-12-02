package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.paint.SceneLight;
import td.ui.paint.Stamps;
import td.ui.paint.Tones;
import td.ui.paint.TowerLooks;
import td.ui.render.LoadedShell;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.ui.render.TowerSpriteDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Paints a tower in the raised view. A look a family draws as a work ({@link TowerWorks}) is painted in its layers by
 * {@link WorkSprites}; every other look is painted here by its foundation, as before the works, at its tier up to
 * Tier III, until its family is ported. A foundation is a body of lit parts, the head it aims, a soft shadow on the
 * ground and the lights that keep it alive while it idles; each part list is drawn once into a picture per tier, pose
 * and zoom and kept, a head per heading step too. Only its lights, a tier's rise and a tower settling onto its cell are
 * painted live.
 */
public final class TowerSprites {

    /** How far a foundation's shadow picture reaches, as a share of its footprint. */
    private static final double SHADOW_REACH = 1.3;
    private static final double LIFT = TowerFoundations.LIFT;
    /** The lit rim along a part's top-left edge, in cells. */
    private static final double RIM = 0.024;
    /** A head turns in this many steps; between two of them it reuses the nearer picture. */
    private static final int FACINGS = 64;
    private static final int BODY = -1;
    private static final int FRONT = -2;
    private static final float DEVICE_STEPS_PER_UNIT = 16f;
    /** Past this many kept pixels every picture is dropped and drawn again as it is needed. */
    private static final long PIXEL_BUDGET = 12_000_000L;
    private static final int PADDING = 2;
    // A shell grows as it climbs; its kept pictures come in quarter-pixel sizes.
    private static final float SHELL_SIZE_STEPS = 4f;
    // How far a shell's drawing reaches from its centre, in shell radii: its fins and its lit side.
    private static final double SHELL_REACH = 2.5;
    private static final int SHADOW_ALPHA = 150;

    /** How far the new foundation has spread when the rise ends, and how far above the cell's centre it spreads from. */
    private static final float RISE_SPREAD_CELLS = 1.2f;
    private static final float RISE_SPREAD_LIFT_CELLS = 0.3f;
    /** The rise's ring starts inside the foundation and ends past the cell's edge. */
    private static final float RISE_RING_FROM_CELLS = 0.2f;
    private static final float RISE_RING_TO_CELLS = 0.8f;
    private static final float RISE_RING_STROKE_CELLS = 0.06f;
    /** The new foundation swells past its size as it pushes out, then settles. */
    private static final float RISE_SWELL = 0.12f;
    /** The rise opens with a flash that is gone by this share of it. */
    private static final float RISE_FLASH_SHARE = 0.35f;
    private static final float RISE_FLASH_ALPHA = 0.55f;
    private static final int RISE_SPARKS = 8;
    private static final float RISE_SPARK_FROM_CELLS = 0.18f;
    private static final float RISE_SPARK_TO_CELLS = 0.62f;
    private static final float RISE_SPARK_CLIMB_CELLS = 0.3f;
    private static final float RISE_SPARK_CELLS = 0.03f;

    /** A placed tower starts this small and overshoots by this much before it settles. */
    private static final float BUILD_FROM = 0.45f;
    private static final float BUILD_OVERSHOOT = 0.1f;
    /** It is fully opaque by this share of its settling. */
    private static final float BUILD_FADE_SHARE = 0.4f;
    private static final float BUILD_DUST_TO_CELLS = 0.62f;
    private static final float BUILD_DUST_ALPHA = 0.5f;
    private static final float BUILD_DUST_STROKE_CELLS = 0.02f;
    private static final Color BUILD_DUST = new Color(0xb9bcc8);

    /** Where a head points in a still picture, and the room a tower takes in one, in cells. */
    static final double STILL_HEADING = Math.toRadians(-35);
    private static final double STILL_ROOM_CELLS = 2.0;
    private static final double DRAINED_LIGHT = 0.62;
    private static final double DRAINED_ALPHA = 0.75;
    /** A foundation sinking away shrinks by this share of its size. */
    private static final float SINK_SHRINK = 0.5f;

    private static final Map<Key, Sprite> SPRITES = new ConcurrentHashMap<>();
    /** Every shell kind's drawing at the bore's size, built once: the kinds are few and never change. */
    private static final Map<LoadedShell, List<TowerFoundations.Part>> SHELLS = shells();
    private static final Map<LoadedShell, List<TowerFoundations.Part>> BANDS = bands();
    private static final AtomicLong KEPT_PIXELS = new AtomicLong();

    private TowerSprites() {
    }

    /** What a picture shows: a look at a tier in a pose. */
    record Posture(TowerLook look, int tier, TowerPose pose) {

        /** {@code look} at {@code tier} in {@code pose} as its pictures are kept: a tier drawn, a pose step. */
        static Posture shown(TowerLook look, int tier, TowerPose pose) {
            return new Posture(look, Math.clamp(tier, 0, TowerFoundations.TIERS - 1),
                    pose.snapped(TowerFoundations.POSE_STEPS));
        }

        Posture idle() {
            return new Posture(this.look, this.tier, TowerPose.idle());
        }
    }

    /**
     * {@code layer} is a head's heading step, or the body or its front; {@code pixelSteps} is the device pixels to a
     * cell, in sixteenths, so a zoom or a HiDPI scale gets its own.
     */
    private record Key(Posture posture, int layer, int pixelSteps, SceneLight light) {
    }

    /** A picture and where the tower's centre sits in it, in device pixels. */
    private record Sprite(BufferedImage image, int centreX, int centreY) {
    }

    /** The board's transform, and whether it only scales and moves, so a picture can be placed pixel for pixel. */
    private record Pen(AffineTransform board, boolean plain, float device) {

        static Pen of(Graphics2D g2) {
            AffineTransform board = g2.getTransform();
            boolean plain = board.getShearX() == 0 && board.getShearY() == 0 && board.getScaleX() > 0
                    && Math.abs(board.getScaleX() - board.getScaleY()) < 1e-6;
            float device = plain ? Math.round((float) board.getScaleX() * DEVICE_STEPS_PER_UNIT) / DEVICE_STEPS_PER_UNIT
                    : 1f;
            return new Pen(board, plain, Math.max(device, 1f / DEVICE_STEPS_PER_UNIT));
        }
    }

    /** Opens a paint of the board; the board's one bracket calls it with the enemies' own. */
    public static void beginPaint() {
        WorkSprites.beginPaint();
    }

    /** Ends the paint {@link #beginPaint} opened: what time it left goes to pictures wanted soon. */
    public static void endPaint() {
        WorkSprites.endPaint();
    }

    /** The soft shadow a tower casts on the ground, down and to the right; it grows as a placed tower settles. */
    static void paintShadow(Graphics2D g2, TowerSpriteDraw tower, int scale, SceneLight light) {
        TowerWorks.designOf(tower.look()).ifPresentOrElse(_ -> WorkSprites.paintShadow(g2, tower, scale, light),
                () -> paintFoundationShadow(g2, tower, scale, light));
    }

    /**
     * A glow of colour {@code rgb} reaching {@code reachSteps} of a halo round the outline of {@code tower}'s work, at
     * {@code alpha}; whether it has one, since a look still on its foundation has no outline to hug.
     */
    static boolean paintGlow(Graphics2D g2, TowerSpriteDraw tower, int rgb, int reachSteps, float alpha, int scale) {
        Optional<WorkDesign> design = TowerWorks.designOf(tower.look());
        design.ifPresent(work -> WorkSprites.paintGlow(g2, tower, work, rgb, reachSteps, alpha, scale));
        return design.isPresent();
    }

    private static void paintFoundationShadow(Graphics2D g2, TowerSpriteDraw tower, int scale, SceneLight light) {
        paintFoundationShadow(g2, tower.centerX(), tower.centerY(), tower.tier(), tower.buildProgress(), scale, light);
    }

    /** What the settled shadow of a look still on its foundation of {@code tier} holds, in board pixels round its centre. */
    static Rectangle2D foundationShadowBounds(int tier, int scale) {
        double reach = TowerFoundations.footprint(tier) * scale * SHADOW_REACH;
        return new Rectangle2D.Double(-reach, -reach, 2 * reach, 2 * reach);
    }

    /** The shadow of a look still on its foundation, {@code build} of the way settled onto its cell. */
    static void paintFoundationShadow(Graphics2D g2, float x, float y, int tier, float build, int scale,
                                      SceneLight light) {
        double footprint = TowerFoundations.footprint(tier) * scale * settled(build);
        Color colour = light.shadowOf(SHADOW_ALPHA);
        if (build < 1f) {
            g2.translate(x, y);
            shadow(g2, footprint, colour);
            g2.translate(-x, -y);
        } else {
            Stamps.paint(g2, new ShadowLook(tier, scale, colour), x, y, footprint * SHADOW_REACH, g -> shadow(g, footprint, colour));
        }
    }

    private static void shadow(Graphics2D g, double footprint, Color colour) {
        g.setColor(colour);
        g.fill(new Ellipse2D.Double(footprint * 0.14 - footprint * 1.06, footprint * 0.16 - footprint * 1.02,
                footprint * 2.12, footprint * 2.04));
    }

    private record ShadowLook(int tier, int scale, Color colour) {
    }

    /**
     * The body, the head of a look that aims, and its idle lights. While its tier rises, the new foundation pushes out
     * of the old one from the centre, swelling past its size before it settles, under a flash, a ring in the new tier's
     * colour that runs out past the cell's edge, and sparks. A tower just placed grows out of its cell and settles.
     */
    public static void paint(Graphics2D g2, TowerSpriteDraw tower, int scale, SceneLight light) {
        TowerWorks.designOf(tower.look()).ifPresentOrElse(design -> paintWork(g2, tower, design, scale, light),
                () -> paintFoundation(g2, tower, scale, light));
    }

    /** A work; while a pick changes its look, the look it leaves sinks into the footing under the one that rises. */
    private static void paintWork(Graphics2D g2, TowerSpriteDraw tower, WorkDesign design, int scale, SceneLight light) {
        float change = tower.life().change();
        if (change < 1f) {
            tower.life().changedFrom().ifPresent(left -> paintSinking(g2, left, tower.tier(), tower.centerX(),
                    tower.centerY(), tower.headingRadians(), change, scale, light));
        }
        WorkSprites.paint(g2, tower, design, scale, light);
    }

    /**
     * {@code look} at {@code tier} sinking into its footing {@code gone} of the way (0 standing, 1 gone) at {@code x, y},
     * its head to {@code heading}: a tower sold, or the look a pick left.
     */
    static void paintSinking(Graphics2D g2, TowerLook look, int tier, float x, float y, double heading, float gone,
                             int scale, SceneLight light) {
        TowerWorks.designOf(look).ifPresentOrElse(
                design -> WorkSprites.paintSinking(g2, look, design, tier, x, y, heading, gone, scale, light),
                () -> paintTower(g2, Posture.shown(look, tier, TowerPose.idle()), x, y, scale, heading,
                        1f - SINK_SHRINK * gone, 1f - gone, light));
    }

    private static void paintFoundation(Graphics2D g2, TowerSpriteDraw tower, int scale, SceneLight light) {
        float build = tower.buildProgress();
        float rise = tower.riseProgress();
        if (build < 1f) {
            paintSettling(g2, tower, scale, build, light);
        } else if (rise < 1f) {
            paintRising(g2, tower, scale, rise, light);
        } else {
            paintTower(g2, tower, tower.tier(), scale, 1f, 1f, light);
        }
        if (build >= 1f) {
            TowerLightArt.paint(g2, tower, scale);
        }
    }

    /** {@code posture} still at the pen's origin, a cell a unit, its head to {@code heading}: no lights, no rise. */
    static void paint(Graphics2D g2, Posture posture, double heading) {
        TowerWorks.designOf(posture.look()).ifPresentOrElse(
                design -> WorkSprites.paintStill(g2, posture.look(), design, posture.tier(), heading, SceneLight.none()),
                () -> paintTower(g2, Posture.shown(posture.look(), posture.tier(), posture.pose()), 0f, 0f, 1, heading,
                        1f, 1f, SceneLight.none()));
    }

    /** {@code look} at {@code tier} at rest at the pen's origin, a cell a unit, its head turned as a panel shows it. */
    private static void paintStill(Graphics2D g2, TowerLook look, int tier) {
        paint(g2, new Posture(look, tier, TowerPose.idle()), STILL_HEADING);
    }

    /**
     * {@code look} at {@code tier} at rest, for a panel: centred on the pen, a cell {@code cell} wide. {@code drained}
     * takes its colour away, for a tier not reached yet.
     */
    static void paintStill(Graphics2D g2, TowerLook look, int tier, double cell, boolean drained) {
        AffineTransform pen = g2.getTransform();
        if (!drained) {
            g2.scale(cell, cell);
            paintStill(g2, look, tier);
            g2.setTransform(pen);
            return;
        }
        double device = cell * Math.max(1.0, pen.getScaleX());
        int side = (int) Math.ceil(device * STILL_ROOM_CELLS);
        BufferedImage picture = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = picture.createGraphics();
        g.translate(side / 2.0, side / 2.0);
        g.scale(device, device);
        paintStill(g, look, tier);
        g.dispose();
        drain(picture);
        g2.scale(cell / device, cell / device);
        g2.drawImage(picture, -side / 2, -side / 2, null);
        g2.setTransform(pen);
    }

    private static void drain(BufferedImage picture) {
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                int argb = picture.getRGB(x, y);
                int grey = (int) ((0.3 * ((argb >> 16) & 0xff) + 0.59 * ((argb >> 8) & 0xff) + 0.11 * (argb & 0xff))
                        * DRAINED_LIGHT);
                int alpha = (int) ((argb >>> 24) * DRAINED_ALPHA);
                picture.setRGB(x, y, alpha << 24 | grey << 16 | grey << 8 | grey);
            }
        }
    }

    private static void paintRising(Graphics2D g2, TowerSpriteDraw tower, int scale, float progress, SceneLight light) {
        float x = tower.centerX();
        float y = tower.centerY();
        Color tier = TowerLooks.tierColor(tower.look(), tower.tier());
        paintTower(g2, tower, tower.risenFrom(), scale, 1f, 1f, light);
        Shape clip = g2.getClip();
        float spread = scale * RISE_SPREAD_CELLS * progress;
        float spreadY = y - scale * RISE_SPREAD_LIFT_CELLS;
        g2.clip(new Ellipse2D.Float(x - spread, spreadY - spread, spread * 2, spread * 2));
        paintTower(g2, tower, tower.tier(), scale, 1f + RISE_SWELL * (float) Math.sin(Math.PI * progress), 1f, light);
        g2.setClip(clip);
        if (progress < RISE_FLASH_SHARE) {
            float fade = 1f - progress / RISE_FLASH_SHARE;
            float radius = scale * (float) TowerFoundations.footprint(tower.tier()) * 1.5f;
            float top = y - (float) (LIFT * TowerFoundations.of(tower.look(), tower.tier()).anchors().top() * scale * 0.5);
            TowerLightArt.glow(g2, x, top, radius, Color.WHITE, RISE_FLASH_ALPHA * fade);
        }
        float radius = scale * (RISE_RING_FROM_CELLS + (RISE_RING_TO_CELLS - RISE_RING_FROM_CELLS) * progress);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(scale * RISE_RING_STROKE_CELLS));
        g2.setColor(TowerLightArt.faded(tier, 0.9f * (1f - progress)));
        g2.draw(new Ellipse2D.Float(x - radius, y - radius, radius * 2, radius * 2));
        g2.setStroke(stroke);
        float eased = (float) Easing.out(progress);
        float reach = scale * (RISE_SPARK_FROM_CELLS + (RISE_SPARK_TO_CELLS - RISE_SPARK_FROM_CELLS) * eased);
        float climb = scale * RISE_SPARK_CLIMB_CELLS * (float) Math.sin(Math.PI * progress);
        float size = scale * RISE_SPARK_CELLS * (1f - 0.5f * progress);
        g2.setColor(TowerLightArt.faded(mixed(tier, Color.WHITE, 0.4f), 1f - progress));
        for (int i = 0; i < RISE_SPARKS; i++) {
            double bearing = 2 * Math.PI * (i + 0.5) / RISE_SPARKS;
            float sx = x + (float) Math.cos(bearing) * reach;
            float sy = y + (float) Math.sin(bearing) * reach * 0.7f - climb;
            g2.fill(new Ellipse2D.Float(sx - size, sy - size, size * 2, size * 2));
        }
    }

    private static void paintSettling(Graphics2D g2, TowerSpriteDraw tower, int scale, float progress,
                                      SceneLight light) {
        float footprint = scale * (float) TowerFoundations.footprint(tower.tier());
        float dust = footprint + (scale * BUILD_DUST_TO_CELLS - footprint) * progress;
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(scale * (BUILD_DUST_STROKE_CELLS + 0.05f * (1f - progress))));
        g2.setColor(TowerLightArt.faded(BUILD_DUST, BUILD_DUST_ALPHA * (1f - progress)));
        g2.draw(new Ellipse2D.Float(tower.centerX() - dust, tower.centerY() - dust * 0.8f, dust * 2, dust * 1.6f));
        g2.setStroke(stroke);
        paintTower(g2, tower, tower.tier(), scale, settled(progress), Math.min(1f, progress / BUILD_FADE_SHARE), light);
    }

    /** A placed tower's size as it settles: it grows quickly, runs a little past its size and comes back. */
    private static float settled(float progress) {
        if (progress >= 1f) {
            return 1f;
        }
        float eased = (float) Easing.out(progress);
        float over = BUILD_OVERSHOOT * (float) Math.sin(Math.PI * progress) * progress;
        return BUILD_FROM + (1f - BUILD_FROM) * eased + over;
    }

    private static void paintTower(Graphics2D g2, TowerSpriteDraw tower, int tier, int scale, float size, float alpha,
                                   SceneLight light) {
        paintTower(g2, Posture.shown(tower.look(), tier, tower.pose()), tower.centerX(), tower.centerY(), scale,
                tower.headingRadians(), size, alpha, light);
    }

    /** {@code shown} is as {@link Posture#shown} makes it. */
    private static void paintTower(Graphics2D g2, Posture shown, float centerX, float centerY, int scale,
                                   double heading, float size, float alpha, SceneLight light) {
        Pen pen = Pen.of(g2);
        Posture body = TowerFoundations.stillBody(shown.look()) ? shown.idle() : shown;
        place(g2, pen, sprite(body, BODY, scale, pen.device(), light), centerX, centerY, size, alpha);
        TowerFoundations.Foundation foundation = TowerFoundations.of(shown.look(), shown.tier(), shown.pose());
        if (foundation.aims()) {
            int facing = Math.floorMod((int) Math.round(heading / (2 * Math.PI) * FACINGS), FACINGS);
            place(g2, pen, sprite(shown, facing, scale, pen.device(), light), centerX, centerY, size, alpha);
        }
        if (!foundation.front().isEmpty()) {
            place(g2, pen, sprite(body, FRONT, scale, pen.device(), light), centerX, centerY, size, alpha);
        }
    }

    /** Device pixel for device pixel when the board only scales, so the picture stays as sharp as its shapes. */
    private static void place(Graphics2D g2, Pen pen, Sprite sprite, float x, float y, float size, float alpha) {
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(alpha, 0f, 1f)));
        }
        AffineTransform board = pen.board();
        if (pen.plain()) {
            long deviceX = Math.round(board.getTranslateX() + board.getScaleX() * x);
            long deviceY = Math.round(board.getTranslateY() + board.getScaleY() * y);
            g2.setTransform(new AffineTransform());
            if (size == 1f) {
                g2.drawImage(sprite.image(), (int) deviceX - sprite.centreX(), (int) deviceY - sprite.centreY(), null);
            } else {
                g2.translate(deviceX, deviceY);
                g2.scale(size, size);
                g2.drawImage(sprite.image(), -sprite.centreX(), -sprite.centreY(), null);
            }
        } else {
            g2.translate(Math.round(x), Math.round(y));
            g2.scale(size, size);
            g2.drawImage(sprite.image(), -sprite.centreX(), -sprite.centreY(), null);
        }
        g2.setTransform(board);
        g2.setComposite(composite);
    }

    private static Color mixed(Color from, Color to, float share) {
        return new Color(Math.round(from.getRed() + (to.getRed() - from.getRed()) * share),
                Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * share),
                Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * share));
    }

    // ---- pictures ------------------------------------------------------------------------------------------------

    /** {@code shown} is as {@link Posture#shown} makes it. */
    private static Sprite sprite(Posture shown, int facing, int scale, float device, SceneLight light) {
        Key key = new Key(shown, facing, Math.round(scale * device * DEVICE_STEPS_PER_UNIT), light);
        Sprite kept = SPRITES.get(key);
        if (kept != null) {
            return kept;
        }
        if (KEPT_PIXELS.get() > PIXEL_BUDGET) {
            SPRITES.clear();
            KEPT_PIXELS.set(0);
        }
        TowerFoundations.Foundation foundation = TowerFoundations.of(shown.look(), shown.tier(), shown.pose());
        List<TowerFoundations.Part> parts;
        if (facing == BODY) {
            parts = foundation.parts();
        } else if (facing == FRONT) {
            parts = foundation.front();
        } else {
            AffineTransform turn = AffineTransform.getRotateInstance(facing * 2 * Math.PI / FACINGS);
            parts = foundation.head().stream().map(part -> part.withShape(turn.createTransformedShape(part.shape())))
                    .toList();
        }
        Sprite drawn = draw(parts, scale * device, light);
        if (SPRITES.putIfAbsent(key, drawn) == null) {
            KEPT_PIXELS.addAndGet((long) drawn.image().getWidth() * drawn.image().getHeight());
        }
        return drawn;
    }

    /**
     * Paints {@code parts} as they are, with a pen in cell units that draws {@code pixels} device pixels to a cell: for
     * a drawing too rare to keep a picture of.
     */
    static void paintParts(Graphics2D g, List<TowerFoundations.Part> parts, double pixels) {
        for (TowerFoundations.Part part : parts) {
            paintPart(g, part, pixels, SceneLight.none());
        }
    }

    /**
     * A shell of {@code kind} centred at {@code x, y}, a standard shell {@code radius} pixels round: the drawing its
     * look's bore holds, scaled up.
     */
    static void paintShell(Graphics2D g2, LoadedShell kind, float x, float y, float radius) {
        paintShell(g2, kind, Optional.empty(), x, y, radius);
    }

    /** A shell as {@link #paintShell(Graphics2D, LoadedShell, float, float, float)}, banded in a payload it carries. */
    public static void paintShell(Graphics2D g2, LoadedShell kind, Optional<LoadedShell> carried, float x, float y,
                           float radius) {
        float stepped = Math.max(1, Math.round(radius * SHELL_SIZE_STEPS)) / SHELL_SIZE_STEPS;
        double toPixels = stepped / ShellTops.BORE_SHELL;
        double pixels = toPixels * Math.max(1.0, g2.getTransform().getScaleX());
        Stamps.paint(g2, new ShellLook(kind, carried, stepped), x, y, stepped * SHELL_REACH, g -> {
            g.scale(toPixels, toPixels);
            paintParts(g, SHELLS.get(kind), pixels);
            carried.ifPresent(payload -> paintParts(g, BANDS.get(payload), pixels));
        });
    }

    private record ShellLook(LoadedShell kind, Optional<LoadedShell> carried, float radius) {
    }

    private static Map<LoadedShell, List<TowerFoundations.Part>> bands() {
        Map<LoadedShell, List<TowerFoundations.Part>> bands = new EnumMap<>(LoadedShell.class);
        for (LoadedShell kind : LoadedShell.values()) {
            bands.put(kind, ShellTops.carriedBand(kind, ShellTops.BORE_SHELL));
        }
        return Collections.unmodifiableMap(bands);
    }

    private static Map<LoadedShell, List<TowerFoundations.Part>> shells() {
        Map<LoadedShell, List<TowerFoundations.Part>> shells = new EnumMap<>(LoadedShell.class);
        for (LoadedShell kind : LoadedShell.values()) {
            shells.put(kind, ShellTops.shell(kind, ShellTops.BORE_SHELL));
        }
        return Collections.unmodifiableMap(shells);
    }

    /** Draws {@code parts} into a picture, {@code pixels} device pixels to a cell. */
    private static Sprite draw(List<TowerFoundations.Part> parts, double pixels, SceneLight light) {
        Rectangle2D reach = new Rectangle2D.Double();
        boolean first = true;
        for (TowerFoundations.Part part : parts) {
            Rectangle2D bounds = part.shape().getBounds2D();
            double top = -LIFT * (part.z0() + part.height());
            double grow = part.width() / 2 + RIM;
            Rectangle2D lifted = new Rectangle2D.Double(bounds.getX() - grow, bounds.getY() + top - grow,
                    bounds.getWidth() + grow * 2, bounds.getHeight() - top - LIFT * part.z0() + grow * 2);
            if (first) {
                reach.setRect(lifted);
                first = false;
            } else {
                reach.add(lifted);
            }
        }
        int centreX = (int) Math.ceil(-reach.getMinX() * pixels) + PADDING;
        int centreY = (int) Math.ceil(-reach.getMinY() * pixels) + PADDING;
        int width = centreX + (int) Math.ceil(reach.getMaxX() * pixels) + PADDING;
        int height = centreY + (int) Math.ceil(reach.getMaxY() * pixels) + PADDING;
        BufferedImage image = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(centreX, centreY);
        g.scale(pixels, pixels);
        for (TowerFoundations.Part part : parts) {
            paintPart(g, part, pixels, light);
        }
        g.dispose();
        return new Sprite(image, centreX, centreY);
    }

    /**
     * One part: a solid one's side swept from its foot to its top a half pixel at a time, its top in the highlight,
     * then in its body tone shifted down and right inside the top, which leaves a lit rim along the top-left edge.
     */
    private static void paintPart(Graphics2D g, TowerFoundations.Part part, double pixels, SceneLight light) {
        double foot = -LIFT * part.z0();
        double top = -LIFT * (part.z0() + part.height());
        switch (part.kind()) {
            case SOLID -> {
                int steps = Math.max(1, (int) Math.ceil(Math.abs(top - foot) * pixels / 0.5));
                Tones tones = light.on(part.tones());
                g.setColor(tones.shade());
                for (int i = 0; i <= steps; i++) {
                    g.fill(moved(part.shape(), 0, foot + (top - foot) * i / steps));
                }
                Shape lid = moved(part.shape(), 0, top);
                g.setColor(tones.highlight());
                g.fill(lid);
                Shape clip = g.getClip();
                g.clip(lid);
                g.setColor(tones.body());
                g.fill(moved(lid, RIM, RIM));
                g.setClip(clip);
            }
            case FLAT -> {
                g.setColor(part.color());
                g.fill(moved(part.shape(), 0, foot));
            }
            case GLOW -> {
                Rectangle2D r = part.shape().getBounds2D();
                Color c = part.color();
                g.setPaint(new RadialGradientPaint((float) r.getCenterX(), (float) (r.getCenterY() + foot),
                        (float) (r.getWidth() / 2), new float[] {0f, 1f},
                        new Color[] {c, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
                g.fill(moved(part.shape(), 0, foot));
            }
            case LINE -> {
                g.setColor(part.color());
                g.setStroke(new BasicStroke((float) part.width(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(moved(part.shape(), 0, foot));
            }
        }
    }

    private static Shape moved(Shape shape, double dx, double dy) {
        return AffineTransform.getTranslateInstance(dx, dy).createTransformedShape(shape);
    }
}
