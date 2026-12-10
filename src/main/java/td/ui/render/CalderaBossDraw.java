package td.ui.render;

/** What the Caldera's fight shows of its own. */
public sealed interface CalderaBossDraw extends BossDraw permits CalderaDraw, CalderaCrustDraw, CalderaTrailDraw {
}
