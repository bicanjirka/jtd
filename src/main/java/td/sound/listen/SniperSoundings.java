package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.tower.TowerPosition;
import td.tower.TowerTerm;
import td.tower.sniper.Bullet;
import td.tower.sniper.Execution;
import td.tower.sniper.Hop;
import td.tower.sniper.ShotTrace;
import td.tower.sniper.SniperTower;

import java.util.List;

/** A Sniper's shots, a Snap Shot apart from the rifle's own, where they hit and where they glance off, its executions and its aim. */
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
        for (Hop hop : sniper.hopsInFlight()) {
            this.listRicochet(source, hop);
        }
        for (ShotTrace trace : sniper.recentShots()) {
            if (trace.hop().isPresent()) {
                this.listRicochet(source, trace.hop().get());
            } else {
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

    /** A shot the player cast is heard as the cast. */
    private void listShot(TowerPosition at, SoundSource source, Bullet bullet) {
        List<TowerTerm> rounds = bullet.shot().rounds();
        if (!rounds.contains(TowerTerm.LONG_SHOT)) {
            this.heard.addRecent(rounds.contains(TowerTerm.SNAP_SHOT) ? Cue.TW_SNIPER_SNAP : Cue.TW_SNIPER_SHOT, source,
                    bullet.firedAt(), at.getX());
        }
    }

    /** It is heard as it glances off, wherever it then goes. */
    private void listRicochet(SoundSource source, Hop hop) {
        this.heard.addRecent(Cue.TW_SNIPER_RICOCHET, source, hop.bullet().firedAt(), hop.from().x());
    }

    /** A spell's shot is whole in its own sound: where it hits has none. */
    private void listHit(SoundSource source, ShotTrace trace) {
        if (!trace.bullet().shot().cast()) {
            this.heard.addRecent(Cue.TW_SNIPER_HIT, source, trace.landedAt(), trace.to().x());
        }
    }
}
