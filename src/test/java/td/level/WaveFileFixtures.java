package td.level;

import java.nio.file.Path;
import java.util.function.Function;

/** Made-up levels with their wave files in a test's own folder. */
public final class WaveFileFixtures {

    private WaveFileFixtures() {
    }

    /** One level, made by {@code level} of what {@code <id>.waves} in {@code folder} says. */
    public static LevelWaveFiles filesIn(Path folder, String id, Function<LevelWaves, LevelDefinition> level) {
        return LevelWaveFiles.in(folder, new LevelSource(id, level));
    }
}
