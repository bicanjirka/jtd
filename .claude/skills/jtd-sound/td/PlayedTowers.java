package td;

import td.damage.Damage;
import td.enemy.BodyArchetype;
import td.enemy.EnemyMobVisitor;
import td.path.Point;
import td.sound.mix.Sample;
import td.sound.scene.SoundScene;
import td.tower.Tower;
import td.tower.TowerFactory.Type;
import td.tower.spell.SpellCaster;
import td.util.TickSpeed;
import td.wave.RoundDefinition;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * A real play of one round of its own against towers set by hand, whose spells cast themselves and whose bars are filled
 * at set moments: for what a play of the level's rounds seldom comes to. It prints each act with its time, to be
 * read beside the list of what was heard, and each tower as it is stopped and as it goes on: its state, which is told
 * between waves too, and not what is to be heard of it. The bars and the money are given.
 */
public abstract class PlayedTowers implements SceneScripts.Script {

    private final GameEngine engine;
    private final PulsedGame game;
    private final double overAt;
    private final TimedActs acts = new TimedActs(this::tell);
    private final Set<String> stopped = new TreeSet<>();
    /** What the tick before left for this one. */
    private Optional<Runnable> left = Optional.empty();

    /**
     * @param overAt when it ends, in seconds
     * @param lanes  what comes, a wave script a lane
     */
    protected PlayedTowers(TickSpeed speed, double overAt, String... lanes) {
        this.engine = HarnessLoadout.funded(PlayScripts.level().withRounds(List.of(RoundDefinition.of(lanes))));
        this.game = new PulsedGame(this.engine, speed, () -> {
        });
        this.overAt = overAt;
        this.engine.getGameWorld().playtestHooks().add(_ -> this.beforeTowersAct());
    }

    private void beforeTowersAct() {
        Optional<Runnable> due = this.left;
        this.left = Optional.empty();
        due.ifPresent(Runnable::run);
        this.acts.doDue(this.game.seconds());
    }

    /** Builds a tower on the cell {@code x}, {@code y} with {@code nodes} and those on the way to each. */
    protected final void build(Type type, int x, int y, String... nodes) {
        HarnessBoard.buyNamed(HarnessBoard.place(this.engine, type, new Point(x, y)), Set.of(nodes));
    }

    protected final void send(double at) {
        this.acts.plan(at, "the wave is sent", this.engine::requestNextWave);
    }

    protected final void fillBars(double at) {
        this.acts.plan(at, "every bar is filled", this::fillBars);
    }

    private void fillBars() {
        this.engine.getTowers().forEach(Tower::fillAbilityBars);
    }

    /** Fills the bars, and ends the wave on the tick after: what is cast then has a tick and no more. */
    protected final void fillBarsAsTheWaveEnds(double at) {
        this.acts.plan(at, "every bar is filled, and the wave is over a tick later", () -> {
            this.fillBars();
            this.left = Optional.of(() -> {
                this.tellSpent();
                this.clearEnemies();
            });
        });
    }

    /** Tells each tower whose bar was full and is not: it has cast its spell, whatever is to be heard of it. */
    private void tellSpent() {
        for (Tower tower : this.engine.getTowers()) {
            tower.spellCaster().map(SpellCaster::offer).filter(offer -> !offer.ready())
                    .ifPresent(offer -> this.tell("  cast: " + offer.spell() + " by " + tower.getBoardX() + "," + tower.getBoardY()));
        }
    }

    /** Brings down every living enemy of the kind {@code body}. */
    protected final void fell(double at, BodyArchetype body) {
        this.acts.plan(at, "every " + body + " falls", () -> Stream.of(this.engine.getGameWorld().enemies().getEnemies())
                .filter(mob -> !mob.isDead() && mob.accept(EnemyMobVisitor.AS_DEFINED).definition().archetype() == body)
                .forEach(mob -> mob.doDamage(Damage.magic(Integer.MAX_VALUE / 2))));
    }

    /** Takes every enemy off the board, which ends the wave. */
    protected final void endWave(double at) {
        this.acts.plan(at, "the wave is over", this::clearEnemies);
    }

    private void clearEnemies() {
        this.engine.getGameWorld().enemies().clear();
    }

    @Override
    public final SoundScene sceneAt(long frame) {
        SoundScene scene = this.game.nextScene();
        for (Tower tower : this.engine.getTowers()) {
            this.tellStopped(tower);
        }
        return scene;
    }

    private void tellStopped(Tower tower) {
        String name = tower.getBoardX() + "," + tower.getBoardY();
        boolean now = tower.isJammed() || tower.isBlinded() || tower.isFrozen();
        if (now && this.stopped.add(name)) {
            this.tell("  stopped: " + name);
        } else if (!now && this.stopped.remove(name)) {
            this.tell("  goes on: " + name);
        }
    }

    private void tell(String words) {
        System.out.printf(Locale.ROOT, "%6.2f  tick %d  %s%n", this.game.seconds(), this.game.time(), words);
    }

    @Override
    public final boolean isOver(long frame) {
        return frame >= this.overAt * Sample.FRAMES_PER_SECOND;
    }
}
