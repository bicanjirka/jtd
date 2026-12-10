package td.ui.render;

/** What the Untouchable's fight shows of its own. */
public sealed interface UntouchableBossDraw extends BossDraw permits UntouchableDraw, UntouchableScoresDraw, UntouchableSecondsDraw, UntouchableFallDraw {
}
