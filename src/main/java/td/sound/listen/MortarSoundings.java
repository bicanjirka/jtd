package td.sound.listen;

import td.projectile.ShellLook;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.tower.TowerPosition;
import td.tower.mortar.BlastMark;
import td.tower.mortar.MortarScene;
import td.tower.mortar.MortarTower;

import java.util.OptionalInt;

/** A Mortar's launches and blasts, a Nuke's apart from every other. */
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
        for (BlastMark mark : scene.getBlastMarks()) {
            if (mark.look() == ShellLook.NUKE) {
                this.heard.add(Sounding.happened(Cue.TW_MORTAR_NUKE, source, mark.startedAtTick())
                        .at(this.heard.across(mark.at().x())));
            } else {
                this.heard.addRecent(Cue.TW_MORTAR_BLAST, source, mark.startedAtTick(), mark.at().x());
            }
        }
    }
}
