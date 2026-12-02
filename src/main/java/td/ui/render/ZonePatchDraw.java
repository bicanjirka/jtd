package td.ui.render;

import java.util.List;

/**
 * A cluster of touching zones of one kind as one patch of ground, drawn under everything that stands on it. Zones of a
 * kind never stack in play, so their overlap has one even fill and one rim round them all.
 */
public record ZonePatchDraw(ZoneLook look, List<ZoneDraw> discs) {
}
