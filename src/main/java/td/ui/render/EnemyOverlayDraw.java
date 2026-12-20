package td.ui.render;

/**
 * What is drawn around a live enemy: effects, rings and pulses, then its badge, dots and bars. Separate from
 * {@link EnemyDraw}, which is only a body or a corpse.
 */
public sealed interface EnemyOverlayDraw extends BoardDraw permits EnemyRingDraw, EnemyPulseDraw, EnemyIceDraw,
        MissMarkDraw, EnemyBarsDraw, RankBadgeDraw, AffixPipsDraw, EnemyEggDraw, EnemyShieldMouthDraw, EnemyShieldBreakDraw, EnemyBurstDraw, EnemyEmissionDraw, EnemyTintDraw,
        SilenceMarkDraw, RuneSignDraw, EnemyBeltDraw, EnemyRimDraw, EnemyHoldDraw, EnemyHeatDraw, EnemyHiddenDraw, BossDraw {
}
