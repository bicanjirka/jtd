package td.scripts;

import td.SceneScripts;
import td.sound.mix.Sample;
import td.sound.mix.SoundRequest;
import td.sound.scene.Cue;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.SoundScene;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;

/**
 * What the dev panel asks for, in a scene that holds nothing: a cue is played, then a take of it is laid into the folder of
 * takes to be tried, which is heard only once the sounds were loaded again. The take is the file of another cue, so the two
 * can be told apart by their samples. Needs {@code -Djtd.sound.folder=<folder>}; it makes the folder, and in it writes and
 * deletes only the one file.
 */
public final class TakeReloaded implements SceneScripts.Script {

    private static final Cue PLAYED = Cue.UI_BUILD;
    private static final Cue LAID_OVER_IT = Cue.UI_SELL;
    private static final long PLAY_AT = 1;
    private static final long CHANGE_AT = 2;
    private static final long PLAY_UNCHANGED_AT = 3;
    private static final long RELOAD_AT = 4;
    private static final long PLAY_CHANGED_AT = 5;
    private static final long OVER_AT = 7;

    private final Path tried;

    public TakeReloaded() throws IOException {
        Path folder = Path.of(Optional.ofNullable(System.getProperty("jtd.sound.folder"))
                .orElseThrow(() -> new IllegalArgumentException("Say where takes are tried: -Djtd.sound.folder=<folder>")));
        Files.createDirectories(folder);
        this.tried = folder.resolve(PLAYED.id() + ".1.wav");
        Files.deleteIfExists(this.tried);
    }

    @Override
    public SoundScene sceneAt(long frame) {
        return SoundScene.of(1, Situation.at(SoundPlace.STORM), List.of());
    }

    @Override
    public List<SoundRequest> requestsAt(long frame) {
        if (isAt(CHANGE_AT, frame)) {
            this.layTake();
        }
        if (isAt(RELOAD_AT, frame)) {
            return List.of(new SoundRequest.Reload());
        }
        boolean plays = isAt(PLAY_AT, frame) || isAt(PLAY_UNCHANGED_AT, frame) || isAt(PLAY_CHANGED_AT, frame);
        return plays ? List.of(new SoundRequest.Play(PLAYED)) : List.of();
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= OVER_AT * Sample.FRAMES_PER_SECOND;
    }

    private static boolean isAt(long second, long frame) {
        return frame == second * Sample.FRAMES_PER_SECOND;
    }

    private void layTake() {
        try (InputStream other = TakeReloaded.class.getResourceAsStream("/sound/" + LAID_OVER_IT.id() + ".1.wav")) {
            Files.copy(other, this.tried, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
