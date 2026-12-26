package td.sound.play;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.sound.mix.MusicSets;
import td.sound.mix.Sample;
import td.sound.scene.Cue;
import td.util.GameStartupException;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Finds the takes of a sound by its name: {@code <name>.<take>.<extension>}, the takes counted from 1 without a gap, in the
 * game's own files and in a folder of takes to be tried in their place.
 */
public final class SoundFiles {

    private static final Logger LOG = LoggerFactory.getLogger(SoundFiles.class);

    /** The system property that names the folder of takes to try. */
    private static final String FOLDER = "jtd.sound.folder";
    private static final String IN_GAME = "/sound/";

    private final Function<String, Optional<URL>> builtIn;
    private final Function<String, Optional<URL>> tried;

    /** One file of a sound. */
    record Take(URL file, Format format) {

        /**
         * @param begun handed what is there already of a long one while the rest is decoded, as {@link VorbisFile#read} says
         * @throws IOException where it cannot be read or is not what its name says
         */
        Sample read(Consumer<Sample> begun) throws IOException {
            try (InputStream opened = this.file.openStream()) {
                return this.format.reader.read(opened.readAllBytes(), begun);
            }
        }
    }

    /** How a file is told apart by its name, and read. */
    private enum Format {
        WAV(".wav", (file, _) -> WavFile.read(file)),
        OGG(".ogg", VorbisFile::read);

        private final String extension;
        private final Reader reader;

        Format(String extension, Reader reader) {
            this.extension = extension;
            this.reader = reader;
        }

        /** Decodes the bytes of a whole file. */
        @FunctionalInterface
        private interface Reader {
            Sample read(byte[] file, Consumer<Sample> begun) throws IOException;
        }
    }

    /**
     * @param builtIn finds a file of the game by its full name
     * @param tried   finds a file that is to be tried, in the same way
     * @throws GameStartupException where a cue or a stem of the music has no first take among the built-in ones
     */
    SoundFiles(Function<String, Optional<URL>> builtIn, Function<String, Optional<URL>> tried) {
        this.builtIn = builtIn;
        this.tried = tried;
        List<String> silent = Stream.concat(Arrays.stream(Cue.values()).map(Cue::id), MusicSets.inGame().files().stream())
                .filter(name -> take(name, 1, builtIn).isEmpty()).toList();
        if (!silent.isEmpty()) {
            throw new GameStartupException("No file for the first take of the sounds " + String.join(", ", silent));
        }
    }

    /** The game's own files, and those of the folder that {@code jtd.sound.folder} names. */
    public static SoundFiles inGame() {
        return new SoundFiles(name -> Optional.ofNullable(SoundFiles.class.getResource(IN_GAME + name)),
                Optional.ofNullable(System.getProperty(FOLDER)).map(Path::of).<Function<String, Optional<URL>>>map(SoundFiles::in)
                        .orElse(_ -> Optional.empty()));
    }

    /** Finds files in {@code folder}, whatever lies there when it is asked. */
    static Function<String, Optional<URL>> in(Path folder) {
        if (!Files.isDirectory(folder)) {
            LOG.warn("No folder {}, so the sounds are the game's own", folder.toAbsolutePath());
        }
        return name -> Optional.of(folder.resolve(name)).filter(Files::isRegularFile).map(SoundFiles::urlOf);
    }

    /** The game's own takes of {@code name}, in their order; none where it has no file. */
    List<Take> builtIn(String name) {
        return takes(name, this.builtIn);
    }

    /** The takes of {@code name} that are to be heard in the place of all the game's own; usually none. */
    List<Take> tried(String name) {
        return takes(name, this.tried);
    }

    private static List<Take> takes(String name, Function<String, Optional<URL>> files) {
        return IntStream.iterate(1, number -> number + 1).mapToObj(number -> take(name, number, files)).takeWhile(Optional::isPresent)
                .flatMap(Optional::stream).toList();
    }

    private static Optional<Take> take(String name, int number, Function<String, Optional<URL>> files) {
        return Arrays.stream(Format.values())
                .flatMap(format -> files.apply(name + "." + number + format.extension).map(file -> new Take(file, format)).stream()).findFirst();
    }

    private static URL urlOf(Path file) {
        try {
            return file.toUri().toURL();
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("Not a file: " + file, e);
        }
    }
}
