package td.ui.render;

/** What pulses out of an enemy: an ability gathering and taking effect, an aura breathing, a gust carrying it, a ring where one arrived. */
public sealed interface EnemyPulseDraw extends EnemyOverlayDraw permits EffectPulseDraw, CastReleaseDraw,
        CastGatherDraw, AuraBreathDraw, ShovedDraw {
}
