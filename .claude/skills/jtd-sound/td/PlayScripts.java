package td;

import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.sound.mix.Sample;
import td.sound.scene.SoundScene;
import td.tower.upgrade.UpgradeTier;
import td.ui.render.RenderFrame;
import td.util.TickRate;
import td.util.TickSpeed;
import td.wave.WaveClock;

import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

/**
 * A real play of ordinary waves as a script: a pair of every tower on one level, or the towers it is given, seeded, played
 * by the parts of the performance harness and pulsed as often as the game loop pulses, on a clock that is made up. A wave is
 * sent a while after the one before is cleared, so that a pulse falls between the two at every speed the player has. Lives
 * are unlimited, so no play lists the last life or a defeat.
 */
final class PlayScripts implements SceneScripts.Script {

    /** The highest tier there is: with it and no picks, the two towers of a kind take both sides of every fork. */
    static final int TOP_TIER = UpgradeTier.standard().size() - 1;

    private static final String LEVEL = "The Storm Ridge";
    /** In seconds: how long after a clear the next wave is sent, unless a play asks for more. */
    static final double PAUSE = 1;
    /** What was heard last rings out. */
    private static final int TAIL = 3 * Sample.FRAMES_PER_SECOND;

    private final GameEngine engine;
    private final HarnessPlay play;
    private final PulsedGame game;
    private final double calm;
    private final long wavesBefore;
    private final long lastWave;
    private OptionalLong clearedAt = OptionalLong.empty();

    /**
     * @param round  the first round played, the first of the level being 1
     * @param rounds how many are played
     * @param tier   the highest tier whose nodes the towers buy
     * @param picks  the ids of nodes that the first tower of their kind takes before any other
     * @param calm   in seconds: how long after a clear the next wave is sent
     */
    PlayScripts(LevelDefinition level, int round, int rounds, TickSpeed speed, int tier, Set<String> picks, double calm) {
        this(level, round, rounds, speed, PairedTowers.of(HarnessLoadout.funded(level.fromRound(round)), tier, picks), calm);
    }

    /**
     * @param round  the first round played, the first of the level being 1
     * @param rounds how many are played
     * @param board  the towers that play them
     */
    PlayScripts(int round, int rounds, TickSpeed speed, HarnessBoard board) {
        this(level(), round, rounds, speed, board, PAUSE);
    }

    private PlayScripts(LevelDefinition level, int round, int rounds, TickSpeed speed, HarnessBoard board, double calm) {
        if (round < 1 || rounds < 1 || round + rounds - 1 > level.rounds().size() || speed.isPaused()) {
            throw new IllegalArgumentException("Rounds " + round + " to " + (round + rounds - 1) + " at speed " + speed.multiplier()
                    + ": the level has " + level.rounds().size() + ", and a pause plays none");
        }
        HarnessLoadout loadout = new HarnessLoadout(level.name(), level, board,
                HarnessSpan.FIGHT, HarnessLoadout.Judged.NONE, begun -> HarnessPlay.from(begun, round - 1));
        this.calm = calm;
        this.engine = HarnessLoadout.newGame();
        this.play = loadout.begin(this.engine);
        this.game = new PulsedGame(this.engine, speed, this::sendDueWave);
        this.wavesBefore = this.waves().started();
        this.lastWave = this.wavesBefore + rounds;
    }

    /** The level a play is of that names none. */
    static LevelDefinition level() {
        return level(LEVEL);
    }

    static LevelDefinition level(String name) {
        return new BuiltInLevelCatalog().levels().stream().filter(each -> each.name().equals(name)).findFirst().orElseThrow();
    }

    @Override
    public SoundScene sceneAt(long frame) {
        SoundScene scene = this.game.nextScene();
        if (this.clearedAt.isEmpty() && this.isPlayed()) {
            this.clearedAt = OptionalLong.of(frame);
        }
        return scene;
    }

    @Override
    public Optional<RenderFrame> seen() {
        return this.game.seen();
    }

    @Override
    public boolean isOver(long frame) {
        return this.clearedAt.isPresent() && frame > this.clearedAt.getAsLong() + TAIL;
    }

    private void sendDueWave() {
        if (this.isWaveDue()) {
            this.play.send();
        }
    }

    private boolean isWaveDue() {
        WaveClock waves = this.waves();
        boolean first = waves.started() == this.wavesBefore;
        return first || waves.started() < this.lastWave && !waves.out() && this.game.time() >= waves.endTick() + this.calm * TickRate.TICKS_PER_SECOND;
    }

    private boolean isPlayed() {
        return this.play.isOver() || this.waves().started() == this.lastWave && !this.waves().out();
    }

    private WaveClock waves() {
        return this.engine.getGameWorld().waves().clock();
    }
}
