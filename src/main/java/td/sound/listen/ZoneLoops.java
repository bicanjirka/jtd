package td.sound.listen;

import td.sound.scene.Cue;
import td.zone.ZoneKind;

import java.util.List;

/** What each kind of ground sounds like while it lies there. One without a row is silent. */
final class ZoneLoops {

    private final List<Row> rows;

    private ZoneLoops(List<Row> rows) {
        this.rows = rows;
    }

    static ZoneLoops builtIn() {
        return new ZoneLoops(List.of(
                new Row(ZoneKind.BURNING_GROUND, Cue.LOOP_ZONE_FIRE),
                new Row(ZoneKind.FROST_GROUND, Cue.LOOP_ZONE_FROST),
                new Row(ZoneKind.FALLOUT, Cue.LOOP_ZONE_FALLOUT),
                new Row(ZoneKind.HEALING_GROUND, Cue.LOOP_ZONE_HEAL),
                new Row(ZoneKind.FLARE, Cue.LOOP_ZONE_FLARE),
                new Row(ZoneKind.HASTE_GROUND, Cue.LOOP_ZONE_HASTE),
                new Row(ZoneKind.TAR, Cue.LOOP_ZONE_TAR),
                new Row(ZoneKind.BLINDING_FIELD, Cue.LOOP_BLIND),
                new Row(ZoneKind.JAMMING_FIELD, Cue.LOOP_JAM)));
    }

    /** Every kind that is heard, in the order they are listed. */
    List<Row> rows() {
        return this.rows;
    }

    /** A kind of ground and its loop. */
    record Row(ZoneKind kind, Cue loop) {
    }
}
