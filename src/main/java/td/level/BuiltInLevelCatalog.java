package td.level;

import td.util.GameStartupException;

import java.util.List;

/**
 * The game's own levels: each in a package-private class of its own, so editing one level touches one file, with an enemy
 * only that level uses beside it, and its waves in a file ({@link LevelWaveFiles}), read anew by every call.
 */
public class BuiltInLevelCatalog implements LevelCatalog {

    @Override
    public List<LevelDefinition> levels() {
        LevelWaveFiles files = LevelWaveFiles.builtIn();
        return files.names().stream().map(files::read)
                .map(written -> written.level().orElseThrow(() -> new GameStartupException(written.problem()))).toList();
    }
}
