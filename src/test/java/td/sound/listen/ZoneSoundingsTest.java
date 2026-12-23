package td.sound.listen;

import org.junit.jupiter.api.Test;
import td.board.BoardGeometry;
import td.enemy.EnemyMob;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZoneOwner;
import td.zone.ZonePulse;
import td.zone.ZoneRoster;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ZoneSoundingsTest {

    private static final BoardGeometry BOARD = BoardGeometry.of(10, 10, 10);

    private final ZoneRoster zones = new ZoneRoster(() -> new EnemyMob[0]);

    @Test
    void zonesOfAKindAreOneEntryInTheMiddleOfThemAll() {
        IntStream.range(0, 10).forEach(i -> this.lay(ZoneKind.FROST_GROUND, i < 5 ? 10 : 50));

        assertThat(this.heard()).containsExactly(Sounding.stands(Cue.LOOP_ZONE_FROST, SoundSource.game()).at(0.3));
    }

    @Test
    void groundThatHasBegunToFadeIsNotHeardAndNeitherCountsForTheMiddle() {
        this.lay(ZoneKind.FROST_GROUND, 10);
        Zone fading = this.lay(ZoneKind.FROST_GROUND, 90);
        this.lay(ZoneKind.FALLOUT, 90).putOut();
        fading.putOut();

        assertThat(this.heard()).containsExactly(Sounding.stands(Cue.LOOP_ZONE_FROST, SoundSource.game()).at(0.1));
    }

    @Test
    void noKindOfGroundIsHeardOnceItHasBegunToFade() {
        List<Zone> laid = Stream.of(ZoneKind.values()).map(kind -> this.lay(kind, 50)).toList();
        List<Sounding> burning = this.heard();

        laid.forEach(Zone::putOut);

        assertThat(burning).isNotEmpty();
        assertThat(this.heard()).isEmpty();
    }

    private Zone lay(ZoneKind kind, double x) {
        Zone zone = new Zone(kind, x, 50, 10, 100, ZonePulse.of(0), ZoneOwner.nobody());
        this.zones.add(zone);
        return zone;
    }

    private List<Sounding> heard() {
        SoundingList heard = new SoundingList(1, BOARD);
        new ZoneSoundings(this.zones, heard).list();
        return heard.all();
    }
}
