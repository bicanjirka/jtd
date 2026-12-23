package td.sound.listen;

import td.sound.scene.SoundSource;
import td.zone.Zone;
import td.zone.ZoneRoster;

import java.util.List;

/** What lies on the ground: a loop a kind, however many zones of it there are, in the middle of them all. */
final class ZoneSoundings {

    private final ZoneRoster zones;
    private final ZoneLoops loops;
    private final SoundingList heard;

    ZoneSoundings(ZoneRoster zones, ZoneLoops loops, SoundingList heard) {
        this.zones = zones;
        this.loops = loops;
        this.heard = heard;
    }

    void list() {
        List<Zone> all = this.zones.zones();
        if (all.isEmpty()) {
            return;
        }
        for (ZoneLoops.Row row : this.loops.rows()) {
            this.list(row, all);
        }
    }

    private void list(ZoneLoops.Row row, List<Zone> all) {
        double sum = 0;
        int count = 0;
        for (Zone zone : all) {
            if (zone.kind() == row.kind() && zone.isBurning()) {
                sum += zone.x();
                count++;
            }
        }
        if (count > 0) {
            this.heard.addStanding(row.loop(), SoundSource.game(), sum / count);
        }
    }
}
