package td;

import td.damage.Damage;
import td.damage.DamageUnits;
import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.level.LevelDefinition;
import td.path.Point;
import td.path.Vec2;
import td.sound.mix.Sample;
import td.sound.scene.SoundScene;
import td.spell.AimInput;
import td.spell.CastRequest;
import td.spell.LevelSpell;
import td.spell.LevelSpellSet;
import td.spell.SpellSource;
import td.tower.Tower;
import td.tower.TowerFactory.Type;
import td.ui.render.RenderFrame;
import td.util.TickSpeed;
import td.wave.RoundDefinition;

import java.util.Comparator;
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

    /** More than it takes to bring any enemy down whose health nothing holds. */
    private static final int MOST_BLOWS = 1000;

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
        this(speed, overAt, PlayScripts.level().withRounds(List.of(RoundDefinition.of(lanes))));
    }

    /** @param overAt when it ends, in seconds */
    protected PlayedTowers(TickSpeed speed, double overAt, LevelDefinition level) {
        this.engine = HarnessLoadout.funded(level);
        this.game = new PulsedGame(this.engine, speed, () -> {
        });
        this.overAt = overAt;
        this.engine.getGameWorld().playtestHooks().add(_ -> this.beforeTowersAct());
    }

    /**
     * The Rift with a round for each of {@code spirals}, which come on its first lane alone, and its Breach open after
     * {@code opensAfter} of them.
     */
    protected static LevelDefinition rift(int opensAfter, String... spirals) {
        return PlayScripts.level("The Rift").withSpells(LevelSpellSet.basic(LevelSpell.MORALE).withAdvanced(LevelSpell.BREACH, opensAfter))
                .withRounds(Stream.of(spirals).map(spiral -> RoundDefinition.of(spiral, "", "")).toList());
    }

    /** The Amber Hive as it is played, for the spells of both its acts. */
    protected static LevelDefinition hive() {
        return PlayScripts.level("The Amber Hive");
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
        this.plan(at, "every " + body + " falls", () -> this.listed()
                .filter(mob -> !mob.isDead() && mob.definition().archetype() == body).forEach(PlayedTowers::bringDown));
    }

    static void bringDown(EnemyMob mob) {
        mob.doDamage(Damage.magic(Integer.MAX_VALUE / 2));
    }

    /** Brings down the living enemy that is furthest along. */
    protected final void fellFirst(double at) {
        this.acts.plan(at, "the first falls", () -> this.living().min(Comparator.comparingDouble(EnemyMob::distanceToExit)).ifPresent(PlayedTowers::bringDown));
    }

    /** Hurts every living enemy of the kind {@code body} until less than {@code share} of its health is left. */
    protected final void hurt(double at, BodyArchetype body, double share) {
        this.plan(at, "every " + body + " is hurt below " + share + " of its health",
                () -> this.living(body).forEach(mob -> this.hurtBelow(mob, share)));
    }

    /** Gives up, and says so, where something holds its health up. */
    final void hurtBelow(EnemyMob mob, double share) {
        for (int blow = 0; blow < MOST_BLOWS && mob.getHealthFraction() >= share; blow++) {
            mob.doDamage(Damage.magic(Math.max(1, mob.getMaxHealthPoints() * DamageUnits.PER_POINT / 20)));
        }
        if (mob.getHealthFraction() >= share) {
            this.tell("  its health is held at " + mob.getHealthFraction());
        }
    }

    /** Plans {@code does} for {@code at} seconds in, in the order of time, and prints {@code words} as it comes. */
    final void plan(double at, String words, Runnable does) {
        this.acts.plan(at, words, does);
    }

    /** Has the player cast {@code spell} of the level's on the living enemy that is furthest along. */
    protected final void castOnTheFirst(double at, LevelSpell spell) {
        this.acts.plan(at, "the player casts " + spell, () -> this.living().min(Comparator.comparingDouble(EnemyMob::distanceToExit))
                .ifPresent(mob -> this.engine.getGameWorld().spells().request(
                        new CastRequest(new SpellSource.OfLevel(spell), 0, new AimInput.AtPoint(mob.position())))));
    }

    /** Has the player cast {@code spell} of the level's on the tower built first. */
    protected final void castOnATower(double at, LevelSpell spell) {
        this.acts.plan(at, "the player casts " + spell + " on a tower", () -> {
            Tower tower = this.engine.getTowers().getFirst();
            this.engine.getGameWorld().spells().request(new CastRequest(new SpellSource.OfLevel(spell), 0,
                    new AimInput.AtPoint(new Vec2(tower.getX(), tower.getY()))));
        });
    }

    /** Has the player cast {@code spell} of the level's on the middle of the cell {@code x}, {@code y}. */
    protected final void castAt(double at, LevelSpell spell, int x, int y) {
        this.acts.plan(at, "the player casts " + spell + " on " + x + "," + y, () -> {
            int scale = this.engine.getGameWorld().getBoard().scale();
            this.engine.getGameWorld().spells().request(new CastRequest(new SpellSource.OfLevel(spell), 0,
                    new AimInput.AtPoint(new Vec2((x + 0.5f) * scale, (y + 0.5f) * scale))));
        });
    }

    /** Sends a round and ends it again {@code rounds} times, one a second, for a later one to come next. */
    protected final void passRounds(double at, int rounds) {
        for (int round = 0; round < rounds; round++) {
            this.send(at + round);
            this.endWave(at + round + 0.5);
        }
    }

    private Stream<DefinedEnemyMob> living() {
        return this.listed().filter(EnemyMob::validTarget);
    }

    final Stream<DefinedEnemyMob> living(BodyArchetype body) {
        return this.living().filter(mob -> mob.definition().archetype() == body);
    }

    /** Every enemy of the round, dead ones and those yet to come too. */
    final Stream<DefinedEnemyMob> listed() {
        return Stream.of(this.engine.getGameWorld().enemies().getEnemies()).map((EnemyMob mob) -> mob.accept(EnemyMobVisitor.AS_DEFINED));
    }

    final boolean standsStill() {
        return this.engine.getGameWorld().phaseTurn().isOn();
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
        this.tellMore();
        return scene;
    }

    /** Prints what else changed since the scene before; asked at each scene. */
    protected void tellMore() {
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

    final void tell(String words) {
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
