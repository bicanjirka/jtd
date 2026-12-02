package td.ui.tower;

import td.ui.paint.CashMark;
import td.ui.paint.SceneLight;
import td.ui.render.BeamDraw;
import td.ui.render.BlastDraw;
import td.ui.render.BulletDraw;
import td.ui.render.CannonballDraw;
import td.ui.render.ExecutionDraw;
import td.ui.render.FlameDraw;
import td.ui.render.IceWakeDraw;
import td.ui.render.LaserDraw;
import td.ui.render.LightEdgeDraw;
import td.ui.render.LitEnemyDraw;
import td.ui.render.RefundMarkDraw;
import td.ui.render.RingDraw;
import td.ui.render.ShadowDraw;
import td.ui.render.SpellDraw;
import td.ui.render.SplashDraw;
import td.ui.render.TowerEffectDraw;
import td.ui.render.TowerLifeDraw;
import td.ui.render.TowerMomentDraw;
import td.ui.render.TowerStatusDraw;
import td.ui.render.TracerDraw;
import td.ui.render.WardOutlineDraw;

import java.awt.Graphics2D;

/** Paints what a tower does beyond its own picture: its shots, beams, flames, spells, moments and the marks it leaves. */
public final class TowerEffectPainter {

    private final ProjectilePainter projectiles;
    private final TowerStrokePainter strokes = new TowerStrokePainter();
    private final TowerMomentPainter moments = new TowerMomentPainter();
    private final SpellPainter spells = new SpellPainter();

    /** {@code projectiles} paints a Burst's stones and splashes, as it paints every shell in flight. */
    public TowerEffectPainter(ProjectilePainter projectiles) {
        this.projectiles = projectiles;
    }

    public void paint(Graphics2D g2, TowerEffectDraw effect, int scale, SceneLight light) {
        switch (effect) {
            case BeamDraw beam -> this.strokes.paintBeam(g2, beam);
            case LightEdgeDraw edge -> BeaconLightArt.edge(g2, edge);
            case LitEnemyDraw lit -> BeaconLightArt.litEnemy(g2, lit);
            case TracerDraw tracer -> this.strokes.paintTracer(g2, tracer);
            case CannonballDraw stone -> this.projectiles.paintShell(g2, stone, scale, light);
            case SplashDraw splash -> this.projectiles.paintFilledCircle(g2, splash.look(), splash.centerX(),
                    splash.centerY(), splash.radius());
            case ShadowDraw shadow -> ObeliskGroundArt.sundial(g2, shadow);
            case WardOutlineDraw ward -> ObeliskGroundArt.wardOutline(g2, ward);
            case RingDraw ring -> this.strokes.paintRing(g2, ring, scale);
            case TowerLifeDraw life -> TowerLifePainter.paint(g2, life, scale, light);
            case TowerMomentDraw moment -> this.moments.paint(g2, moment);
            case BulletDraw bullet -> SniperShotArt.bullet(g2, bullet);
            case LaserDraw laser -> SniperShotArt.laser(g2, laser);
            case ExecutionDraw execution -> SniperHitArt.execution(g2, execution);
            case FlameDraw flame -> FlameArt.paint(g2, flame, light);
            case BlastDraw blast -> BlastArt.paint(g2, blast, light);
            case SpellDraw spell -> this.spells.paint(g2, spell, scale, light);
            case IceWakeDraw wake -> this.strokes.paintIceWake(g2, wake);
            case TowerStatusDraw status -> this.strokes.paintTowerStatus(g2, status);
            case RefundMarkDraw mark -> CashMark.paint(g2, mark.x(), mark.y(), mark.height());
        }
    }
}
