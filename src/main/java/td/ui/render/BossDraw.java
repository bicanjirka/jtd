package td.ui.render;

/** What a boss's fight shows round it: its light on the ground, the waves its moments send out, the stone it wears. */
public sealed interface BossDraw extends EnemyOverlayDraw permits BossLightDraw, BossWaveDraw, BossSlabsDraw {
}
