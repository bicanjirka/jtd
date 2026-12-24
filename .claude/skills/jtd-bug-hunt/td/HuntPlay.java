package td;

import td.cell.Cell;
import td.cell.CellHighlight;
import td.damage.DamageCount;
import td.damage.DamageUnits;
import td.dev.DevControls;
import td.dev.DevEffects;
import td.dev.DevField;
import td.economy.EconomyDelta;
import td.economy.EconomyState;
import td.effect.EffectKind;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.Rank;
import td.path.Point;
import td.path.Vec2;
import td.save.GameSave;
import td.save.GameSaveText;
import td.spell.AimInput;
import td.spell.CastRequest;
import td.spell.MoraleSpell;
import td.spell.SpellSource;
import td.stat.StatUnit;
import td.tower.FightReadout;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.TowerInspection;
import td.tower.TowerTerm;
import td.tower.TowerTotals;
import td.tower.TowerVisitor;
import td.tower.upgrade.UpgradeBonus;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.ui.board.BoardRenderer;
import td.ui.board.Java2DFrameRenderer;
import td.ui.board.PaintClock;
import td.ui.enemy.TurnLengths;
import td.ui.number.DamageNumberMode;
import td.ui.render.BoardReadouts;
import td.ui.render.RenderFrame;
import td.world.GameHost;
import td.world.PlaytestRules;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * One game played by commands written as text, a step at a time: the commands of the step, a tick unless something
 * holds the game, a frame. After each it checks what must hold whatever a player does.
 */
final class HuntPlay {

    /** Long enough for anything on its way as a level is decided to land. */
    static final int AFTERMATH_STEPS = 200;
    private static final double STEP_SECONDS = 0.05;

    final HuntSetup setup;
    final HuntLuck luck;
    final GameEngine engine;
    final DevControls dev;
    private final BoardRenderer renderer;
    private final RenderPulse<RenderFrame> pulse;
    private final Standstill standstill;
    private final Java2DFrameRenderer painter = new Java2DFrameRenderer(PaintClock.none());
    /** What a player clicked while the tick ran, each with how many of the tick's callbacks come before it. */
    private final List<Inside> inside = new ArrayList<>();
    private boolean ticking;
    private boolean acting;
    private int callbacks;
    private int movedInside;
    private int stillFor;
    private boolean leakSeen;
    /** The ticks run since anyone last acted: none runs while the game is held. */
    private int quietTicks;
    private long killsBefore;
    private final HuntBodies bodies = new HuntBodies();
    private boolean wasRunning;
    private int heldFor;
    private long stillHash;
    private final Set<EnemyMob> ended = Collections.newSetFromMap(new IdentityHashMap<>());
    private Optional<CastRequest> aiming = Optional.empty();
    private Optional<String> kept = Optional.empty();
    private int time;
    private int step;
    private int game;
    private int holdSteps;
    private double clock;
    private boolean cheated;
    int waveStartedAt = -1;
    int wavesSent;
    long framesBuilt;
    private Optional<EconomyState> atEnd = Optional.empty();
    private List<Object> talliesAtEnd = List.of();
    /** The board as each step left it, and whether that step ticked. */
    final List<String> digests = new ArrayList<>();

    private static final Set<String> SHOP = Set.of("buy", "path", "down", "switch", "sell", "build");

    HuntPlay(HuntSetup setup, int startTime) {
        this.setup = setup;
        this.luck = HuntLuck.seeded(setup.seed());
        this.time = startTime;
        GameEngine[] holder = new GameEngine[1];
        GameHost host = (x, y) -> holder[0].clearCell(x, y);
        this.engine = new GameEngine(host, this.luck);
        holder[0] = this.engine;
        this.dev = new DevControls(this.engine.getGameWorld(), this.engine::cellHighlight);
        this.engine.getGameWorld().playtestHooks().add(this.dev::doTick);
        this.renderer = new BoardRenderer(this.engine.getGameWorld(), this.engine::cellHighlight, () -> this.aiming,
                this.dev::heldHexes, this.engine::getCurrentWaveIndex);
        this.renderer.damageNumbers().setMode(DamageNumberMode.values()[Math.floorMod(setup.seed(), DamageNumberMode.values().length)]);
        this.pulse = new RenderPulse<>(this.engine, this.renderer::buildFrame, RenderFrame::askedMood);
        this.standstill = new Standstill(this.engine.getGameWorld().phaseTurn(), TurnLengths::seconds);
        this.engine.getGameWorld().economy().addEconomyListener(_ -> this.callback());
        this.engine.getGameWorld().enemies().addWalkEndListener(walk -> {
            this.bodies.ended(walk, this.engine.getGameWorld().enemies().getEnemies());
            this.callback();
        });
        this.engine.getGameWorld().playtestHooks().add(_ -> this.callback());
        this.renderer.setReadouts(BoardReadouts.values()[Math.floorMod(setup.seed() / 5, 3)]);
        this.renderer.setCellGridShown(setup.seed() % 3 == 0);
        this.engine.loadLevel(setup.definition());
        this.applyRules();
    }

    private record Inside(int after, String command) {
    }

    /** A point inside the tick where the EDT could have struck: performs the clicks due there. */
    private void callback() {
        if (!this.ticking || this.acting) {
            return;
        }
        this.callbacks++;
        this.strike(this.callbacks);
    }

    private void strike(int upTo) {
        this.acting = true;
        try {
            for (Inside due : this.inside.stream().filter(it -> it.after() <= upTo).toList()) {
                this.inside.remove(due);
                int before = this.engine.getGameWorld().economy().state().credits();
                this.perform(due.command());
                this.movedInside += this.engine.getGameWorld().economy().state().credits() - before;
            }
        } finally {
            this.acting = false;
        }
    }

    /**
     * Leaves the engine as another game does that was played before this one: towers, a wave half fought, tick numbers
     * that will come again. What the next game does may not depend on any of it.
     */
    void soil(List<Point> cells) {
        Random random = new Random(this.setup.seed() + this.wavesSent);
        this.engine.getGameWorld().economy().apply(EconomyDelta.credits(100_000));
        this.engine.getGameWorld().playtestRules().setUpgradeGatesIgnored(true);
        for (int i = 0; i < 14; i++) {
            Point cell = cells.get(random.nextInt(cells.size()));
            TowerFactory.Type type = TowerFactory.Type.values()[random.nextInt(TowerFactory.Type.values().length)];
            this.act(("build " + type + " " + cell.x() + " " + cell.y()).split(" "));
            for (Tower tower : this.engine.getTowers()) {
                List<UpgradeNode> nodes = tower.upgradeTree().nodes();
                tower.buyPath(nodes.get(random.nextInt(nodes.size())));
            }
        }
        this.engine.requestNextWave();
        int ticks = 100 + random.nextInt(300);
        for (int i = 0; i < ticks; i++) {
            this.engine.doTick(++this.time);
        }
        this.act(new String[] {"reload"});
        this.digests.clear();
        this.cheated = false;
        this.wavesSent = 0;
    }

    private void applyRules() {
        this.engine.getGameWorld().playtestRules().setUpgradeGatesIgnored(this.setup.gatesIgnored());
        this.engine.getGameWorld().playtestRules().setTiersGranted(this.setup.gatesIgnored());
        this.engine.getGameWorld().playtestRules().setEnemyHealthPercent(this.setup.health());
    }

    /** Takes over {@code other}'s game as {@code saved} holds it, its wave just sent, at {@code other}'s step. */
    void begin(String saved, HuntPlay other) {
        PlaytestRules theirs = other.engine.getGameWorld().playtestRules();
        PlaytestRules mine = this.engine.getGameWorld().playtestRules();
        mine.setUpgradeGatesIgnored(theirs.upgradeGatesIgnored());
        mine.setTiersGranted(theirs.tiersGranted());
        mine.setLivesUnlimited(theirs.livesUnlimited());
        mine.setEnemyHealthPercent(Math.round(theirs.enemyHealthScale() * 100));
        this.dev.setFreeBuild(other.engine.getGameWorld().economy().freeBuild());
        this.cheated = other.cheated;
        this.problem(this.engine.restore(this.read(saved)));
        this.savedAs(saved);
        this.rebuilt();
        CellHighlight selected = other.engine.cellHighlight();
        if (selected.kind() == CellHighlight.Kind.SELECT) {
            this.engine.mouseClicked(selected.cellX() * this.scale(), selected.cellY() * this.scale());
        }
        this.engine.getGameWorld().playtestRules().setSpellsCastThemselves(
                other.engine.getGameWorld().playtestRules().spellsCastThemselves());
        this.step = other.step - 1;
        this.engine.requestNextWave();
        this.run(List.of());
    }

    private int scale() {
        return this.engine.getGameWorld().getBoard().scale();
    }

    int step() {
        return this.step;
    }

    int time() {
        return this.time;
    }

    boolean isHeld() {
        return this.standstill.isOn() || this.holdSteps > 0;
    }

    /** The steps' work, any exception told as a failure of the hunt's. */
    void run(List<String> commands) {
        try {
            this.waveStartedAt = -1;
            this.movedInside = 0;
            if (!commands.isEmpty() || !this.inside.isEmpty()) {
                this.quietTicks = 0;
            }
            for (String command : commands) {
                if (command.startsWith("in ")) {
                    String[] parts = command.split(" ", 3);
                    this.inside.add(new Inside(Integer.parseInt(parts[1]), parts[2]));
                    continue;
                }
                this.perform(command);
                this.logged("command " + command.split(" ")[0]);
            }
            this.advance();
        } catch (HuntFailure e) {
            throw e;
        } catch (RuntimeException | StackOverflowError | AssertionError e) {
            throw new HuntFailure("threw", e);
        }
        this.step++;
    }

    private void logged(String where) {
        HuntLog.take().ifPresent(failure -> {
            throw failure;
        });
    }

    private void advance() {
        this.clock += STEP_SECONDS;
        this.standstill.advance(this.clock);
        boolean ticks = !this.isHeld();
        this.holdSteps = Math.max(0, this.holdSteps - 1);
        int waveBefore = this.engine.getCurrentWaveIndex();
        RoundState.Phase phaseBefore = this.engine.round().phase();
        this.dev.runPending();
        this.engine.applyRequests();
        this.noteBetweenTicks(waveBefore != this.engine.getCurrentWaveIndex() || phaseBefore != this.engine.round().phase());
        if (ticks) {
            this.tick();
        }
        if (this.setup.frames() > 0 && (!ticks || this.time % this.setup.frames() == 0)) {
            this.frame();
        } else {
            this.engine.getGameWorld().towers().noteDepartures(this.clock);
            this.engine.getGameWorld().spells().publishBar(this.engine.cellHighlight());
            this.engine.inspectSelectedEnemy();
        }
        this.checkMoves(ticks);
        this.logged("advance");
        this.digests.add(HuntDigest.of(this.engine) + " draws " + this.luck.draws());
    }

    /** What cheats did since the last tick is no part of the next one's sums; {@code moved} once one moved the round. */
    private void noteBetweenTicks(boolean moved) {
        if (moved) {
            this.ended.clear();
            this.leakSeen = false;
            this.wasRunning = this.engine.round().phase() == RoundState.Phase.RUNNING;
        }
        for (EnemyMob mob : this.engine.getGameWorld().enemies().getEnemies()) {
            if (mob.fate() != EnemyInspection.Fate.ALIVE) {
                this.ended.add(mob);
            }
        }
        this.bodies.settle(this.engine.getGameWorld().enemies().getEnemies());
        this.killsBefore = this.killsCredited();
    }

    private long killsCredited() {
        return this.engine.getGameWorld().towers().built().all().byType().values().stream()
                .mapToLong(TowerTotals.Total::kills).sum();
    }

    /** What a save would hold may not move by itself: compared over a tick nobody acted before, nor before the one before it. */
    private void checkQuiet(Optional<String> before) {
        Optional<String> after = before.flatMap(_ -> this.engine.save().map(GameSaveText::write));
        if (after.isPresent()) {
            require(after.equals(before), "a save moves by itself", () -> difference(List.copyOf(before.get().lines().toList()),
                    List.copyOf(after.get().lines().toList())));
        }
    }

    private void frame() {
        double alpha = (this.step * 37 % 100) / 100.0;
        RenderPulse.Described<RenderFrame> moment = this.pulse.run(this.game, this.time, alpha, this.clock, 1.0);
        this.framesBuilt++;
        if (this.framesBuilt % 97 == 0) {
            BufferedImage image = new BufferedImage(1000, 800, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            this.painter.paintBoard(g2, moment.frame());
            g2.dispose();
        }
    }

    private void tick() {
        GameEngine on = this.engine;
        Optional<String> quiet = this.quietTicks > 2 && this.step % 5 == 0 ? on.save().map(GameSaveText::write) : Optional.empty();
        EconomyState before = on.getGameWorld().economy().state();
        boolean wasOver = on.outcome().isOver();
        int bonusBefore = on.round().bonusesPaid().values().stream().mapToInt(Integer::intValue).sum();
        this.time++;
        this.callbacks = 0;
        this.ticking = true;
        boolean started;
        try {
            started = on.doTick(this.time);
        } finally {
            this.ticking = false;
        }
        this.strike(Integer.MAX_VALUE);
        if (started) {
            this.waveStartedAt = this.step;
            this.wavesSent++;
            this.ended.clear();
            this.leakSeen = false;
        }
        int bonus = on.round().bonusesPaid().values().stream().mapToInt(Integer::intValue).sum() - bonusBefore;
        this.check(before, wasOver, bonus);
        this.checkQuiet(quiet);
        this.quietTicks++;
    }

    private static void require(boolean holds, String kind, Supplier<String> message) {
        if (!holds) {
            throw new HuntFailure(kind, message.get());
        }
    }

    private void check(EconomyState before, boolean wasOver, int bonus) {
        EconomyState now = this.engine.getGameWorld().economy().state();
        int alive = 0;
        int earned = 0;
        int livesCost = 0;
        int scored = bonus;
        int killed = 0;
        int width = this.engine.getGameWorld().getBoard().pixelWidth();
        int height = this.engine.getGameWorld().getBoard().pixelHeight();
        for (EnemyMob mob : this.engine.getGameWorld().enemies().getEnemies()) {
            if (!mob.isDead()) {
                alive++;
            }
            require(Double.isFinite(mob.getX()) && Double.isFinite(mob.getY()), "enemy position", () -> name(mob));
            require(mob.isDead() || mob.getX() > -width && mob.getX() < 2 * width && mob.getY() > -height && mob.getY() < 2 * height,
                    "enemy far off the board", () -> name(mob) + " at " + mob.getX() + "," + mob.getY());
            require(mob.getHealth() < (mob.getMaxHealthPoints() + 1L) * DamageUnits.PER_POINT && mob.getHealth() >= 0, "enemy health",
                    () -> name(mob) + " " + DamageUnits.inPoints(mob.getHealth()) + " of " + mob.getMaxHealthPoints() + " points");
            require(mob.getHealthFraction() >= 0 && mob.getHealthFraction() <= 1.0001, "enemy health share",
                    () -> name(mob) + " " + mob.getHealthFraction());
            require(mob.isDead() || mob.getHealthFraction() > 0, "alive with no health", () -> name(mob));
            require(!mob.isDead() == (mob.fate() == EnemyInspection.Fate.ALIVE), "fate against death",
                    () -> name(mob) + " " + mob.fate());
            if (mob.fate() != EnemyInspection.Fate.ALIVE && this.ended.add(mob)) {
                if (mob.fate() == EnemyInspection.Fate.KILLED) {
                    earned += mob.credits();
                    scored += mob.score();
                    killed++;
                } else if (mob.fate() == EnemyInspection.Fate.LEAKED) {
                    livesCost += mob.livesOnLeak();
                    scored -= mob.getBounty();
                    this.leakSeen = true;
                }
            }
        }
        int counted = this.engine.getGameWorld().enemies().aliveCount();
        int living = alive;
        require(counted == living, "alive count", () -> counted + " counted, " + living + " on the board");
        require(now.credits() >= 0, "credits below nothing", now::toString);
        require(now.lives() >= 0, "lives below nothing", now::toString);
        this.bodies.settle(this.engine.getGameWorld().enemies().getEnemies());
        long kills = this.killsCredited() - this.killsBefore;
        int fell = killed;
        require(kills <= fell, "more kills than fell", () -> kills + " credited, " + fell + " fell");
        if (!wasOver) {
            int due = scored;
            require(now.score() - before.score() == due, "score of a tick", () -> "moved " + (now.score() - before.score()) + ", due " + due);
        }
        if (wasOver) {
            require(now.equals(before), "economy moved once over", () -> before + " to " + now);
        } else if (!this.cheated) {
            int gain = now.credits() - before.credits() - bonus - this.movedInside;
            int bounties = earned;
            require(gain >= bounties && gain <= bounties * 3 + 3, "credits of a tick",
                    () -> "gained " + gain + " for bounties of " + bounties + " and a bonus of " + bonus);
            int lost = before.lives() - now.lives();
            int cost = livesCost;
            int owed = this.engine.getGameWorld().playtestRules().livesUnlimited() ? 0 : Math.min(cost, before.lives());
            require(lost == owed, "lives of a tick", () -> "lost " + lost + " of " + before.lives() + " for leaks of " + cost);
        }
        RoundState round = this.engine.round();
        if (this.wasRunning && round.phase() != RoundState.Phase.RUNNING && !this.cheated) {
            int cleared = round.wave() - 1;
            require(round.leaked().contains(cleared) == this.leakSeen, "a round's leak", () -> round + " saw a leak: " + this.leakSeen);
            int paid = this.leakSeen || round.phase() == RoundState.Phase.LOST || cleared >= this.engine.getWaveCount() ? 0
                    : this.engine.getGameWorld().level().clearBonusAt(cleared);
            require(bonus == paid, "a round's bonus", () -> round + " paid " + bonus + ", owed " + paid);
        }
        this.wasRunning = round.phase() == RoundState.Phase.RUNNING;
        this.checkTowers();
        this.checkBoard();
        this.checkEnd(now);
    }

    private void checkTowers() {
        if (this.step % 7 != 0) {
            return;
        }
        for (Tower tower : this.engine.getTowers()) {
            TowerInspection was = tower.inspect();
            tower.recalculateStats();
            TowerInspection is = tower.inspect();
            if (!was.stats().equals(is.stats())) {
                List<String> moved = new ArrayList<>();
                for (int i = 0; i < was.stats().size(); i++) {
                    if (!was.stats().get(i).equals(is.stats().get(i))) {
                        moved.add(was.stats().get(i) + " -> " + is.stats().get(i));
                    }
                }
                throw new HuntFailure("stale stats " + tower.getType(), "at " + tower.getX() + "," + tower.getY() + " time " + this.time
                        + " " + this.engine.round().phase() + " " + String.join("; ", moved) + "\n" + this.engine.getTowers().stream()
                        .filter(Tower::emitsBuffs).map(on -> on.getType() + " " + on.getX() + "," + on.getY() + " frozen "
                                + on.isFrozen() + " gives " + on.buffFor(tower) + " " + TowerVisitor.beaconOf(on)
                                .map(beacon -> beacon.lightfall().thrown())).collect(Collectors.joining("\n")));
            }
        }
    }

    private void checkEnd(EconomyState now) {
        if (!this.engine.outcome().isOver()) {
            this.atEnd = Optional.empty();
            return;
        }
        require(this.engine.result().isPresent(), "no result once over", () -> "");
        // A charge may still fill then: nothing can be cast, and no save is taken.
        List<Object> tallies = new ArrayList<>();
        for (Tower tower : this.engine.getTowers()) {
            tallies.add(System.identityHashCode(tower) + " " + tower.record().tally().withCharges(List.of()) + " "
                    + tower.upgrades().owned().stream().map(UpgradeNode::id).toList());
        }
        tallies.add(this.engine.result());
        if (this.atEnd.isEmpty()) {
            this.atEnd = Optional.of(now);
            this.talliesAtEnd = tallies;
        } else {
            require(this.talliesAtEnd.equals(tallies), "something counted once over", () -> this.talliesAtEnd.size() + " "
                    + tallies.size() + " " + difference(this.talliesAtEnd, tallies));
        }
    }

    private static String difference(List<Object> was, List<Object> is) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < Math.max(was.size(), is.size()); i++) {
            Object before = i < was.size() ? was.get(i) : "nothing";
            Object after = i < is.size() ? is.get(i) : "nothing";
            if (!before.equals(after)) {
                text.append(before).append(" -> ").append(after).append("; ");
            }
        }
        return text.toString();
    }

    static String name(EnemyMob mob) {
        return mob.accept(EnemyMobVisitor.AS_DEFINED).definition().id() + " " + mob.getRank();
    }

    /** What must hold of the whole board, read rarely as it costs. */
    private void checkBoard() {
        if (this.step % 7 != 3) {
            return;
        }
        for (EnemyMob mob : this.engine.getGameWorld().enemies().getEnemies()) {
            mob.inspect();
        }
        Set<Tower> standing = Collections.newSetFromMap(new IdentityHashMap<>());
        int scale = this.scale();
        for (Tower tower : this.engine.getTowers()) {
            standing.add(tower);
            Cell cell = this.engine.cells().at(tower.getX() / scale, tower.getY() / scale);
            require(cell.tower().filter(it -> it == tower).isPresent(), "a tower off its cell", () -> tower.getType().toString());
        }
        int width = this.engine.getGameWorld().getBoard().pixelWidth() / scale;
        int height = this.engine.getGameWorld().getBoard().pixelHeight() / scale;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                Cell cell = this.engine.cells().at(x, y);
                require(cell.tower().isEmpty() || standing.contains(cell.tower().get()), "a cell with a tower that is gone",
                        () -> cell.tower().toString());
            }
        }
        CellHighlight shown = this.engine.cellHighlight();
        require(shown.kind() != CellHighlight.Kind.SELECT || this.engine.cells().at(shown.cellX(), shown.cellY()).hasTower(),
                "a selected cell without a tower", shown::toString);
        this.checkTally();
        int stock = this.engine.getGameWorld().spells().stock();
        require(stock >= 0 && stock <= MoraleSpell.MOST_STOCK, "spell stock", () -> "" + stock);
    }

    /** A turn that never ends and a fight where nothing moves any more: the player could only leave. */
    private void checkMoves(boolean ticked) {
        this.heldFor = this.standstill.isOn() ? this.heldFor + 1 : 0;
        require(this.heldFor < 600, "a standstill that never ends", () -> this.heldFor + " steps");
        if (!ticked || this.engine.round().phase() != RoundState.Phase.RUNNING) {
            this.stillFor = 0;
            return;
        }
        long hash = 1;
        for (EnemyMob mob : this.engine.getGameWorld().enemies().getEnemies()) {
            if (!mob.isDead()) {
                hash = hash * 31 + Double.hashCode(mob.getX());
                hash = hash * 31 + Double.hashCode(mob.getY());
                hash = hash * 31 + mob.getHealth();
            }
        }
        this.stillFor = hash == this.stillHash ? this.stillFor + 1 : 0;
        this.stillHash = hash;
        require(this.stillFor < 2000, "a fight where nothing moves", () -> HuntDigest.detail(this.engine));
    }

    // ---------------------------------------------------------------- commands

    private void perform(String command) {
        String[] words = command.split(" ", 2)[0].equals("spawn") ? command.split(" ", 3) : command.split(" ");
        EconomyState before = this.engine.getGameWorld().economy().state();
        int expected = this.expectedPay(words);
        int was = before.credits() + this.worth();
        Optional<Tower> bought = Set.of("buy", "switch").contains(words[0]) && this.engine.isWaveReady() ? this.at(words) : Optional.empty();
        List<UpgradeBonus> promised = bought.flatMap(tower -> this.node(words).map(node -> tower.wordsOf(node).stats()))
                .orElse(List.of());
        boolean paid = this.act(words);
        if (paid) {
            bought.ifPresent(tower -> this.checkPromise(command, tower, promised));
        }
        EconomyState after = this.engine.getGameWorld().economy().state();
        if (expected != Integer.MIN_VALUE) {
            int moved = after.credits() - before.credits();
            require(moved == (paid ? expected : 0), "pay of " + words[0],
                    () -> command + ": moved " + moved + ", expected " + (paid ? expected : 0));
        }
        if (SHOP.contains(words[0])) {
            if (!this.ticking && !this.engine.outcome().isOver()) {
                this.checkStatsNow(words[0]);
            }
            this.checkOwned(command);
            int moved = after.credits() + this.worth() - was;
            boolean free = this.engine.getGameWorld().economy().freeBuild() || this.cheated;
            boolean back = Set.of("down", "switch", "sell").contains(words[0]);
            require(free || moved <= 3 && (!back || moved >= -3), "worth moved by " + words[0], () -> command + ": " + moved);
        }
    }

    /** The numbers the shop showed for a node are those the tower has once it owns it, with nothing else on it. */
    private void checkPromise(String command, Tower tower, List<UpgradeBonus> promised) {
        FightReadout live = tower.liveReadout();
        if (!live.conditions().isEmpty() || this.cheated) {
            return;
        }
        for (UpgradeBonus bonus : promised) {
            if (bonus.preview().isEmpty() || bonus.stat().unit() == StatUnit.MULTIPLE) {
                continue;
            }
            tower.inspect().stats().stream().filter(line -> line.source() == bonus.stat()).findFirst().ifPresent(line ->
                    require(Math.abs(line.current() - bonus.preview().get().after()) <= 0.001f * Math.max(1f, Math.abs(line.current())),
                            "a node gives other than it said", () -> command + ": " + bonus.stat() + " said " + bonus.preview().get()
                                    + ", is " + line.current()));
        }
    }

    /** No more is told of towers than landed. */
    private void checkTally() {
        DamageCount landed = this.engine.getGameWorld().damageTally().count();
        long credited = this.engine.getGameWorld().towers().built().all().byType().values().stream()
                .mapToLong(TowerTotals.Total::damage).sum();
        require(this.cheated || credited <= landed.physical() + landed.magic(), "towers dealt more than landed",
                () -> credited + " against " + landed);
    }

    /** What selling every tower would pay now. */
    private int worth() {
        return this.engine.getTowers().stream().mapToInt(Tower::getSellPrice).sum();
    }

    /** Every tower owns a set of nodes the shop could have sold it: one of a cluster, nothing without what it needs. */
    private void checkOwned(String after) {
        for (Tower tower : this.engine.getTowers()) {
            List<UpgradeNode> owned = tower.upgrades().owned();
            List<UpgradeCluster> clusters = new ArrayList<>(tower.upgradeTree().clusters());
            tower.upgradeTree().fork().ifPresent(clusters::add);
            for (UpgradeCluster cluster : clusters) {
                require(owned.stream().filter(node -> cluster.contains(node.id())).count() <= 1, "two of a cluster",
                        () -> after + ": " + tower.getType() + " " + cluster.name() + " " + owned.stream().map(UpgradeNode::id).toList());
            }
            for (UpgradeNode node : owned) {
                require(node.requires().isSatisfied(tower, this.engine.getGameWorld()), "a node without what it needs",
                        () -> after + ": " + tower.getType() + " " + node.id() + " of " + owned.stream().map(UpgradeNode::id).toList());
            }
        }
    }

    private void checkStatsNow(String after) {
        for (Tower tower : this.engine.getTowers()) {
            TowerInspection was = tower.inspect();
            tower.recalculateStats();
            require(was.stats().equals(tower.inspect().stats()), "stale stats after " + after, () -> tower.getType().toString());
            int refund = tower.getSellPrice();
            require(refund >= 0, "refund below nothing", () -> tower.getType() + " " + refund);
        }
    }

    /** What the credits should move by if the command goes through; no figure for one that says nothing of money. */
    private int expectedPay(String[] words) {
        boolean free = this.engine.getGameWorld().economy().freeBuild();
        return switch (words[0]) {
            case "build" -> free ? 0 : -this.engine.getGameWorld().towers().priceOf(TowerFactory.Type.valueOf(words[1]));
            case "buy" -> this.node(words).map(node -> free ? 0 : -node.price()).orElse(0);
            case "path" -> this.at(words).flatMap(tower -> this.node(words).map(node -> tower.upgradeTree()
                    .planPath(node, tower, this.engine.getGameWorld()))).map(path -> free ? 0 : -path.total()).orElse(0);
            case "down" -> this.at(words).flatMap(tower -> this.node(words).map(node -> tower.refundFor(tower.upgradeTree()
                    .removalFor(node, tower, this.engine.getGameWorld())).total())).orElse(0);
            case "switch" -> this.at(words).flatMap(tower -> this.node(words).flatMap(node -> tower.upgradeTree()
                    .switchFor(node, tower, this.engine.getGameWorld())).map(change -> tower.refundFor(change).total())).orElse(0);
            case "sell" -> this.at(words).map(Tower::getSellPrice).orElse(0);
            case "select", "unselect", "place", "click", "hover", "cancel", "cast", "aim", "pick", "unpick", "next", "hold",
                    "skipturn" -> words[0].equals("click") ? Integer.MIN_VALUE : 0;
            default -> Integer.MIN_VALUE;
        };
    }

    private Optional<Tower> at(String[] words) {
        int x = Integer.parseInt(words[1]);
        int y = Integer.parseInt(words[2]);
        return this.engine.cells().contains(x, y) ? this.engine.cells().at(x, y).tower() : Optional.empty();
    }

    private Optional<UpgradeNode> node(String[] words) {
        return this.at(words).flatMap(tower -> tower.upgradeTree().node(words[3]));
    }

    private void click(int cellX, int cellY) {
        int scale = this.engine.getGameWorld().getBoard().scale();
        this.engine.mouseClicked(cellX * scale + scale / 2, cellY * scale + scale / 2);
    }

    private boolean act(String[] words) {
        GameEngine on = this.engine;
        switch (words[0]) {
            case "build" -> {
                Cell cell = on.cells().at(Integer.parseInt(words[2]), Integer.parseInt(words[3]));
                boolean had = cell.hasTower();
                on.startPlacing(TowerFactory.Type.valueOf(words[1]), 0f);
                this.click(Integer.parseInt(words[2]), Integer.parseInt(words[3]));
                on.cancelPlacing();
                return !had && cell.hasTower();
            }
            case "buy" -> {
                return this.at(words).flatMap(tower -> this.node(words).map(tower::buyUpgrade)).orElse(false);
            }
            case "path" -> {
                return this.at(words).flatMap(tower -> this.node(words).map(tower::buyPath)).orElse(false);
            }
            case "down" -> {
                return this.at(words).flatMap(tower -> this.node(words).map(tower::downgrade)).orElse(false);
            }
            case "switch" -> {
                return this.at(words).flatMap(tower -> this.node(words).map(tower::switchTo)).orElse(false);
            }
            case "sell" -> {
                Optional<Tower> tower = this.at(words);
                tower.ifPresent(on.getGameWorld().towers()::sell);
                boolean open = !on.outcome().isOver();
                tower.filter(_ -> open).ifPresent(_ -> require(!this.at(words).isPresent(), "a sold tower stays on its cell", () -> words[1]));
                return tower.isPresent() && open;
            }
            case "select" -> this.click(Integer.parseInt(words[1]), Integer.parseInt(words[2]));
            case "unselect" -> on.unSelectTower();
            case "place" -> on.startPlacing(TowerFactory.Type.valueOf(words[1]), 100f);
            case "click" -> on.mouseClicked(Integer.parseInt(words[1]), Integer.parseInt(words[2]));
            case "hover" -> on.highlightCell(Integer.parseInt(words[1]), Integer.parseInt(words[2]));
            case "cancel" -> on.cancelPlacing();
            case "next" -> on.requestNextWave();
            case "pick" -> on.requestEnemySelectionAt(Integer.parseInt(words[1]), Integer.parseInt(words[2]));
            case "unpick" -> on.clearEnemySelection();
            case "aim" -> this.aiming = words.length == 1 ? Optional.empty() : Optional.of(cast(words));
            case "cast" -> on.getGameWorld().spells().request(cast(words));
            case "hold" -> this.holdSteps = Integer.parseInt(words[1]);
            case "skipturn" -> on.getGameWorld().phaseTurn().skip();
            case "restart" -> {
                if (on.checkpoint().isPresent()) {
                    String sent = GameSaveText.write(on.checkpoint().get());
                    this.problem(on.restartWave());
                    this.savedAs(sent);
                    this.rebuilt();
                }
            }
            case "save" -> this.kept = on.save().map(GameSaveText::write).or(() -> this.kept);
            case "load" -> this.kept.ifPresent(text -> {
                this.problem(on.restore(this.read(text)));
                this.savedAs(text);
                this.rebuilt();
            });
            case "reload" -> {
                on.loadLevel(this.setup.definition());
                this.applyRules();
                this.kept = Optional.empty();
                this.time = 0;
                this.game++;
                this.rebuilt();
            }
            default -> this.cheat(words);
        }
        return false;
    }

    /** As the window does once a game is put back: nothing stays selected. */
    private void rebuilt() {
        this.engine.unSelectTower();
        this.engine.clearEnemySelection();
        this.wasRunning = false;
        this.ended.clear();
        this.atEnd = Optional.empty();
        this.aiming = Optional.empty();
    }

    private static String withoutLevelSpells(String text) {
        return text.replaceAll("(?<=\\s)level\\.(morale|breach)\\b", "").replaceAll("(?m) +$", "").replaceAll("(?m)(?<=\\S) {2,}", " ");
    }

    /**
     * A game just put back saves as the text it came from, but for the level's own spells: a wave sent before any tick
     * is saved without them, and they are put back first in the bar whatever the save says.
     */
    private void savedAs(String text) {
        this.checkOwned("restore");
        this.engine.save().map(GameSaveText::write).ifPresent(again -> require(withoutLevelSpells(again).equals(withoutLevelSpells(text)), "a game put back saves otherwise",
                () -> {
                    List<String> is = again.lines().toList();
                    List<String> was = text.lines().toList();
                    StringBuilder out = new StringBuilder();
                    for (int i = 0; i < Math.max(is.size(), was.size()); i++) {
                        String a = i < was.size() ? was.get(i) : "-";
                        String b = i < is.size() ? is.get(i) : "-";
                        if (!a.equals(b)) {
                            out.append("was ").append(a).append("\nis  ").append(b).append('\n');
                        }
                    }
                    return out.toString();
                }));
    }

    private void problem(Optional<String> problem) {
        problem.ifPresent(text -> {
            throw new HuntFailure("not all restored", text);
        });
    }

    private GameSave read(String text) {
        GameSaveText.Read read = GameSaveText.read(text);
        GameSave save = read.save().orElseThrow(() -> new HuntFailure("save not read", read.problem() + "\n" + text));
        require(GameSaveText.write(save).equals(text), "save read and written differs", () -> text + "\n---\n" + GameSaveText.write(save));
        return save;
    }

    static CastRequest cast(String[] words) {
        SpellSource source = SpellSource.ofWord(words[1]).orElseThrow();
        AimInput input = switch (words[3]) {
            case "none" -> new AimInput.None();
            case "sel" -> new AimInput.AtSelection();
            case "at" -> new AimInput.AtPoint(new Vec2(Double.parseDouble(words[4]), Double.parseDouble(words[5])));
            default -> new AimInput.Drawn(new Vec2(Double.parseDouble(words[4]), Double.parseDouble(words[5])),
                    new Vec2(Double.parseDouble(words[6]), Double.parseDouble(words[7])));
        };
        return new CastRequest(source, Integer.parseInt(words[2]), input);
    }

    /** The cheats that move money, or what a rule of money reads: past one, no figure of money is checked. */
    private static final Set<String> MONEY_CHEATS = Set.of("free", "credits", "lives", "inf", "gates", "health", "xp", "fill", "grant");

    private void cheat(String[] words) {
        this.cheated |= MONEY_CHEATS.contains(words[0]);
        switch (words[0]) {
            case "spawn" -> this.dev.spawnWave(words[2], Rank.GRUNT, Integer.parseInt(words[1]));
            case "killall" -> this.dev.killAll();
            case "clearall" -> this.dev.clearAll();
            case "skip" -> this.engine.requestSkipWave();
            case "jump" -> this.engine.requestJumpToWave(Integer.parseInt(words[1]));
            case "fill" -> this.at(words).ifPresent(Tower::fillAbilityBars);
            case "xp" -> this.at(words).ifPresent(tower -> tower.earnXp(Integer.parseInt(words[3])));
            case "free" -> this.dev.setFreeBuild(words[1].equals("1"));
            case "gates" -> this.dev.setUpgradeGatesIgnored(words[1].equals("1"));
            case "inf" -> this.dev.setInfiniteLives(words[1].equals("1"));
            case "auto" -> this.dev.setSpellsCastThemselves(words[1].equals("1"));
            case "credits" -> this.dev.setCredits(Integer.parseInt(words[1]));
            case "lives" -> this.dev.setLives(Integer.parseInt(words[1]));
            case "health" -> this.dev.setEnemyHealthPercent(Integer.parseInt(words[1]));
            case "grant" -> {
                TowerTerm term = TowerTerm.valueOf(words[1]);
                this.dev.grantToSelectedTower(term, initial(DevEffects.towerFields(term)));
            }
            case "effect" -> {
                EffectKind kind = EffectKind.valueOf(words[1]);
                this.dev.applyEffectToEnemy(kind, initial(DevEffects.enemyFields(kind)));
            }
            case "heal" -> this.dev.healSelectedEnemy();
            case "kill" -> this.dev.killSelectedEnemy();
            case "remove" -> this.dev.removeSelectedEnemy();
            case "cure" -> this.dev.clearEnemyEffects();
            case "observe" -> this.dev.toggleObserveSelected();
            default -> throw new IllegalArgumentException("No command " + words[0]);
        }
    }

    private static List<Float> initial(List<DevField> fields) {
        return fields.stream().map(DevField::initial).toList();
    }

    CellHighlight highlight() {
        return this.engine.cellHighlight();
    }

    String describe() {
        return this.setup + " step " + this.step + " time " + this.time + " wave " + this.engine.getCurrentWaveIndex() + " "
                + this.engine.round().phase() + " towers " + this.engine.getTowers().stream()
                .collect(Collectors.groupingBy(Tower::getType, TreeMap::new, Collectors.counting()))
                + " enemies " + this.engine.getGameWorld().enemies().aliveCount();
    }
}
