package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.Ending;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.wave.WaveClock;
import td.world.GameWorld;

/** What the round and the level as a whole let be heard: the waves, the clear bonus, the last life and the end. */
final class RoundSoundings {

    private final GameWorld world;
    private final RoundSight round;
    private final SoundingList heard;

    RoundSoundings(GameWorld world, RoundSight round, SoundingList heard) {
        this.world = world;
        this.round = round;
        this.heard = heard;
    }

    void list() {
        // The enemies walk on after a loss, but the game says no more of its waves.
        if (this.round.ending() != Ending.LOST) {
            this.listWave(this.world.waves().clock());
            this.listBonus();
        }
        this.listLastLife();
        this.listEnding();
    }

    private void listWave(WaveClock clock) {
        if (clock.out()) {
            this.heard.add(Sounding.happened(Cue.SIG_WAVE_START, SoundSource.game(), clock.started()));
        } else if (clock.endTick() > 0 && this.round.ending() == Ending.NONE) {
            this.heard.add(Sounding.happened(Cue.SIG_WAVE_CLEAR, SoundSource.game(), clock.started()));
        }
    }

    private void listBonus() {
        if (this.round.bonusesPaid() > 0) {
            this.heard.add(Sounding.happened(Cue.SIG_BONUS, SoundSource.game(), this.round.bonusesPaid()));
        }
    }

    private void listLastLife() {
        if (this.world.economy().state().lives() == 1) {
            this.heard.add(Sounding.stands(Cue.SIG_LIFE_LAST, SoundSource.game()));
        }
    }

    private void listEnding() {
        switch (this.round.ending()) {
            case NONE -> {
            }
            case WON -> this.heard.add(Sounding.stands(Cue.SIG_VICTORY, SoundSource.game()));
            case LOST -> this.heard.add(Sounding.stands(Cue.SIG_DEFEAT, SoundSource.game()));
        }
    }
}
