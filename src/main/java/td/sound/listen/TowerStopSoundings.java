package td.sound.listen;

import td.enemy.PhaseTurn;
import td.sound.scene.Cue;
import td.stat.Blackouts.Light;
import td.stat.TowerFreeze;
import td.stat.TowerFreezes;
import td.tower.Tower;
import td.util.TickRate;
import td.wave.WaveClock;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** Lets be heard that a tower is stopped, and that it works again. */
final class TowerStopSoundings {

    /** How long a tower must have been free before that is told. */
    private static final int FREE_TICKS = Math.round(TickRate.TICKS_PER_SECOND * 0.2f);

    private final WaveClock waves;
    private final TowerFreezes freezes;
    private final PhaseTurn turn;
    private final SoundingList heard;

    TowerStopSoundings(WaveClock waves, TowerFreezes freezes, PhaseTurn turn, SoundingList heard) {
        this.waves = waves;
        this.freezes = freezes;
        this.turn = turn;
        this.heard = heard;
    }

    void list(List<Tower> towers) {
        for (Tower tower : towers) {
            if (this.isStopped(tower)) {
                this.heard.addStanding(Cue.TW_STOPPED, this.heard.towerAt(tower), tower.getX());
            }
            this.listResumed(tower);
        }
    }

    /** A field that fades out after a wave's end hinders a tower once more, which is no news. */
    private boolean isStopped(Tower tower) {
        return tower.isFrozen() && this.isInIceThatShows(tower)
                || this.waves.out() && (tower.isJammed() || tower.isBlinded());
    }

    /**
     * Not one that only a boss's darkness holds, which that boss tells, whenever it was built. Nor one frozen as a phase
     * began that the boss has yet to break into: the board shows neither before it does.
     */
    private boolean isInIceThatShows(Tower tower) {
        if (!this.freezes.isFrozen(tower.origin(), tower.getX(), tower.getY(), this.heard.time())) {
            return false;
        }
        Optional<TowerFreeze> freeze = this.freezes.lastOn(tower.origin(), tower.getX(), tower.getY());
        return this.turn.share() >= PhaseTurn.BREAK_SHARE || freeze.isEmpty() || freeze.get().from() != this.heard.time();
    }

    /** Told once it has been free a moment: at the edge of an aura a tower is held and let go again and again. */
    private void listResumed(Tower tower) {
        OptionalInt since = tower.ticksSinceHeld(this.heard.time(), SoundingList.CROWD_TICKS);
        if (since.isEmpty() || since.getAsInt() < FREE_TICKS) {
            return;
        }
        long held = this.heard.tickOf(since.getAsInt());
        if (this.wasInAWave(held) && !this.isGivenBack(tower, held)) {
            this.heard.addRecent(Cue.TW_RESUMED, this.heard.towerAt(tower), held, tower.getX());
        }
    }

    /** What held a tower between two waves was no news, so its end is none. */
    private boolean wasInAWave(long tick) {
        return tick <= this.waves.endTick() || this.waves.out() && tick >= this.waves.startTick();
    }

    /** Whether it was darkness that held it through the tick {@code held}: the light that comes back is the boss's to tell. */
    private boolean isGivenBack(Tower tower, long held) {
        Optional<Light> light = this.freezes.blackouts().lightOf(tower.origin());
        return light.isPresent() && !light.get().isDark() && light.get().since() == held + 1;
    }
}
