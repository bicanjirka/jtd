package td.ui.tower;

import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.PrismMark;
import td.tower.Tower;
import td.tower.beacon.BeaconTower;
import td.tower.beacon.PrismArc;
import td.tower.beacon.RevealedEnemy;
import td.tower.beacon.SpotlightPick;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.BeamDraw;
import td.ui.render.EffectLook;
import td.ui.render.LightArc;
import td.ui.render.LightEdgeDraw;
import td.ui.render.LitEnemyDraw;
import td.ui.render.MarkerLook;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Builds what a Beacon shows: its reveal rays, its Spotlight's beam from the lantern's lit pane in the pick's colour,
 * its Watchman's beam on the tower it watches over, the edge of its light as it stirs and the enemies standing in it.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class BeaconEffectFrameBuilder {

    private static final int REVEAL_RAY_TICKS = MomentLength.LONG.ticks();
    private static final float REVEAL_RAY_WIDTH_CELLS = 0.04f;
    private static final float SPOTLIGHT_WIDTH_CELLS = 0.3f;
    /** The Watchman's beam, wider at the tower than the Spotlight's at an enemy, as a tower is wider. */
    private static final float WATCH_BEAM_WIDTH_CELLS = 0.55f;
    /** How long the light's edge shows when it stirs, and how far inside it an enemy is fully lit, in cells. */
    private static final float LIGHT_STIR_TICKS = Math.round(1.5f * TickRate.TICKS_PER_SECOND);
    private static final float LIT_ENEMY_EDGE_CELLS = 0.3f;
    private static final float LIT_ENEMY_PHASE = 1.3f;
    /** Past this many lit enemies in a frame, each is drawn with its pool and rim alone. */
    private static final int LIT_ENEMY_DETAIL_LIMIT = 24;

    private final SharedEffectFrameBuilder frame;
    private final GameWorld world;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final double animationSeconds;
    /** The enemies a light has lit this frame, so overlapping lights light one once; membership only. */
    private final Set<EnemyMob> litDrawn = Collections.newSetFromMap(new IdentityHashMap<>());

    BeaconEffectFrameBuilder(SharedEffectFrameBuilder frame, GameWorld world) {
        this.frame = frame;
        this.world = world;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
        this.animationSeconds = frame.animationSeconds();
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
                this.frame.add(new BeamDraw(EffectLook.REVEAL_RAY, lanternX, lanternY, (float) enemy.getX(),
                        (float) enemy.getY(), this.scale * REVEAL_RAY_WIDTH_CELLS, 1f - progress));
            }
        }
        Optional<EffectLook> spotlight = spotlightOf(beacon.spotlightPick());
        Optional<EnemyMob> held = beacon.heldEnemy();
        if (spotlight.isPresent() && held.isPresent()) {
            EnemyMob enemy = held.get();
            double heading = Math.atan2(enemy.getY() - tower.getY(), enemy.getX() - tower.getX());
            Vec2 pane = anchors.muzzleAt(tower.getX(), tower.getY(), this.scale, heading);
            this.frame.add(BeamDraw.solid(spotlight.get(), (float) pane.x(), (float) pane.y(), (float) enemy.getX(),
                    (float) enemy.getY(), this.scale * SPOTLIGHT_WIDTH_CELLS));
        }
        Optional<Tower> watched = beacon.watchedTower();
        if (watched.isPresent()) {
            Tower over = watched.get();
            double heading = Math.atan2(over.getY() - tower.getY(), over.getX() - tower.getX());
            Vec2 pane = anchors.muzzleAt(tower.getX(), tower.getY(), this.scale, heading);
            this.frame.add(BeamDraw.solid(EffectLook.WATCH_BEAM, (float) pane.x(), (float) pane.y(), over.getX(),
                    over.getY(), this.scale * WATCH_BEAM_WIDTH_CELLS));
        }
        this.lightEdge(tower, beacon);
        this.litEnemies(tower, beacon);
    }

    /** The colour of the beam of a Spotlight pick: none without one. */
    private static Optional<EffectLook> spotlightOf(SpotlightPick pick) {
        return switch (pick) {
            case SEARCHLIGHT -> Optional.of(EffectLook.SPOTLIGHT);
            case LAST_LIGHT -> Optional.of(EffectLook.SPOTLIGHT_EMBER);
            case RINGLEADER -> Optional.of(EffectLook.SPOTLIGHT_GOLD);
            case NONE -> Optional.empty();
        };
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

    /** Every enemy standing in the light, lit from the top left; with Prism the light splits into its marks. */
    private void litEnemies(Tower tower, BeaconTower beacon) {
        List<EnemyMob> inside = beacon.enemiesInLight();
        if (inside.isEmpty()) {
            return;
        }
        List<MarkerLook> fringe = fringeOf(beacon.prismArcs());
        float edge = LIT_ENEMY_EDGE_CELLS * this.scale;
        int index = 0;
        for (EnemyMob enemy : inside) {
            double dx = enemy.getX() - tower.getX();
            double dy = enemy.getY() - tower.getY();
            float depth = (tower.getRangeReal() - (float) Math.sqrt(dx * dx + dy * dy)) / edge;
            float light = Math.clamp(depth, 0f, 1f);
            if (light > 0f && !enemy.isDead() && !enemy.isHidden() && this.litDrawn.add(enemy)) {
                this.frame.addAt(new LitEnemyDraw((float) enemy.getX(), (float) enemy.getY(), this.scale,
                        light * light * (3f - 2f * light), (float) this.animationSeconds, index * LIT_ENEMY_PHASE, fringe,
                        this.litDrawn.size() > LIT_ENEMY_DETAIL_LIMIT),
                        EnemyFrameBuilder.bodyOf(enemy, this.interpolationAlpha).row());
            }
            index++;
        }
    }

    /** The look of each mark among {@code arcs}, once, in the marks' own order. */
    private static List<MarkerLook> fringeOf(List<PrismArc> arcs) {
        if (arcs.isEmpty()) {
            return List.of();
        }
        Set<PrismMark> marks = EnumSet.noneOf(PrismMark.class);
        for (PrismArc arc : arcs) {
            marks.add(arc.mark());
        }
        List<MarkerLook> fringe = new ArrayList<>(marks.size());
        for (PrismMark mark : marks) {
            fringe.add(markLook(mark));
        }
        return List.copyOf(fringe);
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
