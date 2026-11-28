package td.fixtures;

import td.GameEngine;
import td.util.RandomSource;
import td.world.GameHost;

/**
 * A {@link GameHost} that forwards to a real engine like the UI does, minus Swing, so tests see
 * real state transitions. Bound after construction, since the engine needs its host first.
 */
public class FakeGameHost implements GameHost {

    private GameEngine engine;

    public static GameEngine newBoundEngine() {
        FakeGameHost host = new FakeGameHost();
        GameEngine engine = new GameEngine(host);
        host.bind(engine);
        return engine;
    }

    public static GameEngine newBoundEngine(RandomSource random) {
        FakeGameHost host = new FakeGameHost();
        GameEngine engine = new GameEngine(host, random);
        host.bind(engine);
        return engine;
    }

    void bind(GameEngine engine) {
        this.engine = engine;
    }

    @Override
    public void clearCell(int x, int y) {
        this.engine.clearCell(x, y);
    }
}
