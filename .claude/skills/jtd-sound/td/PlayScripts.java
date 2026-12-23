package td;

import td.board.GroundMotif;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.sound.mix.Sample;
import td.sound.scene.SoundScene;
import td.tower.upgrade.UpgradeTier;
import td.ui.board.BoardRenderer;
import td.ui.enemy.TurnLengths;
import td.ui.render.RenderFrame;
import td.util.TickRate;
import td.util.TickSpeed;
import td.wave.WaveClock;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

/**
 * A real play of ordinary waves as a script: a pair of every tower on one level, seeded, played by the parts of the
 * performance harness and pulsed as often as the game loop pulses, on a clock that is made up. A wave is
 * sent a while after the one before is cleared, so that a pulse falls between the two at every speed the player has. Lives
 * are unlimited, so no play lists the last life or a defeat.
 */
final class PlayScripts implements SceneScripts.Script {

    /** The highest tier there is: with it and no picks, the two towers of a kind take both sides of every fork. */
    static final int TOP_TIER = UpgradeTier.standard().size() - 1;

    private static final String LEVEL = "The Storm Ridge";
    /** The one level loaded. */
    private static final int GAME = 1;
    static final int PULSES_PER_SECOND = 60;
    /** How many ticks after a clear the next wave is sent. */
    private static final int PAUSE = Math.round(TickRate.TICKS_PER_SECOND);
    /** What was heard last rings out. */
    private static final int TAIL = 3 * Sample.FRAMES_PER_SECOND;

    private final GameEngine engine;
    private final RenderPulse<RenderFrame> pulse;
    private final HarnessPlay play;
    private final Standstill standstill;
    private final TickSpeed speed;
    private final long wavesBefore;
    private final long lastWave;
    private int time = HarnessLoadout.LANDED_AT;
    private int pulses;
    /** The ticks that are due and not run yet. */
    private double due;
    private OptionalLong clearedAt = OptionalLong.empty();

    /**
     * @param round  the first round played, the first of the level being 1
     * @param rounds how many are played
     * @param tier   the highest tier whose nodes the towers buy
     * @param picks  the ids of nodes that the first tower of their kind takes before any other
     */
    PlayScripts(int round, int rounds, TickSpeed speed, int tier, Set<String> picks) {
        LevelDefinition level = level();
        if (round < 1 || rounds < 1 || round + rounds - 1 > level.rounds().size() || speed.isPaused()) {
            throw new IllegalArgumentException("Rounds " + round + " to " + (round + rounds - 1) + " at speed " + speed.multiplier()
                    + ": the level has " + level.rounds().size() + ", and a pause plays none");
        }
        HarnessLoadout loadout = new HarnessLoadout(LEVEL, level, PairedTowers.of(HarnessLoadout.funded(level), tier, picks),
                HarnessSpan.FIGHT, HarnessLoadout.Judged.NONE, begun -> HarnessPlay.from(begun, round - 1));
        this.speed = speed;
        this.engine = HarnessLoadout.newGame();
        this.pulse = pulseOf(this.engine);
        this.play = loadout.begin(this.engine);
        this.standstill = new Standstill(this.engine.getGameWorld().phaseTurn(), TurnLengths::seconds);
        this.wavesBefore = this.waves().started();
        this.lastWave = this.wavesBefore + rounds;
    }

    /** The level every play is of. */
    static LevelDefinition level() {
        return new BuiltInLevelCatalog().levels().stream().filter(each -> each.name().equals(LEVEL)).findFirst().orElseThrow();
    }

    /** The game's own render pulse over {@code engine}. */
    static RenderPulse<RenderFrame> pulseOf(GameEngine engine) {
        BoardRenderer renderer = new BoardRenderer(engine.getGameWorld(), engine::cellHighlight, Optional::empty, List::of,
                engine::getCurrentWaveIndex);
        return new RenderPulse<>(engine, renderer::buildFrame, RenderFrame::askedMood);
    }

    /** {@code scene}, described after tick {@code time}, unless its pulse failed to make one. */
    static SoundScene made(SoundScene scene, int time) {
        if (scene.situation().place() == GroundMotif.NONE) {
            throw new IllegalStateException("The scene could not be made after tick " + time + ": the log says why");
        }
        return scene;
    }

    /** Runs the ticks that are due by this pulse, and describes the moment. */
    @Override
    public SoundScene sceneAt(long frame) {
        if (this.pulses > 0) {
            this.runTicks();
        }
        double seconds = this.pulses / (double) PULSES_PER_SECOND;
        this.pulses++;
        this.standstill.advance(seconds);
        SoundScene scene = made(this.pulse.run(GAME, this.time, Math.min(this.due, 1), seconds, this.speed.multiplier()).scene(),
                this.time);
        if (this.clearedAt.isEmpty() && this.isPlayed()) {
            this.clearedAt = OptionalLong.of(frame);
        }
        return scene;
    }

    @Override
    public boolean isOver(long frame) {
        return this.clearedAt.isPresent() && frame > this.clearedAt.getAsLong() + TAIL;
    }

    /** As the game loop: none falls due while a boss holds the game still. */
    private void runTicks() {
        if (this.standstill.isOn()) {
            return;
        }
        this.due += this.speed.multiplier() * TickRate.TICKS_PER_SECOND / PULSES_PER_SECOND;
        while (this.due >= 1 && !this.standstill.isOn()) {
            this.due--;
            if (this.isWaveDue()) {
                this.play.send();
            }
            this.engine.doTick(++this.time);
        }
    }

    private boolean isWaveDue() {
        WaveClock waves = this.waves();
        boolean first = waves.started() == this.wavesBefore;
        return first || waves.started() < this.lastWave && !waves.out() && this.time >= waves.endTick() + PAUSE;
    }

    private boolean isPlayed() {
        return this.play.isOver() || this.waves().started() == this.lastWave && !this.waves().out();
    }

    private WaveClock waves() {
        return this.engine.getGameWorld().waves().clock();
    }
}
