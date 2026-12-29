package td.scripts;

import td.SceneScripts;
import td.sound.mix.Sample;
import td.sound.mix.SampleSource;
import td.sound.mix.SoundBank;
import td.sound.scene.Situation;
import td.sound.scene.SoundPlace;
import td.sound.scene.SoundScene;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** A calm level whose music is loaded only some seconds after it was asked for, and joins where its clock stands by then. */
public final class StemComesLate implements SceneScripts.Script {

    private static final String MUSIC = "mus.";
    private static final long LATE_BY = 5L * Sample.FRAMES_PER_SECOND;
    private static final long OVER_AT = 20L * Sample.FRAMES_PER_SECOND;

    private final Set<String> heldBack = new LinkedHashSet<>();
    private long now;

    @Override
    public SoundScene sceneAt(long frame) {
        this.now = frame;
        return SoundScene.of(1, Situation.at(SoundPlace.STORM), List.of());
    }

    @Override
    public SampleSource samplesOf(SampleSource loader) {
        return new SampleSource() {
            @Override
            public SoundBank bank() {
                if (StemComesLate.this.now >= LATE_BY && !StemComesLate.this.heldBack.isEmpty()) {
                    StemComesLate.this.heldBack.forEach(loader::want);
                    StemComesLate.this.heldBack.clear();
                }
                return loader.bank();
            }

            @Override
            public void want(String name) {
                if (name.startsWith(MUSIC)) {
                    StemComesLate.this.heldBack.add(name);
                } else {
                    loader.want(name);
                }
            }

            @Override
            public void forget(Collection<String> names) {
                loader.forget(names);
            }

            @Override
            public void reload() {
                loader.reload();
            }
        };
    }

    @Override
    public boolean isOver(long frame) {
        return frame >= OVER_AT;
    }
}
