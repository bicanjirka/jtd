package td.ui.render;

/** What the Landslide's fight shows of its own. */
public sealed interface LandslideBossDraw extends BossDraw permits LandslideLandDraw, LandslideDraw, LandslideRocksDraw, LandslideLinkDraw, LandslideStarsDraw, LandslideLampsDraw, LandslideMountainDraw, LandslideForestDraw {
}
