package td.ui.tower;

import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.PrismMark;
import td.tower.Tower;
import td.tower.beacon.BeaconTower;
import td.tower.beacon.PrismArc;
import td.tower.beacon.RevealedEnemy;
import td.tower.beacon.ThrownLight;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.BeamDraw;
import td.ui.render.BeamLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.LightArc;
import td.ui.render.LightEdgeDraw;
import td.ui.render.LitEnemyDraw;
import td.ui.render.MarkerLook;
import td.ui.render.PointedOutDraw;
import td.ui.render.ThrownLightDraw;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Builds what a Beacon shows: its reveal rays, its Spotlight's beam from the lantern's lit pane,
 * its Watchman's beam on the tower it watches over, the edge of its light as it stirs and the enemies standing in it.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class BeaconEffectFrameBuilder {

    private static final int REVEAL_RAY_TICKS = MomentLength.LONG.ticks();
    private static final float REVEAL_RAY_WIDTH_CELLS = 0.04f;
    private static final float SPOTLIGHT_WIDTH_CELLS = 0.3f;
    /** The Spotlight's beam stops this many of its enemy's radii short of its middle, on the body's near edge. */
    private static final float HELD_BODY_EDGE = 0.8f;
    /** The Watchman's beam, wider at the tower than the Spotlight's at an enemy, as a tower is wider. */
    private static final float WATCH_BEAM_WIDTH_CELLS = 0.55f;
    /** How long the light's edge shows when it stirs, and how far inside it an enemy is fully lit, in cells. */
    private static final float LIGHT_STIR_TICKS = Math.round(1.5f * TickRate.TICKS_PER_SECOND);
    private static final float LIT_ENEMY_EDGE_CELLS = 0.3f;
    /** A thrown light lands over this long, and goes out over the last this long of its time. */
    private static final int THROWN_LANDS_TICKS = MomentLength.LONG.ticks();
    private static final int THROWN_OUT_TICKS = MomentLength.LONG.ticks();

    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    /** The enemies a light has lit this frame, so overlapping lights light one once; membership only. */
    private final Set<EnemyMob> litDrawn = Collections.newSetFromMap(new IdentityHashMap<>());

    private boolean pointedOutDrawn = false;

    BeaconEffectFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world) {
        this.frame = frame;
        this.world = world;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
    }

    void add(Tower tower, BeaconTower beacon) {
        TowerAnchors anchors = TowerAnchors.of(TowerLook.BEACON,
                tower.upgradeTree().highestOpenTier(tower, this.world), TowerPose.idle());
        Vec2 lantern = anchors.muzzleAt(tower.getX(), tower.getY(), this.scale, 0);
        float lanternX = tower.getX();
        float lanternY = (float) lantern.y();
        for (RevealedEnemy reveal : beacon.reveals()) {
            float progress = (this.gameTime - reveal.atTick() + (float) this.interpolationAlpha) / REVEAL_RAY_TICKS;
            if (progress >= 0f && progress < 1f) {
                EnemyMob enemy = reveal.enemy();
                this.frame.add(new BeamDraw(BeamLook.REVEAL_RAY, lanternX, lanternY, (float) enemy.getX(),
                        (float) enemy.getY(), this.scale * REVEAL_RAY_WIDTH_CELLS, 1f - progress));
            }
        }
        Optional<EnemyMob> held = beacon.heldEnemy();
        if (held.isPresent()) {
            EnemyMob enemy = held.get();
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy, this.interpolationAlpha);
            double heading = beacon.lanternRadiansAt(tower.isFrozen() ? 1.0 : this.interpolationAlpha);
            Vec2 pane = anchors.muzzleAt(tower.getX(), tower.getY(), this.scale, heading);
            float dx = body.x() - (float) pane.x();
            float dy = body.y() - (float) pane.y();
            float length = (float) Math.hypot(dx, dy);
            float shortBy = length > 0f ? Math.min(1f, body.scale() * HELD_BODY_EDGE / length) : 0f;
            this.frame.add(BeamDraw.solid(BeamLook.SPOTLIGHT, (float) pane.x(), (float) pane.y(), body.x() - dx * shortBy,
                    body.y() - dy * shortBy, this.scale * SPOTLIGHT_WIDTH_CELLS));
        }
        Optional<Tower> watched = beacon.watchedTower();
        if (watched.isPresent()) {
            Tower over = watched.get();
            double heading = Math.atan2(over.getY() - tower.getY(), over.getX() - tower.getX());
            Vec2 pane = anchors.muzzleAt(tower.getX(), tower.getY(), this.scale, heading);
            this.frame.add(BeamDraw.solid(BeamLook.WATCH, (float) pane.x(), (float) pane.y(), over.getX(),
                    over.getY(), this.scale * WATCH_BEAM_WIDTH_CELLS));
        }
        this.lightEdge(tower, beacon);
        Optional<ThrownLight> thrown = beacon.lightfall().thrown();
        if (thrown.isPresent()) {
            this.thrownLight(thrown.get(), lanternX, lanternY);
        }
        this.litEnemies(tower, beacon);
        if (beacon.hasSpotlight() && !this.pointedOutDrawn) {
            this.pointedOutDrawn = true;
            this.pointedOut();
        }
    }

    /** The mark on the enemy the player points out, in the light or not, so the order shows wherever it walks. */
    private void pointedOut() {
        Optional<EnemyMob> enemy = this.world.enemySelection().pointedOut();
        if (enemy.isPresent() && !enemy.get().isDead()) {
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy.get(), this.interpolationAlpha);
            this.frame.addOn(enemy.get(), body, new PointedOutDraw(body.x(), body.y(), body.scale()));
        }
    }

    /** A light Lightfall threw from the lantern at ({@code lanternX}, {@code lanternY}): landing, standing, going out. */
    private void thrownLight(ThrownLight light, float lanternX, float lanternY) {
        float now = this.gameTime + (float) this.interpolationAlpha;
        float lasts = Math.max(1, light.endsAt() - light.landedAt());
        float landed = Math.clamp((now - light.landedAt()) / THROWN_LANDS_TICKS, 0f, 1f);
        float left = Math.clamp((light.endsAt() - now) / lasts, 0f, 1f);
        float out = Math.clamp(1f - (light.endsAt() - now) / THROWN_OUT_TICKS, 0f, 1f);
        this.frame.add(new ThrownLightDraw((float) light.at().x(), (float) light.at().y(), light.radius(), lanternX,
                lanternY, landed, left, out));
    }

    /** The edge of the light, for a moment each time it stirs: the Beacon is built, or what it lights changes. */
    private void lightEdge(Tower tower, BeaconTower beacon) {
        OptionalInt stirred = beacon.stirredAt();
        if (stirred.isEmpty()) {
            return;
        }
        float progress = (this.gameTime - stirred.getAsInt() + (float) this.interpolationAlpha) / LIGHT_STIR_TICKS;
        if (progress < 0f || progress >= 1f) {
            return;
        }
        List<LightArc> arcs = new ArrayList<>();
        for (PrismArc arc : beacon.prismArcs()) {
            arcs.add(new LightArc(arc.angleRadians(), markLook(arc.mark())));
        }
        this.frame.add(new LightEdgeDraw(tower.getX(), tower.getY(), tower.getRangeReal(), progress, List.copyOf(arcs)));
    }

    /**
     * Every enemy standing in the light, in a pool that leans toward the Beacon; the one its Spotlight holds, in the
     * Spotlight's own spot as well.
     */
    private void litEnemies(Tower tower, BeaconTower beacon) {
        Optional<EnemyMob> held = beacon.heldEnemy();
        List<EnemyMob> inside = beacon.enemiesInLight();
        if (inside.isEmpty()) {
            return;
        }
        float edge = LIT_ENEMY_EDGE_CELLS * this.scale;
        Optional<ThrownLight> thrown = beacon.lightfall().thrown();
        for (EnemyMob enemy : inside) {
            double dx = enemy.getX() - tower.getX();
            double dy = enemy.getY() - tower.getY();
            float depth = (tower.getRangeReal() - (float) Math.sqrt(dx * dx + dy * dy)) / edge;
            if (thrown.isPresent()) {
                ThrownLight light = thrown.get();
                double tx = enemy.getX() - light.at().x();
                double ty = enemy.getY() - light.at().y();
                float thrownDepth = (light.radius() - (float) Math.sqrt(tx * tx + ty * ty)) / edge;
                if (thrownDepth > depth) {
                    depth = thrownDepth;
                    dx = tx;
                    dy = ty;
                }
            }
            float light = Math.clamp(depth, 0f, 1f);
            if (light > 0f && !enemy.isDead() && !enemy.isHidden() && this.litDrawn.add(enemy)) {
                EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy, this.interpolationAlpha);
                boolean mine = held.isPresent() && held.get() == enemy;
                this.frame.addOn(enemy, body, new LitEnemyDraw(body.x(), body.y(), body.scale(), light * light * (3f - 2f * light),
                        (float) Math.atan2(-dy, -dx), mine));
            }
        }
    }

    /** The look of the mark a Prism carries. */
    static MarkerLook markLook(PrismMark mark) {
        return switch (mark) {
            case SUNDER -> MarkerLook.SUNDERED;
            case CRACK -> MarkerLook.CRACKED;
            case UNRAVEL -> MarkerLook.UNRAVELED;
            case SINGE -> MarkerLook.SINGED;
            case VULNERABLE -> MarkerLook.VULNERABLE;
            case TOLL -> MarkerLook.TOLL;
        };
    }
}
