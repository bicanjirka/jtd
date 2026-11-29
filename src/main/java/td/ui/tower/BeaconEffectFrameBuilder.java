package td.ui.tower;

import td.enemy.EnemyMob;
import td.tower.PrismMark;
import td.tower.Tower;
import td.tower.beacon.BeaconTower;
import td.tower.beacon.PrismArc;
import td.tower.beacon.RevealedEnemy;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.BeamDraw;
import td.ui.render.EffectLook;
import td.ui.render.LightArc;
import td.ui.render.LightEdgeDraw;
import td.ui.render.LitEnemyDraw;
import td.ui.render.MarkerLook;
import td.ui.render.TowerStatusDraw;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Builds what a Beacon shows: its reveal rays and spotlight, the edge of its light as it stirs, the enemies standing in
 * it and the marks on the towers it lights.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class BeaconEffectFrameBuilder {

    /** How far above its cell's centre the Beacon's lantern hangs, where its rays start. */
    private static final float LANTERN_LIFT_CELLS = 0.4f;
    private static final int REVEAL_RAY_TICKS = MomentLength.LONG.ticks();
    private static final float REVEAL_RAY_WIDTH_CELLS = 0.04f;
    private static final float SPOTLIGHT_WIDTH_CELLS = 0.3f;
    /** How long the light's edge shows when it stirs, and how far inside it an enemy is fully lit, in cells. */
    private static final float LIGHT_STIR_TICKS = Math.round(1.5f * TickRate.TICKS_PER_SECOND);
    private static final float LIT_ENEMY_EDGE_CELLS = 0.3f;
    private static final float LIT_ENEMY_PHASE = 1.3f;
    /** Past this many lit enemies in a frame, each is drawn with its pool and rim alone. */
    private static final int LIT_ENEMY_DETAIL_LIMIT = 24;

    private final SharedEffectFrameBuilder frame;
    private final TowerSelection selection;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final double animationSeconds;
    /** The enemies a light has lit this frame, so overlapping lights light one once; membership only. */
    private final Set<EnemyMob> litDrawn = Collections.newSetFromMap(new IdentityHashMap<>());

    BeaconEffectFrameBuilder(SharedEffectFrameBuilder frame, TowerSelection selection) {
        this.frame = frame;
        this.selection = selection;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
        this.animationSeconds = frame.animationSeconds();
    }

    void add(Tower tower, BeaconTower beacon) {
        float lanternX = tower.getX();
        float lanternY = tower.getY() - this.scale * LANTERN_LIFT_CELLS;
        for (RevealedEnemy reveal : beacon.reveals()) {
            float progress = (this.gameTime - reveal.atTick() + (float) this.interpolationAlpha) / REVEAL_RAY_TICKS;
            if (progress >= 0f && progress < 1f) {
                EnemyMob enemy = reveal.enemy();
                this.frame.add(new BeamDraw(EffectLook.REVEAL_RAY, lanternX, lanternY, (float) enemy.getX(),
                        (float) enemy.getY(), this.scale * REVEAL_RAY_WIDTH_CELLS, 1f - progress));
            }
        }
        beacon.heldEnemy().ifPresent(enemy -> this.frame.add(BeamDraw.solid(EffectLook.SPOTLIGHT, lanternX,
                lanternY, (float) enemy.getX(), (float) enemy.getY(), this.scale * SPOTLIGHT_WIDTH_CELLS)));
        this.lightEdge(tower, beacon);
        this.litEnemies(tower, beacon);
        if (this.selection.isOn(tower)) {
            for (Tower lit : beacon.litTowers()) {
                this.frame.add(new TowerStatusDraw(MarkerLook.LIT, lit.getBoardX() + this.scale * 0.15f,
                        lit.getBoardY() + this.scale * 0.85f, this.scale * TowerEffectFrameBuilder.STATUS_MARKER_SCALE_FRACTION));
            }
        }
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
        List<LightArc> arcs = beacon.prismArcs().stream()
                .map(arc -> new LightArc(arc.angleRadians(), markLook(arc.mark()))).toList();
        this.frame.add(new LightEdgeDraw(tower.getX(), tower.getY(), tower.getRangeReal(), progress, arcs));
    }

    /** Every enemy standing in the light, lit from the top left; with Prism the light splits into its marks. */
    private void litEnemies(Tower tower, BeaconTower beacon) {
        List<EnemyMob> inside = beacon.enemiesInLight();
        if (inside.isEmpty()) {
            return;
        }
        List<MarkerLook> fringe = beacon.prismArcs().stream().map(PrismArc::mark).distinct()
                .sorted(Comparator.naturalOrder()).map(BeaconEffectFrameBuilder::markLook).toList();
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
                        EnemyFrameBuilder.bodyOf(enemy, this.interpolationAlpha).y());
            }
            index++;
        }
    }

    private static MarkerLook markLook(PrismMark mark) {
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
