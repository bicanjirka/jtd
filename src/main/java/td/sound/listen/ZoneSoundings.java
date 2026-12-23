package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZoneRoster;

import java.util.List;

/** What lies on the ground: a loop a kind, however many zones of it there are, in the middle of them all. */
final class ZoneSoundings {

    /** A kind without a row is silent. */
    private static final List<GroundLoop> LOOPS = List.of(
            new GroundLoop(ZoneKind.BURNING_GROUND, Cue.LOOP_ZONE_FIRE),
            new GroundLoop(ZoneKind.FROST_GROUND, Cue.LOOP_ZONE_FROST),
            new GroundLoop(ZoneKind.FALLOUT, Cue.LOOP_ZONE_FALLOUT),
            new GroundLoop(ZoneKind.HEALING_GROUND, Cue.LOOP_ZONE_HEAL),
            new GroundLoop(ZoneKind.FLARE, Cue.LOOP_ZONE_FLARE),
            new GroundLoop(ZoneKind.HASTE_GROUND, Cue.LOOP_ZONE_HASTE),
            new GroundLoop(ZoneKind.BLINDING_FIELD, Cue.LOOP_BLIND));

    private final ZoneRoster zones;
    private final SoundingList heard;

    ZoneSoundings(ZoneRoster zones, SoundingList heard) {
        this.zones = zones;
        this.heard = heard;
    }

    private record GroundLoop(ZoneKind kind, Cue cue) {
    }

    void list() {
        List<Zone> all = this.zones.zones();
        if (all.isEmpty()) {
            return;
        }
        for (GroundLoop loop : LOOPS) {
            this.list(loop, all);
        }
    }

    private void list(GroundLoop loop, List<Zone> all) {
        double sum = 0;
        int count = 0;
        for (Zone zone : all) {
            if (zone.kind() == loop.kind() && zone.isBurning()) {
                sum += this.heard.across(zone.x());
                count++;
            }
        }
        if (count > 0) {
            this.heard.add(Sounding.stands(loop.cue(), SoundSource.game()).at(sum / count));
        }
    }
}
