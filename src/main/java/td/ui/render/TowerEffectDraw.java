package td.ui.render;

public sealed interface TowerEffectDraw extends BoardDraw permits BeamDraw, SplashDraw, RingDraw, ShadowDraw, WardOutlineDraw, StreamDraw, TowerStatusDraw,
        NestDraw, FlockDraw, IceWakeDraw, RefundMarkDraw, TracerDraw, CannonballDraw, TowerMomentDraw, BulletDraw,
        LaserDraw, ExecutionDraw, FlameDraw, BlastDraw, SpellDraw, LightEdgeDraw, LitEnemyDraw {
}
