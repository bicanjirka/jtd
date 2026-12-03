package td.ui.board;

import td.ui.enemy.EnemySprites;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.Stamps;
import td.ui.render.BoardLightDraw;
import td.ui.render.EffectLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyEmissionDraw;
import td.ui.render.EnemyFadeDraw;
import td.ui.render.RenderFrame;
import td.ui.render.TowerSpriteDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Paints a Nuke's light: light, not paint. What stands near the blast throws a shadow away from it under the scene and
 * takes a rim lit toward it over the scene; what stands at the blast is blinded to a silhouette; then the light lies
 * over the board, white-hot at the blast and falling off to a gentle brightening. Its pictures are kept, so a frame
 * places the light whole and fills the board once.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class BoardLightPainter {

    /** Only what stands this close to the blast, in cells, takes its rim and throws its shadow, and only so many. */
    private static final float NEAR_CELLS = BoardLightClock.FALLOFF_CELLS;
    private static final int MOST_NEAR = 24;
    /** Where the light blinds, in cells: what stands there shows as a dark figure. */
    private static final float BLIND_CELLS = 1.5f;
    private static final float SILHOUETTE_ALPHA = 0.75f;
    private static final float RIM_ALPHA = 0.9f;
    private static final float SHADOW_ALPHA = 0.45f;
    /** A thrown shadow: how long against what throws it, how wide against its length, and the bearings it is kept at. */
    private static final float SHADOW_LENGTH = 1.8f;
    private static final float SHADOW_WIDTH = 0.36f;
    private static final int SHADOW_BEARINGS = 16;
    /** How big what throws a shadow is, in cells: a tower's footing, and an enemy as a share of its body radius. */
    private static final float TOWER_SIZE = 0.9f;
    private static final float ENEMY_SIZE_RADII = 1.4f;

    private record LightLook(int scale) {
    }

    private record ShadowLook(int bearing, int sizeSteps) {
    }

    /**
     * One thing standing near the blast: where its foot is, how big, and how dark a shadow it throws, 1 for a solid
     * thing at the blast.
     */
    private record Near(float x, float y, float size, float darkness) {
    }

    private BoardLightPainter() {
    }

    /** The shadows thrown away from the blast, painted on the ground before what throws them. */
    static void paintShadows(Graphics2D g2, RenderFrame frame) {
        frame.boardFlash().ifPresent(light -> {
            Color shadow = EffectLooks.color(EffectLook.NUKE_THROWN_SHADOW);
            Composite composite = g2.getComposite();
            for (Near near : nearBlast(frame, light)) {
                double away = Math.atan2(near.y() - light.y(), near.x() - light.x());
                int bearing = Math.floorMod(Math.round((float) (away / (2 * Math.PI) * SHADOW_BEARINGS)), SHADOW_BEARINGS);
                int sizeSteps = Math.max(1, Math.round(near.size() * 4));
                float length = sizeSteps / 4f * SHADOW_LENGTH;
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                        Math.min(1f, SHADOW_ALPHA * light.strength() * near.darkness())));
                Stamps.paint(g2, new ShadowLook(bearing, sizeSteps), near.x(), near.y(), length,
                        g -> thrown(g, bearing, length, shadow));
            }
            g2.setComposite(composite);
        });
    }

    /** The rims and silhouettes of what stands near the blast, and the light over the board, over the scene. */
    static void paintLight(Graphics2D g2, RenderFrame frame) {
        frame.boardFlash().ifPresent(light -> {
            Composite composite = g2.getComposite();
            Color dark = EffectLooks.color(EffectLook.NUKE_THROWN_SHADOW);
            float reach = NEAR_CELLS * frame.scale();
            for (EnemyBodyDraw body : bodiesNear(frame, light)) {
                float solid = 1f - body.cloakProgress();
                double toward = Math.atan2(light.y() - body.y(), light.x() - body.x());
                float share = (float) Math.hypot(body.x() - light.x(), body.y() - light.y()) / reach;
                EnemySprites.paintLit(g2, body, toward,
                        RIM_ALPHA * light.strength() * (1f - share * share) * solid);
                float cells = share * NEAR_CELLS;
                if (cells < BLIND_CELLS) {
                    g2.setColor(ColorAlpha.withAlpha(dark,
                            Math.round(255 * SILHOUETTE_ALPHA * light.strength() * solid * (1 - cells / BLIND_CELLS))));
                    g2.fill(EnemySprites.silhouette(body));
                }
            }
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                    Math.min(1f, BoardLightClock.farShare() * light.strength())));
            g2.setColor(EffectLooks.color(EffectLook.NUKE_LIGHT));
            g2.fillRect(0, 0, frame.maxX() + 1, frame.maxY() + 1);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, light.strength())));
            float falloff = BoardLightClock.FALLOFF_CELLS * frame.scale();
            Stamps.paint(g2, new LightLook(frame.scale()), light.x(), light.y(), falloff, g -> falloff(g, falloff));
            g2.setComposite(composite);
        });
    }

    /** Up to {@link #MOST_NEAR} towers and enemy bodies standing near the blast, each with how near, 1 at the blast. */
    private static List<Near> nearBlast(RenderFrame frame, BoardLightDraw light) {
        float reach = NEAR_CELLS * frame.scale();
        List<Near> near = new ArrayList<>();
        for (TowerSpriteDraw tower : frame.towerSprites()) {
            add(near, tower.centerX(), tower.centerY(), TOWER_SIZE * frame.scale(), 1f, light, reach);
        }
        for (EnemyBodyDraw body : bodiesNear(frame, light)) {
            add(near, body.x(), body.y(), ENEMY_SIZE_RADII * body.scale(), 1f - body.cloakProgress(), light, reach);
        }
        return near;
    }

    /** Up to {@link #MOST_NEAR} enemy bodies standing near the blast. */
    private static List<EnemyBodyDraw> bodiesNear(RenderFrame frame, BoardLightDraw light) {
        float reach = NEAR_CELLS * frame.scale();
        List<EnemyBodyDraw> near = new ArrayList<>();
        for (EnemyDraw enemy : frame.enemies()) {
            switch (enemy) {
                case EnemyBodyDraw body -> {
                    if (near.size() < MOST_NEAR && Math.hypot(body.x() - light.x(), body.y() - light.y()) < reach) {
                        near.add(body);
                    }
                }
                case EnemyFadeDraw _, EnemyEmissionDraw _ -> {
                }
            }
        }
        return near;
    }

    /** {@code solid} is how much of the thing is seen: a cloaked enemy throws as faint a shadow as it shows. */
    private static void add(List<Near> near, float x, float y, float size, float solid, BoardLightDraw light,
            float reach) {
        float distance = (float) Math.hypot(x - light.x(), y - light.y());
        if (near.size() < MOST_NEAR && distance < reach) {
            float share = distance / reach;
            near.add(new Near(x, y, size, (1f - share * share) * solid));
        }
    }

    /** A shadow lying from its thrower's foot away along {@code bearing}, {@code length} pixels long. */
    private static void thrown(Graphics2D g, int bearing, float length, Color shadow) {
        g.rotate(bearing * 2 * Math.PI / SHADOW_BEARINGS);
        g.setColor(shadow);
        g.fill(new Ellipse2D.Float(0f, -length * SHADOW_WIDTH / 2, length, length * SHADOW_WIDTH));
    }

    /**
     * The light's falloff above the even brightening the board's fill gives: white at the blast, the light's colour
     * further out, gone where the falloff ends.
     */
    private static void falloff(Graphics2D g, float reach) {
        float[] shares = BoardLightClock.falloffShares();
        float far = BoardLightClock.farShare();
        Color tone = EffectLooks.color(EffectLook.NUKE_LIGHT);
        Color[] colors = new Color[shares.length];
        for (int i = 0; i < shares.length; i++) {
            Color at = i == 0 ? Color.WHITE : tone;
            colors[i] = ColorAlpha.withAlpha(at, Math.round(255 * Math.max(0f, (shares[i] - far) / (1 - far))));
        }
        g.setPaint(new RadialGradientPaint(0f, 0f, reach, BoardLightClock.falloffStops(), colors));
        g.fill(new Ellipse2D.Float(-reach, -reach, reach * 2, reach * 2));
    }
}
