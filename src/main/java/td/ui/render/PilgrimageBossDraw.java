package td.ui.render;

/** What the Pilgrimage's fight shows of its own. */
public sealed interface PilgrimageBossDraw extends BossDraw permits PilgrimageTrainDraw, PilgrimageLightsDraw, PilgrimageTollDraw, PilgrimageDraw,
        PilgrimageThreadDraw, PilgrimageRoadDraw, PilgrimageLanternsDraw {
}
