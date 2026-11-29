package td.ui.render;

/** What stands on one disc of a zone patch, painted among the enemies and towers by where it stands. */
public record ZoneDetailDraw(ZoneLook look, ZoneDraw zone) implements BoardDraw {
}
