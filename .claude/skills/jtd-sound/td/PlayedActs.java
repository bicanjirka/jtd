package td;

import td.cell.CellGrid;
import td.economy.EconomyDelta;
import td.path.Point;
import td.save.GameSave;
import td.sound.mix.Sample;
import td.sound.scene.SoundScene;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.spell.AimInput;
import td.spell.CastRequest;
import td.spell.SpellSource;
import td.stat.TowerFreeze;
import td.tower.Tower;
import td.tower.TowerFactory.Type;
import td.ui.render.RenderFrame;
import td.util.RandomSource;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * A real play of what the player does to towers, one act after another: built, bought for and sold in a pause, a tier
 * opened, a cast refused, every spell of a tower made ready in turn, a ready tower frozen and thawed; then a save loaded,
 * a wave started again and the level loaded anew, after which nothing put back may be heard. It prints each act with its
 * time, to be read beside the list of what was heard. The clock and the enemies are the game's; the money, the XP, the
 * ready abilities and the freeze are given.
 */
public class PlayedActs implements SceneScripts.Script {

    /** A tower that casts a spell, and the nodes that give it the spell. */
    private record SpellTower(Type type, Set<String> nodes) {
    }

    private static final List<SpellTower> SPELLS = List.of(
            new SpellTower(Type.SNIPER, Set.of("sniper.long_shot")),
            new SpellTower(Type.BURST, Set.of("burst.storm_cloud")),
            new SpellTower(Type.BURST, Set.of("burst.effigy")),
            new SpellTower(Type.MORTAR, Set.of("mortar.air_strike")),
            new SpellTower(Type.SCORCHER, Set.of("scorcher.daemons_blood", "scorcher.unchained")),
            new SpellTower(Type.SCORCHER, Set.of("scorcher.dragons_breath", "scorcher.unchained")),
            new SpellTower(Type.SCORCHER, Set.of("scorcher.yetis_breath", "scorcher.unchained")),
            new SpellTower(Type.AERIE, Set.of("aerie.moonstone")),
            new SpellTower(Type.AERIE, Set.of("aerie.bloodstone")),
            new SpellTower(Type.OBELISK, Set.of("obelisk.menhir")),
            new SpellTower(Type.BEACON, Set.of("beacon.lightfall")));
    private static final int PLENTY = 1_000_000;
    private static final int FROZEN_TICKS = Math.round(2 * TickRate.TICKS_PER_SECOND);
    private static final double TAIL_SECONDS = 3;

    private final GameEngine engine = newGame();
    private final RenderPulse<RenderFrame> pulse = PulsedGame.pulseOf(this.engine);
    private final TimedActs acts = new TimedActs(words -> System.out.printf(Locale.ROOT, "%6.2f  %s%n", this.seconds(), words));
    private final List<Point> free;
    private double planned;
    private int game = 1;
    private int time;
    private int pulses;
    private double due;
    private boolean paused;
    private Optional<RenderFrame> seen = Optional.empty();
    private Optional<GameSave> saved = Optional.empty();

    protected PlayedActs() {
        this.engine.loadLevel(PlayScripts.level());
        this.engine.getGameWorld().economy().apply(EconomyDelta.credits(PLENTY));
        this.free = buildable(this.engine.cells());
        this.plan();
    }

    /** A game whose sold towers free their cells, as in the window's: a save could not be put back otherwise. */
    private static GameEngine newGame() {
        GameEngine[] made = new GameEngine[1];
        made[0] = new GameEngine((x, y) -> made[0].clearCell(x, y), RandomSource.seeded(1));
        return made[0];
    }

    private void plan() {
        this.then("pause", () -> this.paused = true);
        this.then("build a tower in the pause", () -> this.build(Type.SNIPER));
        this.then("buy it one node", () -> this.newest().buyUpgrade(this.newest().offeredUpgrades().getFirst()));
        this.then("sell it", () -> this.engine.getGameWorld().towers().sell(this.newest()));
        this.then("go on", () -> this.paused = false);
        this.then("build another", () -> this.build(Type.SNIPER));
        this.then("give it the XP of every tier", () -> this.newest().earnXp(PLENTY));
        this.then("sell it", () -> this.engine.getGameWorld().towers().sell(this.newest()));
        this.then("open every tier, with no tower standing",
                () -> this.engine.getGameWorld().playtestRules().setUpgradeGatesIgnored(true));
        for (SpellTower each : SPELLS) {
            this.then("build one more: " + each.type() + " with " + each.nodes() + ", every node in one go", () -> {
                this.build(each.type());
                HarnessBoard.buyNamed(this.newest(), each.nodes());
            });
        }
        this.then("ask for a cast with no enemy out", this::askForCast);
        this.then("ask for it again", this::askForCast);
        this.thenReadyEach("make ready the ");
        this.then("freeze every tower for two seconds", () -> {
            this.freeze();
            this.tellReady();
        });
        this.then("they are frozen: " + SPELLS.size() + " are to stand", this::tellReady);
        this.then("they thaw", () -> {
        });
        this.then("they have thawed: " + SPELLS.size() + " are to stand", this::tellReady);
        this.then("save", () -> this.saved = this.engine.save());
        this.then("load the save", () -> this.putBack(this.engine.restore(this.saved.orElseThrow())));
        this.then("send a wave", this.engine::requestNextWave);
        this.thenReadyEach("in the wave, make ready the ");
        this.then("ready in the wave", this::tellReady);
        this.then("start the wave again", () -> this.putBack(this.engine.restartWave()));
        this.then("build one more", () -> this.build(Type.SNIPER));
        this.then("load the level anew", () -> {
            this.engine.loadLevel(PlayScripts.level());
            this.time = 0;
            this.game++;
        });
    }

    /** One after another: that many at once is no moment of the game. */
    private void thenReadyEach(String words) {
        for (int i = 0; i < SPELLS.size(); i++) {
            int index = i;
            this.then(words + SPELLS.get(i).type() + " " + SPELLS.get(i).nodes(), () -> this.engine.getTowers().get(index).readyAbilities());
        }
    }

    /** Plans {@code does} a second after the act before. */
    private void then(String words, Runnable does) {
        this.planned++;
        this.acts.plan(this.planned, words, does);
    }

    private void build(Type type) {
        HarnessBoard.place(this.engine, type, this.free.removeFirst());
    }

    private Tower newest() {
        return this.engine.getTowers().getLast();
    }

    private void askForCast() {
        this.engine.getGameWorld().spells().request(new CastRequest(new SpellSource.OfTower(Type.SNIPER), 0, new AimInput.None()));
    }

    private void freeze() {
        this.engine.getTowers().forEach(tower -> this.engine.getGameWorld().towerFreezes().freeze(tower.origin(),
                TowerFreeze.onPicked(tower.getX(), tower.getY(), this.time, this.time + FROZEN_TICKS)));
    }

    private void putBack(Optional<String> problem) {
        problem.ifPresent(words -> {
            throw new IllegalStateException(words);
        });
        this.game++;
    }

    /** Prints which towers are frozen now and what the scene of this moment lists as ready. */
    private void tellReady() {
        List<String> ready = this.describe().soundings().stream().filter(each -> each.cue().id().startsWith("ui.spell.ready."))
                .map(PlayedActs::told).toList();
        System.out.printf("        frozen %d of %d; ready %d: %s%n", this.engine.getTowers().stream().filter(Tower::isFrozen).count(),
                this.engine.getTowers().size(), ready.size(), String.join(", ", ready));
    }

    private static String told(Sounding sounding) {
        SoundSource.TowerCell cell = (SoundSource.TowerCell) sounding.source();
        return sounding.cue().id().substring("ui.spell.ready.".length()) + "@" + cell.x() + "," + cell.y() + "="
                + sounding.number().orElseThrow();
    }

    private static List<Point> buildable(CellGrid grid) {
        List<Point> cells = new ArrayList<>();
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                if (grid.at(x, y).buildable()) {
                    cells.add(new Point(x, y));
                }
            }
        }
        return cells;
    }

    @Override
    public SoundScene sceneAt(long frame) {
        if (this.pulses > 0 && !this.paused) {
            this.runTicks();
        }
        this.acts.doDue(this.seconds());
        SoundScene scene = this.describe();
        this.pulses++;
        return scene;
    }

    private double seconds() {
        return this.pulses / (double) PulsedGame.PULSES_PER_SECOND;
    }

    private void runTicks() {
        this.due += TickRate.TICKS_PER_SECOND / PulsedGame.PULSES_PER_SECOND;
        while (this.due >= 1) {
            this.due--;
            this.engine.doTick(++this.time);
        }
    }

    private SoundScene describe() {
        RenderPulse.Described<RenderFrame> moment = this.pulse.run(this.game, this.time, Math.min(this.due, 1), this.seconds(), this.paused ? 0 : 1);
        this.seen = Optional.of(moment.frame());
        return PulsedGame.made(moment.scene(), this.time);
    }

    @Override
    public Optional<RenderFrame> seen() {
        return this.seen;
    }

    @Override
    public boolean isOver(long frame) {
        return frame > (this.planned + TAIL_SECONDS) * Sample.FRAMES_PER_SECOND;
    }
}
