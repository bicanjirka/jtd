package td;

import td.dev.DevControls;
import td.enemy.Rank;

import java.util.Locale;

/** How the enemies of one play of the harness come, and when the play is over. */
interface HarnessPlay {

    /** Before each tick: sends whatever is due. */
    void send();

    /** Whether nothing is left to play. */
    boolean isOver();

    /** The rounds of {@code engine}'s level from {@code first} on, the first being 0, the next sent as soon as one is cleared. */
    static HarnessPlay from(GameEngine engine, int first) {
        jump(engine, first);
        return new HarnessPlay() {
            @Override
            public void send() {
                engine.nextWave();
            }

            @Override
            public boolean isOver() {
                return engine.outcome().isOver();
            }
        };
    }

    /** Only the round {@code round}, the first being 0. */
    static HarnessPlay round(GameEngine engine, int round) {
        jump(engine, round);
        return new HarnessPlay() {
            private boolean sent;

            @Override
            public void send() {
                this.sent |= engine.nextWave();
            }

            @Override
            public boolean isOver() {
                return engine.outcome().isOver() || this.sent && engine.isWaveReady();
            }
        };
    }

    /** Between rounds, the enemy {@code id} as a Boss and whatever it brings, sent as the dev panel sends it. */
    static HarnessPlay alone(GameEngine engine, String id) {
        DevControls dev = new DevControls(engine.getGameWorld(), engine::cellHighlight, engine::roundsBefore);
        dev.spawnWave(Rank.BOSS.name().toLowerCase(Locale.ROOT) + " " + id, Rank.BOSS, 0);
        dev.runPending();
        return new HarnessPlay() {
            @Override
            public void send() {
                // It is out already.
            }

            @Override
            public boolean isOver() {
                return engine.outcome().isOver() || engine.isWaveReady() && engine.getGameWorld().enemies().aliveCount() == 0;
            }
        };
    }

    private static void jump(GameEngine engine, int round) {
        engine.requestJumpToWave(round + 1);
        engine.doTick(HarnessLoadout.LANDED_AT);
    }
}
