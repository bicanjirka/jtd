package td;

import td.damage.Damage;
import td.enemy.BodyArchetype;
import td.enemy.EnemyMobVisitor;
import td.path.Point;
import td.sound.mix.Sample;
import td.sound.scene.SoundScene;
import td.tower.Tower;
import td.tower.TowerFactory.Type;
import td.ui.render.RenderFrame;
import td.util.TickSpeed;
import td.wave.RoundDefinition;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * A real play of one round of its own against towers set by hand, whose spells cast themselves and are made ready
 * at set moments: for what a play of the level's rounds seldom comes to. It prints each act with its time, to be
 * read beside the list of what was heard, and each tower as it is stopped and as it goes on: its state, which is told
 * between waves too, and not what is to be heard of it. The spells and the money are given.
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
        Tower tower = HarnessBoard.place(this.engine, type, new Point(x, y));
        HarnessBoard.buyNamed(tower, Set.of(nodes));
        HarnessBoard.requireBought(Set.of(nodes), List.of(tower));
        // No ring of its range over what it does.
        this.engine.unSelectTower();
    }

    /** Builds a tower as {@link #build} does, {@code at} seconds in, and sells it {@code seconds} later. */
    protected final void buildFor(double at, double seconds, Type type, int x, int y, String... nodes) {
        this.acts.plan(at, "a " + type + " with " + List.of(nodes), () -> this.build(type, x, y, nodes));
        this.acts.plan(at + seconds, "it is sold", () -> this.engine.getGameWorld().towers().sell(this.engine.getTowers().getLast()));
    }

    protected final void send(double at) {
        this.acts.plan(at, "the wave is sent", this.engine::requestNextWave);
    }

    protected final void readyAll(double at) {
        this.acts.plan(at, "every spell is made ready", this::readyAll);
    }

    private void readyAll() {
        this.engine.getTowers().forEach(Tower::readyAbilities);
    }

    /**
     * Has every tower cast on the last tick before the wave is over, with no pulse between the two: a rifle, which aims
     * for {@code aimTicks} and starts its cooldown as it fires, begins at {@code at}, and every other spell is made ready as it fires.
     */
    protected final void readyAllAsTheWaveEnds(double at, int aimTicks) {
        this.acts.plan(at, "the rifles take aim", () -> {
            this.engine.getTowers().stream().filter(tower -> tower.getType() == Type.SNIPER).forEach(Tower::readyAbilities);
            this.leave(aimTicks - 1, () -> {
                this.tell("every spell is ready, and the wave is over a tick later");
                this.readyAll();
                this.game.hurry();
                this.leave(1, () -> {
                    this.tellCasts();
                    this.clearEnemies();
                });
            });
        });
    }

    /** Leaves {@code act} for the tick that comes {@code ticks} after this one. */
    private void leave(int ticks, Runnable act) {
        this.left = Optional.of(ticks == 1 ? act : () -> this.leave(ticks - 1, act));
    }

    /** Tells of each tower the spell it cast last, or that it cast none lately, whatever is to be heard of it. */
    private void tellCasts() {
        for (Tower tower : this.engine.getTowers()) {
            this.tell(tower.lastPlayerCast(this.game.time()).map(cast -> "  cast at tick " + cast.tick() + ": " + cast.spell())
                    .orElse("  no cast") + " by " + tower.getType() + " " + this.cellOf(tower));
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
        String name = this.cellOf(tower);
        boolean now = tower.isJammed() || tower.isBlinded() || tower.isFrozen();
        if (now && this.stopped.add(name)) {
            this.tell("  stopped: " + name);
        } else if (!now && this.stopped.remove(name)) {
            this.tell("  goes on: " + name);
        }
    }

    private String cellOf(Tower tower) {
        int scale = this.engine.getGameWorld().getBoard().scale();
        return tower.getBoardX() / scale + "," + tower.getBoardY() / scale;
    }

    private void tell(String words) {
        System.out.printf(Locale.ROOT, "%6.2f  tick %d  %s%n", this.game.seconds(), this.game.time(), words);
    }

    @Override
    public final Optional<RenderFrame> seen() {
        return this.game.seen();
    }

    @Override
    public final boolean isOver(long frame) {
        return frame >= this.overAt * Sample.FRAMES_PER_SECOND;
    }
}
