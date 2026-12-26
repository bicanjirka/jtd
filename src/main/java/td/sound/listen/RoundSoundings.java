package td.sound.listen;

import td.sound.scene.Cue;
import td.sound.scene.Ending;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.spell.SpellBar;
import td.wave.WaveClock;
import td.world.GameWorld;

import java.util.OptionalInt;

/**
 * What the round and the level as a whole let be heard: the waves, the clear bonus, the casts refused, the last life and
 * the end.
 */
final class RoundSoundings {

    private final GameWorld world;
    private final RoundSight round;
    private final FallWait falls;
    private final SoundingList heard;

    RoundSoundings(GameWorld world, RoundSight round, FallWait falls, SoundingList heard) {
        this.world = world;
        this.round = round;
        this.falls = falls;
        this.heard = heard;
    }

    void list() {
        // The enemies walk on after a loss, but nothing more is said of its waves or of a cast refused.
        if (this.round.ending() != Ending.LOST) {
            this.listWave(this.world.waves().clock());
            this.listBonus();
            this.listRefusedCasts();
        }
        this.listLastLife();
        this.listEnding();
    }

    private void listWave(WaveClock clock) {
        if (clock.out()) {
            this.heard.add(Sounding.happened(Cue.SIG_WAVE_START, SoundSource.game(), clock.started()));
        } else if (clock.endTick() > 0 && this.round.ending() == Ending.NONE && !this.falls.holds(clock.endTick())) {
            this.heard.add(Sounding.happened(Cue.SIG_WAVE_CLEAR, SoundSource.game(), clock.started()));
        }
    }

    private void listBonus() {
        if (this.round.bonusesPaid() > 0) {
            this.heard.add(Sounding.happened(Cue.SIG_BONUS, SoundSource.game(), this.round.bonusesPaid()));
        }
    }

    private void listRefusedCasts() {
        for (SpellBar.Slot slot : this.world.spells().bar().slots()) {
            if (slot.refusals() > 0) {
                this.heard.add(Sounding.happened(Cue.UI_REFUSE, new SoundSource.Slot(slot.source().word()), slot.refusals()));
            }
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
            case WON -> this.listVictory();
            case LOST -> this.heard.add(Sounding.stands(Cue.SIG_DEFEAT, SoundSource.game()));
        }
    }

    private void listVictory() {
        OptionalInt decidedAt = this.round.decidedAt();
        if (decidedAt.isEmpty() || !this.falls.holds(decidedAt.getAsInt())) {
            this.heard.add(Sounding.stands(Cue.SIG_VICTORY, SoundSource.game()));
        }
    }
}
