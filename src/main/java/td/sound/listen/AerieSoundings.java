package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.tower.TowerPosition;
import td.tower.aerie.AerieTower;
import td.tower.aerie.MissileHit;
import td.tower.aerie.RingMark;

import java.util.OptionalInt;

/** An Aerie's missiles as they leave, those of one tick as one, and as they hit; its Release, its ice as it bursts, and what its spells send out. */
final class AerieSoundings {

    private final ShatterSoundings shatters;
    private final SoundingList heard;

    AerieSoundings(ShatterSoundings shatters, SoundingList heard) {
        this.shatters = shatters;
        this.heard = heard;
    }

    void list(TowerPosition at, AerieTower aerie) {
        SoundSource source = this.heard.towerAt(at);
        OptionalInt sinceLaunched = aerie.ticksSinceLaunched(this.heard.time(), SoundingList.CROWD_TICKS);
        if (sinceLaunched.isPresent()) {
            this.heard.addRecent(Cue.TW_AERIE_LAUNCH, source, this.heard.tickOf(sinceLaunched.getAsInt()), at.getX());
        }
        OptionalInt sinceReleased = aerie.ticksSinceReleased(this.heard.time(), SoundingList.CROWD_TICKS);
        if (sinceReleased.isPresent()) {
            this.heard.addRecent(Cue.TW_AERIE_RELEASE, source, this.heard.tickOf(sinceReleased.getAsInt()), at.getX());
        }
        for (MissileHit hit : aerie.recentHits()) {
            this.heard.addRecent(Cue.TW_AERIE_HIT, source, hit.tick(), hit.at().x());
        }
        this.shatters.list(source, aerie.shatterMarks());
        this.listSpells(at, aerie, source);
    }

    private void listSpells(TowerPosition at, AerieTower aerie, SoundSource source) {
        OptionalInt sinceEagles = aerie.ticksSinceEaglesSent(this.heard.time(), SoundingList.CROWD_TICKS);
        if (sinceEagles.isPresent()) {
            this.heard.addRecent(Cue.SP_EAGLES, source, this.heard.tickOf(sinceEagles.getAsInt()), at.getX());
        }
        for (RingMark ring : aerie.spellMarks().rings()) {
            this.heard.addKept(Cue.SP_ICESHOCKWAVE, source, ring.castAt(), at.getX());
        }
    }
}
