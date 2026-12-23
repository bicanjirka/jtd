package td.sound.listen;

import td.projectile.ShellLook;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.tower.CastMark;
import td.tower.TowerPosition;
import td.tower.mortar.BlastMark;
import td.tower.mortar.MortarScene;
import td.tower.mortar.MortarTower;

import java.util.Optional;
import java.util.OptionalInt;

/** A Mortar's launches and blasts, a Nuke's apart from every other, and its Air Strike as it is called. */
final class MortarSoundings {

    private final SoundingList heard;

    MortarSoundings(SoundingList heard) {
        this.heard = heard;
    }

    void list(TowerPosition at, MortarTower mortar) {
        SoundSource source = this.heard.towerAt(at);
        MortarScene scene = mortar.scene();
        OptionalInt sinceFired = scene.ticksSinceFired(this.heard.time(), SoundingList.CROWD_TICKS);
        if (sinceFired.isPresent()) {
            this.heard.addRecent(Cue.TW_MORTAR_LAUNCH, source, this.heard.tickOf(sinceFired.getAsInt()), at.getX());
        }
        Optional<CastMark> strike = scene.lastStrike(this.heard.time(), SoundingList.CROWD_TICKS);
        if (strike.isPresent()) {
            this.heard.addRecent(Cue.SP_AIRSTRIKE, source, strike.get().tick(), strike.get().at().x());
        }
        for (BlastMark mark : scene.getBlastMarks()) {
            if (mark.look() == ShellLook.NUKE) {
                this.heard.addKept(Cue.TW_MORTAR_NUKE, source, mark.startedAtTick(), mark.at().x());
            } else {
                this.heard.addRecent(Cue.TW_MORTAR_BLAST, source, mark.startedAtTick(), mark.at().x());
            }
        }
    }
}
