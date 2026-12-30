package td.ui.tower;

import td.ui.paint.SceneLight;
import td.ui.render.BeamDraw;
import td.ui.render.BlastDraw;
import td.ui.render.CaptiveDraw;
import td.ui.render.CaptivePassDraw;
import td.ui.render.DragonFireDraw;
import td.ui.render.FlameDraw;
import td.ui.render.FrostDraw;
import td.ui.render.IceFrontDraw;
import td.ui.render.IceWakeDraw;
import td.ui.render.LaneEndDraw;
import td.ui.render.LightEdgeDraw;
import td.ui.render.LitEnemyDraw;
import td.ui.render.PointedOutDraw;
import td.ui.render.RefundMarkDraw;
import td.ui.render.RifleShotDraw;
import td.ui.render.RingDraw;
import td.ui.render.ShadowDraw;
import td.ui.render.ShatterDraw;
import td.ui.render.SpellDraw;
import td.ui.render.StoneDraw;
import td.ui.render.TowerEffectDraw;
import td.ui.render.TowerGaugeDraw;
import td.ui.render.TowerLifeDraw;
import td.ui.render.TowerMomentDraw;
import td.ui.render.TracerDraw;
import td.ui.render.WardOutlineDraw;

import java.awt.Graphics2D;

/** Paints what a tower does beyond its own picture: its shots, beams, flames, spells, moments and the marks it leaves. */
public final class TowerEffectPainter {

    private final TowerStrokePainter strokes = new TowerStrokePainter();
    private final TowerMomentPainter moments = new TowerMomentPainter();
    private final SpellPainter spells = new SpellPainter();
    private final RifleShotPainter rifleShots = new RifleShotPainter();

    public void paint(Graphics2D g2, TowerEffectDraw effect, int scale, SceneLight light) {
        switch (effect) {
            case BeamDraw beam -> this.strokes.paintBeam(g2, beam);
            case LightEdgeDraw edge -> BeaconLightArt.edge(g2, edge);
            case LitEnemyDraw lit -> BeaconLightArt.litEnemy(g2, lit);
            case PointedOutDraw mark -> BeaconLightArt.pointedOut(g2, mark);
            case TracerDraw tracer -> this.strokes.paintTracer(g2, tracer);
            case StoneDraw stone -> StoneArt.paint(g2, stone);
            case ShadowDraw shadow -> ObeliskGroundArt.sundial(g2, shadow);
            case WardOutlineDraw ward -> WardLineArt.paint(g2, ward);
            case RingDraw ring -> this.strokes.paintRing(g2, ring, scale);
            case TowerLifeDraw life -> TowerLifePainter.paint(g2, life, scale, light);
            case TowerMomentDraw moment -> this.moments.paint(g2, moment, scale, light);
            case RifleShotDraw shot -> this.rifleShots.paint(g2, shot);
            case FlameDraw flame -> FlameArt.paint(g2, flame);
            case BlastDraw blast -> BlastArt.paint(g2, blast);
            case SpellDraw spell -> this.spells.paint(g2, spell, scale, light);
            case IceWakeDraw wake -> this.strokes.paintIceWake(g2, wake);
            case IceFrontDraw front -> IceFrontArt.paint(g2, front);
            case RefundMarkDraw mark -> TowerGroundPainter.paintRefundCoin(g2, mark);
            case TowerGaugeDraw gauge -> TowerGaugeArt.paint(g2, gauge, scale);
            case FrostDraw frost -> FrostArt.paint(g2, frost, scale);
            case LaneEndDraw end -> AlarmArt.laneEnd(g2, end);
            case CaptiveDraw captive -> CaptiveArt.paint(g2, captive, light);
            case CaptivePassDraw pass -> CaptivePassArt.onBoard(g2, pass, light);
            case DragonFireDraw fire -> DragonFireArt.paint(g2, fire, light);
            case ShatterDraw shatter -> ShatterArt.paint(g2, shatter);
        }
    }
}
