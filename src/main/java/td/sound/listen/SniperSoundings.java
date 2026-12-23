package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.tower.TowerPosition;
import td.tower.sniper.Bullet;
import td.tower.sniper.ShotTrace;
import td.tower.sniper.SniperTower;

/** The shots of the rifle's own rhythm and where they hit: not a spell's shot, nor what hops on from a hit. */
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
            if (trace.hop().isPresent()) {
                continue;
            }
            this.listShot(at, source, trace.bullet());
            if (trace.struck() && !trace.bullet().shot().cast()) {
                this.heard.addRecent(Cue.TW_SNIPER_HIT, source, trace.landedAt(), trace.to().x());
            }
        }
    }

    private void listShot(TowerPosition at, SoundSource source, Bullet bullet) {
        if (!bullet.shot().cast()) {
            this.heard.addRecent(Cue.TW_SNIPER_SHOT, source, bullet.firedAt(), at.getX());
        }
    }
}
