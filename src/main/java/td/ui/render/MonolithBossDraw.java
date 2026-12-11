package td.ui.render;

/** What the Monolith's fight shows of its own. */
public sealed interface MonolithBossDraw extends BossDraw permits MonolithStonesDraw, MonolithDraw, MonolithSeamDraw,
        MonolithMassDraw {
}
