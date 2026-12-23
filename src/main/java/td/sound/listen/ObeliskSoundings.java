package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.tower.CastMark;
import td.tower.TowerPosition;
import td.tower.obelisk.Menhir;
import td.tower.obelisk.MenhirMark;
import td.tower.obelisk.ObeliskTower;
import td.tower.obelisk.ShadowHit;
import td.tower.obelisk.SunClock;
import td.wave.WaveClock;

import java.util.Optional;
import java.util.OptionalInt;

/** An Obelisk's field while anyone stands in it, its shadow and its hours, and the Menhirs it dropped. */
final class ObeliskSoundings {

    private final WaveClock waves;
    private final SoundingList heard;

    ObeliskSoundings(WaveClock waves, SoundingList heard) {
        this.waves = waves;
        this.heard = heard;
    }

    void list(TowerPosition at, ObeliskTower obelisk) {
        SoundSource source = this.heard.towerAt(at);
        if (obelisk.holdsAnyone()) {
            this.heard.addStanding(Cue.TW_OBELISK_FIELD, source, at.getX());
        }
        this.listShadow(obelisk, source, at.getX());
        OptionalInt sinceKnell = obelisk.ticksSinceKnell(this.heard.time());
        if (sinceKnell.isPresent()) {
            this.heard.addRecent(Cue.TW_OBELISK_KNELL, source, this.heard.tickOf(sinceKnell.getAsInt()), at.getX());
        }
        this.listStones(obelisk.menhir(), source);
    }

    /** Between waves the shadow fades from the board, though the stone goes on casting one. */
    private void listShadow(ObeliskTower obelisk, SoundSource source, double x) {
        if (this.waves.out() && obelisk.castsShadow()) {
            this.heard.addStanding(Cue.LOOP_SUNDIAL, source, x);
        }
        for (ShadowHit hit : obelisk.shadowStrikes().recent()) {
            this.heard.addRecent(Cue.TW_OBELISK_SHADOW, source, hit.atTick(), hit.at().x());
        }
        if (obelisk.shadowRunsBackward(this.heard.time(), 1)) {
            this.heard.addKept(Cue.TW_OBELISK_YESTERDAY, source, this.dayBegan(), x);
        }
    }

    /** The tick the day began: unlike the day's place in its wave, it rises from wave to wave. */
    private long dayBegan() {
        return this.heard.tickOf(SunClock.ticksIntoDay(this.waves.tickOfWave(this.heard.time())));
    }

    private void listStones(Menhir menhir, SoundSource source) {
        Optional<CastMark> dropped = menhir.lastDropped(this.heard.time(), SoundingList.CROWD_TICKS);
        if (dropped.isPresent()) {
            this.heard.addRecent(Cue.SP_MENHIR, source, dropped.get().tick(), dropped.get().at().x());
        }
        for (MenhirMark stone : menhir.marks()) {
            if (stone.ended().isPresent()) {
                this.heard.addRecent(Cue.SP_MENHIR_END, source, stone.ended().getAsInt(), stone.at().x());
            }
        }
    }
}
