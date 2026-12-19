package td.ui.render;

/**
 * What a tower sends or does for a moment, and what moves round it (the nest, birds, a flame, a casing, steam): all of
 * a tower that is not its kept picture.
 */
public sealed interface TowerEffectDraw extends BoardDraw permits TowerLifeDraw, BeamDraw, RingDraw,
        ShadowDraw, WardOutlineDraw, IceWakeDraw, RefundMarkDraw, TracerDraw, StoneDraw,
        TowerMomentDraw, BulletDraw, LaserDraw, ExecutionDraw, FlameDraw, BlastDraw, SpellDraw, LightEdgeDraw,
        LitEnemyDraw, TowerGaugeDraw, FrostDraw, AlarmBellDraw, LaneEndDraw, CaptiveDraw {
}
