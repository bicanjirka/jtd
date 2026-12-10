package td.ui.render;

/** The cold enemies lay on towers: the ice round one, the frost that creeps up to one, the blizzard that takes many. */
public sealed interface FrostDraw extends TowerEffectDraw permits TowerIceDraw, FrostTrailDraw, BlizzardDraw {
}
