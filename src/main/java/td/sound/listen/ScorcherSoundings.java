package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.tower.TowerPosition;
import td.tower.scorcher.LingeringFire;
import td.tower.scorcher.LooseMark;
import td.tower.scorcher.ScorcherFuel;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.SpentCaptive;

/** What a Scorcher streams, fire or frost, while it does, what its loose captives do after they broke loose, and its ice as it bursts. */
final class ScorcherSoundings {

    private final ShatterSoundings shatters;
    private final SoundingList heard;

    ScorcherSoundings(ShatterSoundings shatters, SoundingList heard) {
        this.shatters = shatters;
        this.heard = heard;
    }

    void list(TowerPosition at, ScorcherTower scorcher) {
        SoundSource source = this.heard.towerAt(at);
        if (scorcher.isStreaming()) {
            this.heard.addStanding(streamOf(scorcher.streamLook().fuel()), source, at.getX());
        }
        LingeringFire lingering = scorcher.lingering();
        for (LooseMark captive : lingering.looseCaptives()) {
            this.listLoose(source, captive);
        }
        for (SpentCaptive spent : lingering.spentCaptives()) {
            this.listSpent(source, spent);
        }
        this.shatters.list(source, lingering.shatterMarks());
    }

    private static Cue streamOf(ScorcherFuel fuel) {
        return fuel.pulsesCold() ? Cue.LOOP_SCORCHER_FROST : Cue.TW_SCORCHER_FLAME;
    }

    /** Only a hunt is heard again as it goes on. */
    private void listLoose(SoundSource source, LooseMark captive) {
        switch (captive) {
            case LooseMark.Hunt hunt -> {
                if (hunt.souls() > 0) {
                    this.heard.addRecent(Cue.TW_SCORCHER_LEAP, source, this.heard.tickOf(hunt.landing().ticks()), hunt.at().x());
                }
            }
            case LooseMark.Flight _, LooseMark.Storm _ -> {
            }
        }
    }

    /** Only a storm ends in something of its own. */
    private void listSpent(SoundSource source, SpentCaptive spent) {
        switch (spent.last()) {
            case LooseMark.Storm storm ->
                    this.heard.addRecent(Cue.SP_WHITEOUT_ROAR, source, spent.endedAtTick(), storm.at().x());
            case LooseMark.Hunt _, LooseMark.Flight _ -> {
            }
        }
    }
}
