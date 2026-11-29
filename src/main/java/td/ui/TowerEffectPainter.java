package td.ui;

import td.ui.render.BeamDraw;
import td.ui.render.BlastDraw;
import td.ui.render.BulletDraw;
import td.ui.render.CannonballDraw;
import td.ui.render.ExecutionDraw;
import td.ui.render.FlameDraw;
import td.ui.render.FlockDraw;
import td.ui.render.IceWakeDraw;
import td.ui.render.LaserDraw;
import td.ui.render.LightEdgeDraw;
import td.ui.render.LitEnemyDraw;
import td.ui.render.NestDraw;
import td.ui.render.Palette;
import td.ui.render.RefundMarkDraw;
import td.ui.render.RingDraw;
import td.ui.render.ShadowDraw;
import td.ui.render.SpellDraw;
import td.ui.render.SplashDraw;
import td.ui.render.StreamDraw;
import td.ui.render.TowerEffectDraw;
import td.ui.render.TowerMomentDraw;
import td.ui.render.TowerStatusDraw;
import td.ui.render.TracerDraw;
import td.ui.render.WardOutlineDraw;

import java.awt.Graphics2D;

/** Paints what a tower does beyond its own picture: its shots, beams, flames, spells, moments and the marks it leaves. */
final class TowerEffectPainter {

    private final TowerStrokePainter strokes;
    private final TowerMomentPainter moments;
    private final SpellPainter spells;
    private final ProjectilePainter projectiles;

    TowerEffectPainter(TowerStrokePainter strokes, TowerMomentPainter moments, SpellPainter spells,
            ProjectilePainter projectiles) {
        this.strokes = strokes;
        this.moments = moments;
        this.spells = spells;
        this.projectiles = projectiles;
    }

    void paint(Graphics2D g2, TowerEffectDraw effect) {
        switch (effect) {
            case BeamDraw beam -> this.strokes.paintBeam(g2, beam);
            case LightEdgeDraw edge -> BeaconLightArt.edge(g2, edge);
            case LitEnemyDraw lit -> BeaconLightArt.litEnemy(g2, lit);
            case TracerDraw tracer -> this.strokes.paintTracer(g2, tracer);
            case CannonballDraw stone -> this.projectiles.paintShell(g2, stone);
            case SplashDraw splash -> this.projectiles.paintFilledCircle(g2, splash.palette(), splash.centerX(),
                    splash.centerY(), splash.radius());
            case ShadowDraw shadow -> TowerMomentArt.sundial(g2, shadow, Java2DFrameRenderer.colorFor(Palette.TOWER_SUNDIAL),
                    Java2DFrameRenderer.colorFor(Palette.TOWER_SUNDIAL_UMBRA));
            case WardOutlineDraw ward -> this.strokes.paintWardOutline(g2, ward);
            case RingDraw ring -> this.strokes.paintRing(g2, ring);
            case StreamDraw stream -> this.strokes.paintStream(g2, stream);
            case NestDraw nest -> TowerLifeArt.nest(g2, nest);
            case FlockDraw flock -> TowerLifeArt.birds(g2, flock);
            case TowerMomentDraw moment -> this.moments.paint(g2, moment);
            case BulletDraw bullet -> SniperShotArt.bullet(g2, bullet);
            case LaserDraw laser -> SniperShotArt.laser(g2, laser);
            case ExecutionDraw execution -> SniperShotArt.execution(g2, execution);
            case FlameDraw flame -> FlameArt.paint(g2, flame);
            case BlastDraw blast -> BlastArt.paint(g2, blast);
            case SpellDraw spell -> this.spells.paint(g2, spell);
            case IceWakeDraw wake -> this.strokes.paintIceWake(g2, wake);
            case TowerStatusDraw status -> this.strokes.paintTowerStatus(g2, status);
            case RefundMarkDraw mark -> CashMark.paint(g2, mark.x(), mark.y(), mark.height());
        }
    }
}
