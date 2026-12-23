package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.tower.TowerPosition;
import td.tower.TowerTerm;
import td.tower.sniper.Bullet;
import td.tower.sniper.Execution;
import td.tower.sniper.ShotTrace;
import td.tower.sniper.SniperTower;

import java.util.List;

/** A Sniper's shots, a spell's apart from the rifle's own, where they hit and hop on to, its executions and its aim. */
final class SniperSoundings {

    private final SoundingList heard;

    SniperSoundings(SoundingList heard) {
        this.heard = heard;
    }

    void list(TowerPosition at, SniperTower sniper) {
        SoundSource source = this.heard.towerAt(at);
        for (Bullet bullet : sniper.bulletsInFlight()) {
            this.listShot(at, source, bullet);
        }
        for (ShotTrace trace : sniper.recentShots()) {
            if (trace.hop().isEmpty()) {
                this.listShot(at, source, trace.bullet());
            }
            if (trace.struck()) {
                this.listHit(source, trace);
            }
        }
        for (Execution execution : sniper.recentExecutions()) {
            this.heard.addRecent(Cue.TW_SNIPER_EXECUTE, source, execution.tick(), execution.at().x());
        }
        if (sniper.longShotAim().isPresent()) {
            this.heard.addStanding(Cue.SP_LONGSHOT_AIM, source, at.getX());
        }
    }

    private void listShot(TowerPosition at, SoundSource source, Bullet bullet) {
        List<TowerTerm> rounds = bullet.shot().rounds();
        if (rounds.contains(TowerTerm.LONG_SHOT)) {
            this.heard.addKept(Cue.SP_LONGSHOT_SHOT, source, bullet.firedAt(), at.getX());
        } else {
            this.heard.addRecent(rounds.contains(TowerTerm.SNAP_SHOT) ? Cue.TW_SNIPER_SNAP : Cue.TW_SNIPER_SHOT, source,
                    bullet.firedAt(), at.getX());
        }
    }

    /** A spell's shot is whole in its own sound: where it hits has none. */
    private void listHit(SoundSource source, ShotTrace trace) {
        if (trace.hop().isPresent()) {
            this.heard.addRecent(Cue.TW_SNIPER_RICOCHET, source, trace.landedAt(), trace.to().x());
        } else if (!trace.bullet().shot().cast()) {
            this.heard.addRecent(Cue.TW_SNIPER_HIT, source, trace.landedAt(), trace.to().x());
        }
    }
}
