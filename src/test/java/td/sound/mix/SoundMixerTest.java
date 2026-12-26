package td.sound.mix;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.util.Arrays;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class SoundMixerTest {

    private static final int BLOCK = 64;
    /** No whole number of blocks, and more than one in some of them. */
    private static final int LENGTH = 150;
    private static final int BLOCKS = 12;

    @ParameterizedTest
    @ValueSource(ints = {LENGTH, BLOCK, BLOCK - 1, 5})
    void aLoopIsAsIfItsSampleWereWrittenOutAgainAndAgain(int length) {
        Sample stem = stem(length);
        SoundMixer looped = mixer();
        looped.loop(new VoiceHold(), stem, SoundBus.MUSIC, 1, Voice.MIDDLE, 0, 0);
        SoundMixer writtenOut = mixer();
        writtenOut.playOnce(writtenOut(stem, 0), SoundBus.MUSIC, 1, Voice.MIDDLE, 1);

        assertThat(render(looped)).isEqualTo(render(writtenOut));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 100, LENGTH - 1, LENGTH, 3 * LENGTH + 7})
    void aStemJoinsAtTheFrameTheOthersAreAtAndStaysWithThem(int at) {
        Sample stem = stem(LENGTH);
        SoundMixer joined = mixer();
        joined.loop(new VoiceHold(), stem, SoundBus.MUSIC, 1, Voice.MIDDLE, at, 0);
        SoundMixer writtenOut = mixer();
        writtenOut.playOnce(writtenOut(stem, at), SoundBus.MUSIC, 1, Voice.MIDDLE, 1);

        assertThat(render(joined)).isEqualTo(render(writtenOut));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 100, LENGTH - 1})
    void aLoopThatIsTurnedAboutIsHeardBackwardAndOverItsJoin(int at) {
        Sample stem = stem(LENGTH);
        SoundMixer turned = mixer();
        VoiceHold hold = new VoiceHold();
        turned.loop(hold, stem, SoundBus.MUSIC, 1, Voice.MIDDLE, at, 0);
        hold.turnAbout();
        SoundMixer reversed = mixer();
        reversed.loop(new VoiceHold(), reversed(stem), SoundBus.MUSIC, 1, Voice.MIDDLE, LENGTH - 1 - at, 0);

        assertThat(render(turned)).isEqualTo(render(reversed));
    }

    @Test
    void aGainMovesInOneStraightLineAcrossBlocks() {
        int frames = 200;
        SoundMixer mixer = mixer();
        mixer.loop(new VoiceHold(), constant(), SoundBus.MUSIC, 1, Voice.MIDDLE, 0, frames);

        short[] heard = render(mixer);

        // Of the constant, on the left.
        assertThat(IntStream.range(0, BLOCK * BLOCKS).mapToObj(at -> (int) heard[2 * at]))
                .containsExactlyElementsOf(IntStream.range(0, BLOCK * BLOCKS)
                        .mapToObj(at -> Math.round((float) Math.min(at, frames) / frames * (1 << 14))).toList());
    }

    @Test
    void aHoldThatIsLetGoIsOverInTimeThoughItWasOnASlowerWayToSilence() {
        SoundMixer mixer = mixer();
        VoiceHold hold = new VoiceHold();
        mixer.loop(hold, constant(), SoundBus.MUSIC, 1, Voice.MIDDLE, 0, 0);
        hold.moveTo(0, BLOCK * BLOCKS);

        hold.letGo(BLOCK);
        mixer.mix(new byte[BLOCK * 2 * Short.BYTES]);

        assertThat(hold.state()).isEqualTo(Voice.State.OVER);
    }

    @Test
    void aHoldIsOverWithItsSoundAndTouchesNoOtherThatTheVoicePlaysAfterIt() {
        SoundMixer lent = mixer();
        VoiceHold hold = new VoiceHold();
        lent.loop(hold, constant(), SoundBus.MUSIC, 1, Voice.MIDDLE, 0, 0);
        hold.letGo(1);
        render(lent);
        fill(lent);
        SoundMixer neverLent = mixer();
        fill(neverLent);

        hold.moveTo(0, 0);
        hold.placeAt(0);
        hold.letGo(1);

        assertThat(hold.state()).isEqualTo(Voice.State.OVER);
        assertThat(render(lent)).isEqualTo(render(neverLent));
    }

    /** Has every voice play, so none that was free is left out. */
    private static void fill(SoundMixer mixer) {
        short[] frames = new short[BLOCK * BLOCKS];
        Arrays.fill(frames, (short) (1 << 7));
        Sample quiet = new Sample(frames, 1);
        boolean played = true;
        while (played) {
            played = mixer.playOnce(quiet, SoundBus.MUSIC, 1, Voice.MIDDLE, 1);
        }
    }

    /** One whose gains are at rest and leave the voices as they are. */
    private static SoundMixer mixer() {
        SoundMixer mixer = new SoundMixer(BLOCK);
        mixer.setBus(SoundBus.MUSIC, 1, 0);
        mixer.setMaster(1, 0);
        return mixer;
    }

    /** Its frames are all different, and the two channels too. */
    private static Sample stem(int length) {
        short[] frames = new short[length * 2];
        for (int i = 0; i < length; i++) {
            frames[2 * i] = (short) (i * 97 + 11);
            frames[2 * i + 1] = (short) -(i * 89 + 5);
        }
        return new Sample(frames, 2);
    }

    /** What is heard of {@code loop} from its frame {@code from} on, if nothing goes wrong at its join. */
    private static Sample writtenOut(Sample loop, int from) {
        short[] frames = new short[BLOCK * BLOCKS * 2];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = loop.frames()[(i + 2 * from) % loop.frames().length];
        }
        return new Sample(frames, 2);
    }

    /** {@code loop} with its last frame first. */
    private static Sample reversed(Sample loop) {
        short[] frames = new short[loop.frames().length];
        for (int i = 0; i < loop.length(); i++) {
            frames[2 * i] = loop.frames()[2 * (loop.length() - 1 - i)];
            frames[2 * i + 1] = loop.frames()[2 * (loop.length() - 1 - i) + 1];
        }
        return new Sample(frames, 2);
    }

    private static Sample constant() {
        return new Sample(new short[]{1 << 14, 1 << 14, 1 << 14, 1 << 14, 1 << 14, 1 << 14}, 2);
    }

    private static short[] render(SoundMixer mixer) {
        short[] heard = new short[BLOCK * BLOCKS * 2];
        ShortBuffer to = ShortBuffer.wrap(heard);
        byte[] block = new byte[BLOCK * 2 * Short.BYTES];
        for (int i = 0; i < BLOCKS; i++) {
            mixer.mix(block);
            to.put(ByteBuffer.wrap(block).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer());
        }
        return heard;
    }
}
