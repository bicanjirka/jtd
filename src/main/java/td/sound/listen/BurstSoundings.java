package td.sound.listen;

import td.effect.EffectCategory;
import td.effect.EffectKind;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.term.Term;
import td.tower.TowerPosition;
import td.tower.burst.BacklashStrike;
import td.tower.burst.Blast;
import td.tower.burst.Bolt;
import td.tower.burst.BurstScene;
import td.tower.burst.BurstTower;
import td.tower.burst.DoomBite;
import td.tower.burst.Stone;
import td.tower.burst.StormCloud;

import java.util.HashSet;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/** A Burst's throws, each as its fork throws, what they do where they land, what its fork casts of its own and what comes of it, and a cloud while it stands. */
final class BurstSoundings {

    private static final Set<Term> HEXES = hexes();

    private final SoundingList heard;

    BurstSoundings(SoundingList heard) {
        this.heard = heard;
    }

    void list(TowerPosition at, BurstTower burst) {
        SoundSource source = this.heard.towerAt(at);
        BurstScene scene = burst.scene();
        this.listStones(at, source, burst.fork(), scene);
        for (Bolt bolt : scene.recentBolts()) {
            this.listBolt(at, source, bolt);
        }
        for (StormCloud cloud : scene.cloudsOverhead()) {
            this.heard.addStanding(Cue.LOOP_STORMCLOUD, source, cloud.at().x());
        }
        this.listHexCast(at, source, burst);
        for (DoomBite bite : scene.recentDoomBites()) {
            this.heard.addRecent(Cue.TW_BURST_DOOMBITE, source, bite.tick(), bite.enemy().getX());
        }
        for (BacklashStrike strike : scene.recentBacklashStrikes()) {
            // Many a second for as long as the hex holds: told as one that goes on, and not each.
            if (this.heard.isRecent(strike.tick())) {
                this.heard.addStanding(Cue.LOOP_BACKLASH, source, strike.enemy().getX());
            }
        }
    }

    private void listStones(TowerPosition at, SoundSource source, BurstTower.Fork fork, BurstScene scene) {
        Cue thrown = throwOf(fork);
        for (Stone stone : scene.stonesInFlight()) {
            this.heard.addRecent(thrown, source, stone.flight().firedAt(), at.getX());
        }
        for (Blast blast : scene.recentBlasts()) {
            this.heard.addRecent(Cue.TW_BURST_SPLASH, source, blast.tick(), blast.at().x());
            if (blast.charged()) {
                this.heard.addRecent(Cue.TW_BURST_ARC, source, blast.tick(), blast.at().x());
            }
            if (fork == BurstTower.Fork.HEXER) {
                this.heard.addRecent(Cue.TW_BURST_SOUL, source, blast.tick(), blast.at().x());
            }
        }
    }

    private void listBolt(TowerPosition at, SoundSource source, Bolt bolt) {
        switch (bolt.kind()) {
            case ARC -> this.listJump(source, bolt);
            case CLOUD -> {
                // Told by the cloud that stands.
            }
            case SHOCKWAVE -> this.heard.addRecent(Cue.SP_SHOCKWAVE, source, bolt.tick(), at.getX());
            case THUNDERSTRIKE -> this.heard.addKept(Cue.SP_THUNDERSTRIKE, source, bolt.tick(), bolt.to().x());
        }
    }

    /** An Arc is told once, where it starts: of its jumps, too many to be told each, only one that crits is heard. */
    private void listJump(SoundSource source, Bolt bolt) {
        if (bolt.critical()) {
            this.heard.addRecent(Cue.TW_BURST_ARC, source, bolt.tick(), bolt.to().x());
        }
    }

    private void listHexCast(TowerPosition at, SoundSource source, BurstTower burst) {
        Optional<Term> cast = burst.lastCast();
        if (cast.isEmpty() || !HEXES.contains(cast.get())) {
            return;
        }
        OptionalInt since = burst.ticksSinceCast(this.heard.time(), SoundingList.CROWD_TICKS);
        if (since.isPresent()) {
            this.heard.addRecent(Cue.SP_HEX, source, this.heard.tickOf(since.getAsInt()), at.getX());
        }
    }

    private static Set<Term> hexes() {
        Set<Term> hexes = new HashSet<>();
        for (EffectKind kind : EffectKind.values()) {
            if (kind.category() == EffectCategory.HEX) {
                hexes.add(kind);
            }
        }
        return Set.copyOf(hexes);
    }

    private static Cue throwOf(BurstTower.Fork fork) {
        return switch (fork) {
            case NONE -> Cue.TW_BURST_THROW;
            case STORMCALLER -> Cue.TW_BURST_THROW_STORMCALLER;
            case HEXER -> Cue.TW_BURST_THROW_HEXER;
        };
    }
}
