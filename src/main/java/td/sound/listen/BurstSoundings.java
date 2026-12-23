package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.tower.TowerPosition;
import td.tower.burst.Blast;
import td.tower.burst.Bolt;
import td.tower.burst.BoltKind;
import td.tower.burst.BurstScene;
import td.tower.burst.BurstTower;
import td.tower.burst.Stone;

import java.util.Optional;

/** A Burst's throws, each as its fork throws, what they do where they land, and the great bolt from the sky. */
final class BurstSoundings {

    private final SoundingList heard;

    BurstSoundings(SoundingList heard) {
        this.heard = heard;
    }

    void list(TowerPosition at, BurstTower burst) {
        SoundSource source = this.heard.towerAt(at);
        BurstScene scene = burst.scene();
        Cue thrown = throwOf(burst.fork());
        for (Stone stone : scene.stonesInFlight()) {
            this.heard.addRecent(thrown, source, stone.flight().firedAt(), at.getX());
        }
        Optional<Cue> besides = besidesTheSplashOf(burst.fork());
        for (Blast blast : scene.recentBlasts()) {
            this.heard.addRecent(Cue.TW_BURST_SPLASH, source, blast.tick(), blast.at().x());
            if (besides.isPresent()) {
                this.heard.addRecent(besides.get(), source, blast.tick(), blast.at().x());
            }
        }
        for (Bolt bolt : scene.recentBolts()) {
            if (bolt.kind() == BoltKind.THUNDERSTRIKE) {
                this.heard.add(Sounding.happened(Cue.SP_THUNDERSTRIKE, source, bolt.tick())
                        .at(this.heard.across(bolt.to().x())));
            }
        }
    }

    private static Cue throwOf(BurstTower.Fork fork) {
        return switch (fork) {
            case NONE -> Cue.TW_BURST_THROW;
            case STORMCALLER -> Cue.TW_BURST_THROW_STORMCALLER;
            case HEXER -> Cue.TW_BURST_THROW_HEXER;
        };
    }

    private static Optional<Cue> besidesTheSplashOf(BurstTower.Fork fork) {
        return switch (fork) {
            case NONE -> Optional.empty();
            case STORMCALLER -> Optional.of(Cue.TW_BURST_ARC);
            case HEXER -> Optional.of(Cue.TW_BURST_SOUL);
        };
    }
}
