package td.sound.play;

import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import td.fixtures.CapturedLog;
import td.sound.mix.MusicSets;
import td.sound.mix.Sample;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

class SampleLoaderTest {

    /** Long enough for a sample to be handed over while it is decoded. */
    private static final int LONG_FRAMES = 6 * Sample.FRAMES_PER_SECOND;
    /** Where the last page of an Ogg file states how many frames there are, from its mark on. */
    private static final int STATED_AT = 6;

    @TempDir
    private Path folder;
    private final Queue<Runnable> tasks = new ArrayDeque<>();
    private SoundFiles files;

    @BeforeEach
    void readFromTheFolderAlone() throws IOException {
        URL unreadable = this.folder.toUri().toURL();
        Function<String, Optional<URL>> onlyFirstTakes = name -> name.endsWith(".1.wav") ? Optional.of(unreadable) : Optional.empty();
        this.files = new SoundFiles(onlyFirstTakes, SoundFiles.in(this.folder));
    }

    @Test
    void whatIsWantedNowIsLoadedBeforeWhatWasWantedAhead() throws IOException {
        this.writeWav("ahead");
        this.writeWav("now");
        SampleLoader loader = new SampleLoader(this.files, this.tasks::add);
        loader.wantAhead("ahead");
        loader.want("now");

        this.tasks.remove().run();
        boolean aheadCameFirst = !loader.bank().takes("ahead").isEmpty();
        boolean nowCameFirst = !loader.bank().takes("now").isEmpty();
        this.tasks.remove().run();

        assertThat(nowCameFirst).isTrue();
        assertThat(aheadCameFirst).isFalse();
        assertThat(loader.bank().takes("ahead")).as("in its turn").hasSize(1);
    }

    @Test
    void whatIsHandedOverOfALongSampleIsThereAlready() throws IOException {
        List<short[]> handedOver = new ArrayList<>();

        Sample whole = VorbisFile.read(aLongFile(), begun -> handedOver.add(begun.frames().clone()));

        assertThat(handedOver).isNotEmpty();
        assertThat(handedOver.stream().map(SampleLoaderTest::filledTo)).isSorted().doesNotHaveDuplicates().doesNotContain(0);
        assertThat(handedOver).allSatisfy(part -> assertThat(part).startsWith(Arrays.copyOf(whole.frames(), filledTo(part))));
    }

    @Test
    void aLongSampleThatFailsOnItsWayIsTakenBack() throws IOException {
        Files.write(this.folder.resolve("broken.1.ogg"), statingMoreThanItHas(aLongFile()));
        SampleLoader loader = new SampleLoader(this.files, Runnable::run);

        try (CapturedLog log = new CapturedLog(SampleLoader.class)) {
            loader.want("broken");

            assertThat(log.atLevel(Level.ERROR)).isNotEmpty();
        }
        assertThat(loader.bank().takes("broken")).isEmpty();
    }

    /** How many samples at the beginning of {@code part} were written: all after them are silent. */
    private static int filledTo(short[] part) {
        int end = part.length;
        while (end > 0 && part[end - 1] == 0) {
            end--;
        }
        return end;
    }

    private void writeWav(String name) throws IOException {
        byte[] frames = new byte[Sample.FRAMES_PER_SECOND / 100 * Short.BYTES];
        AudioFormat format = new AudioFormat(Sample.FRAMES_PER_SECOND, Short.SIZE, 1, true, false);
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(frames), format, frames.length / Short.BYTES),
                AudioFileFormat.Type.WAVE, this.folder.resolve(name + ".1.wav").toFile());
    }

    /** The shortest there is of the music that is long. */
    private static byte[] aLongFile() {
        SoundFiles inGame = SoundFiles.inGame();
        return MusicSets.inGame().files().stream().map(name -> bytesOf(inGame.builtIn(name).getFirst().file()))
                .filter(file -> framesOf(file) > LONG_FRAMES).min(Comparator.comparingLong(SampleLoaderTest::framesOf)).orElseThrow();
    }

    private static byte[] statingMoreThanItHas(byte[] file) {
        byte[] changed = file.clone();
        int lastPage = changed.length - 1;
        while (changed[lastPage] != 'O' || changed[lastPage + 1] != 'g' || changed[lastPage + 2] != 'g' || changed[lastPage + 3] != 'S') {
            lastPage--;
        }
        changed[lastPage + STATED_AT + 2]++;
        return changed;
    }

    private static byte[] bytesOf(URL file) {
        try (InputStream opened = file.openStream()) {
            return opened.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static long framesOf(byte[] file) {
        try {
            return VorbisFile.statedLength(file);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
