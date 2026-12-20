package td.ui.board;

import td.ui.render.RenderFrame;
import td.ui.render.TowerShadowDraw;
import td.ui.render.ZoneDraw;
import td.ui.render.ZoneLook;
import td.ui.render.ZonePatchDraw;

import java.util.List;
import java.util.stream.Stream;

/**
 * What lies on the ground as long as its tower stands: the settled towers' shadows, and over them the fields. Equal to
 * another that looks the same, so a field's discs hold nothing of the frame they came in.
 */
record GroundCover(List<TowerShadowDraw> shadows, List<ZonePatchDraw> fields) {

    /** One disc of a field: what comes and goes as towers do and as their range changes. */
    record FieldDisc(ZoneLook look, ZoneDraw disc) {
    }

    static GroundCover of(RenderFrame frame) {
        return new GroundCover(frame.shadows(), frame.zones().stream().filter(patch -> patch.look().lasts())
                .map(GroundCover::still).toList());
    }

    boolean isNone() {
        return this.shadows.isEmpty() && this.fields.isEmpty();
    }

    List<FieldDisc> fieldDiscs() {
        return this.fields.stream().flatMap(GroundCover::discsOf).toList();
    }

    private static Stream<FieldDisc> discsOf(ZonePatchDraw field) {
        return field.discs().stream().map(disc -> new FieldDisc(field.look(), disc));
    }

    private static ZonePatchDraw still(ZonePatchDraw field) {
        return new ZonePatchDraw(field.look(), field.discs().stream()
                .map(disc -> new ZoneDraw(disc.centerX(), disc.centerY(), disc.radius(), 1f, 0f, 0f)).toList());
    }
}
