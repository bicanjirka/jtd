package td.sound.mix;

import td.util.ThreadConfined;

/**
 * What whoever keeps a voice over many blocks has of it. It is made once and used again for each sound: it is over as soon
 * as its sound is, and stays so when the voice plays another, so nobody has to let go of it in time.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class VoiceHold {

    /** One of its own at first, which never sounds. */
    private Voice voice = new Voice();
    /** Which use of the voice is the one held. */
    private int use = this.voice.uses();

    /** Holds what {@code lent} plays now. */
    void take(Voice lent) {
        this.voice = lent;
        this.use = lent.uses();
    }

    /** What the voice does for this hold. */
    Voice.State state() {
        return this.isMine() ? this.voice.state() : Voice.State.OVER;
    }

    /** Has it be at {@code loud} within {@code frames}; one that fades sounds again. Nothing once it is over. */
    void moveTo(float loud, int frames) {
        if (this.isMine()) {
            this.voice.moveTo(loud, frames);
        }
    }

    /** Lets it fade, to be over within {@code frames}; one that fades already goes on as it does. Nothing once it is over. */
    void letGo(int frames) {
        if (this.isMine()) {
            this.voice.letGo(frames);
        }
    }

    /** Lets it fade gently, to be over within {@code frames}. Nothing once it is over. */
    void fadeAway(int frames) {
        if (this.isMine()) {
            this.voice.fadeAway(frames);
        }
    }

    /** Has it run the other way through its sample from where it is. Nothing once it is over. */
    void turnAbout() {
        if (this.isMine()) {
            this.voice.turnAbout();
        }
    }

    /** Has it be heard from {@code across} the board. Nothing once it is over. */
    void placeAt(double across) {
        if (this.isMine()) {
            this.voice.placeAt(across);
        }
    }

    private boolean isMine() {
        return this.voice.uses() == this.use;
    }
}
