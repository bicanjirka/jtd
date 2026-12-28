package td.dev;

import td.cell.CellHighlight;
import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.economy.EconomyDelta;
import td.effect.DamageSink;
import td.effect.EffectCategory;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.LeakCost;
import td.enemy.Rank;
import td.tower.Tower;
import td.tower.TowerTerm;
import td.tower.burst.HexHold;
import td.tower.burst.TowerlessHexCaster;
import td.wave.RoundDefinition;
import td.wave.Wave;
import td.wave.WaveScript;
import td.wave.WaveScriptSuggestions;
import td.world.GameWorld;
import td.world.LoadedLevel;
import td.world.PlaytestRules;

import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The dev panel's playtesting cheats, built from the world's public API. Anything that touches
 * enemies or towers is queued and runs on the game-loop thread through {@link #runPending()},
 * which keeps the simulation single-threaded and works while paused. The economy is thread-safe,
 * so credits and lives change at once.
 */
public final class DevControls {

    private final GameWorld world;
    private final Supplier<CellHighlight> highlight;
    /** The panel as an attacker: what its effects deal is periodic, so it never crits or spends a mark. */
    private final AttackOrigin origin = AttackOrigin.fresh();
    private final AttackProfile attack = AttackProfile.none().asPeriodic().withOrigin(this.origin);
    private final TowerlessHexCaster hexCaster;
    private final DevJammer jammer;
    private final EarlierRoundsXp earlierRoundsXp;
    private final Queue<Runnable> pending = new ConcurrentLinkedQueue<>();

    private volatile DevSelection selection = DevSelection.none();
    private volatile Report report = new Report(0L, "");
    private volatile long spawnSeed;
    private volatile boolean observeSpawns;
    private final AtomicLong interventions = new AtomicLong();

    /**
     * Register it with the world's {@link GameWorld#playtestHooks() playtest hooks}.
     *
     * @param roundsBefore how many rounds came before the one out, or before the one that waits while none is
     */
    public DevControls(GameWorld world, Supplier<CellHighlight> highlight, IntSupplier roundsBefore) {
        this.world = world;
        this.highlight = highlight;
        this.hexCaster = new TowerlessHexCaster(world.enemies(), () -> world.getBoard().scale(), this.attack);
        this.jammer = new DevJammer(world);
        this.earlierRoundsXp = new EarlierRoundsXp(world, roundsBefore);
        world.enemyObservation().name(this.origin, "dev:effect");
    }

    /** What the panel keeps going on the board by itself, every tick: its hexes' payouts, its jams and the towers' XP. */
    public void doTick(int time) {
        this.hexCaster.doTick();
        this.jammer.doTick();
        this.earlierRoundsXp.doTick();
    }

    /** Each hex the panel holds on a living enemy, and how strong it is now. Game-loop thread only. */
    public List<HexHold> heldHexes() {
        return this.hexCaster.heldHexes();
    }

    public void setCredits(int credits) {
        this.world.economy().apply(EconomyDelta.credits(credits - this.world.economy().getCredits()));
    }

    public void setLives(int lives) {
        this.world.economy().apply(EconomyDelta.lives(lives - this.world.economy().getLives()));
    }

    public void setInfiniteLives(boolean on) {
        this.world.playtestRules().setLivesUnlimited(on);
    }

    public boolean infiniteLives() {
        return this.world.playtestRules().livesUnlimited();
    }

    /** Has every tower cast its player's spell itself, at its own aim, or leaves the spells to the player. */
    public void setSpellsCastThemselves(boolean on) {
        this.world.playtestRules().setSpellsCastThemselves(on);
    }

    public boolean spellsCastThemselves() {
        return this.world.playtestRules().spellsCastThemselves();
    }

    /**
     * Has every player spell ready again at once. Turned off, a tower's that is ready stays so until it is cast, and a
     * level's is back to the stock and the round's cast it had.
     */
    public void setSpellsWithoutCooldown(boolean on) {
        this.world.playtestRules().setSpellsWithoutCooldown(on);
    }

    public boolean spellsWithoutCooldown() {
        return this.world.playtestRules().spellsWithoutCooldown();
    }

    public void setFreeBuild(boolean on) {
        this.world.economy().setFreeBuild(on);
    }

    public boolean freeBuild() {
        return this.world.economy().freeBuild();
    }

    /** Has selling and downgrading pay back all that was paid, used or not. */
    public void setRefundsInFull(boolean on) {
        this.world.economy().setRefundsInFull(on);
    }

    /** The switch that has every tower know what the earlier rounds would have taught it. */
    public EarlierRoundsXp earlierRoundsXp() {
        return this.earlierRoundsXp;
    }

    /** What is on that makes the game other than a player's, in words; refunds in full are not named. */
    public List<String> cheatsOn() {
        int health = this.enemyHealthPercent();
        return Stream.of(
                named("free build", this.freeBuild()),
                named("infinite lives", this.infiniteLives()),
                named("upgrade gates ignored", this.upgradeGatesIgnored()),
                named("spells cast themselves", this.spellsCastThemselves()),
                named("spells without cooldown", this.spellsWithoutCooldown()),
                named("enemy health " + health + "%", health != PlaytestRules.FULL_HEALTH_PERCENT),
                named("earlier rounds' XP", this.earlierRoundsXp.isOn())).flatMap(Optional::stream).toList();
    }

    private static Optional<String> named(String cheat, boolean on) {
        return Optional.of(cheat).filter(_ -> on);
    }

    /** Puts every rule {@link #cheatsOn} names back to a player's, and refunds to their share. */
    public void endCheats() {
        this.setFreeBuild(false);
        this.setInfiniteLives(false);
        this.setUpgradeGatesIgnored(false);
        this.setSpellsCastThemselves(false);
        this.setSpellsWithoutCooldown(false);
        this.setEnemyHealthPercent(PlaytestRules.FULL_HEALTH_PERCENT);
        this.earlierRoundsXp.setOn(false);
        this.setRefundsInFull(false);
    }

    /**
     * Opens every tier for buying and has every tower hold what its tiers give for free. Turned off, a tower keeps the
     * nodes it bought and only the tiers its XP has opened; it earns XP all the while.
     */
    public void setUpgradeGatesIgnored(boolean ignored) {
        this.world.playtestRules().setUpgradeGatesIgnored(ignored);
        this.pending.add(() -> {
            this.world.playtestRules().setTiersGranted(ignored);
            // Earning nothing has each tower take the change up now: no turn comes while the game is paused.
            this.world.towers().all().forEach(tower -> tower.earnXp(0));
        });
    }

    public boolean upgradeGatesIgnored() {
        return this.world.playtestRules().upgradeGatesIgnored();
    }

    /**
     * Enemies that walk in from now on get {@code percent} of their authored health; those on the
     * board keep theirs.
     *
     * @return what happened, or why nothing did
     */
    public String setEnemyHealthPercent(int percent) {
        if (percent <= 0) {
            return "Enemy health must be above 0%";
        }
        boolean changed = percent != this.enemyHealthPercent();
        this.world.playtestRules().setEnemyHealthPercent(percent);
        if (changed) {
            this.noteIntervention();
        }
        return "New enemies get " + percent + "% health";
    }

    public int enemyHealthPercent() {
        return this.world.playtestRules().enemyHealthPercent();
    }

    /**
     * Parses {@code script} in the level's wave language for path {@code pathIndex}, without
     * spawning anything: the dev panel previews it as it is typed.
     */
    public WaveScriptCheck checkWaveScript(String script, Rank defaultRank, int pathIndex) {
        LoadedLevel level = this.world.level();
        if (!level.isLoaded()) {
            return WaveScriptCheck.problem("Load a level first");
        }
        WaveScript.Read read = WaveScript.read(script, defaultRank, level.catalog());
        int path = Math.floorMod(pathIndex, level.pathCount());
        // Enemies spawned for testing cost no lives when they escape, and the preview says so.
        return read.content().filter(content -> content.enemyCount() > 0).map(content -> WaveScriptCheck.of(
                new Wave(this.world, content.withLeakCost(LeakCost.NOTHING), ++this.spawnSeed).withPath(path, level.paths().get(path).pace())))
                .orElseGet(() -> read.fault().map(fault -> new WaveScriptCheck(Optional.empty(), fault.problem(), fault.whole()))
                        .orElseGet(() -> WaveScriptCheck.problem("Nothing to spawn")));
    }

    /** {@code typed} as round {@code round}, counted from 1, of the level in play: what it would send and pay, or what is wrong. */
    public RoundCheck checkRound(int round, RoundDefinition typed) {
        return RoundCheck.of(this.world, round, typed);
    }

    /** What could be typed at {@code caret} of a wave script, in the installed level's catalog. */
    public WaveScriptSuggestions.Result suggestWaveScript(String script, int caret) {
        LoadedLevel level = this.world.level();
        if (!level.isLoaded()) {
            return WaveScriptSuggestions.Result.none();
        }
        return WaveScriptSuggestions.suggest(script, caret, level.catalog());
    }

    /**
     * Queues {@code script}'s enemies on path {@code pathIndex}, alongside whatever wave is
     * running. They take no lives if they escape.
     *
     * @return what happened, or why nothing did
     */
    public String spawnWave(String script, Rank defaultRank, int pathIndex) {
        WaveScriptCheck check = this.checkWaveScript(script, defaultRank, pathIndex);
        boolean observed = this.observeSpawns;
        check.wave().ifPresent(wave -> this.pending.add(() -> {
            this.noteIntervention();
            for (EnemyMob mob : wave.spawn()) {
                this.world.enemies().add(mob);
                if (observed) {
                    this.world.enemyObservation().observe(mob.accept(EnemyMobVisitor.AS_DEFINED), "spawn-box");
                }
            }
        }));
        return check.wave().map(wave -> "Spawning " + wave.enemyCount() + " on path " + (wave.getPathIndex() + 1))
                .orElse(check.problem());
    }

    /** Kills every enemy on the board through the normal hit, so bounty and XP are paid. */
    public void killAll() {
        this.pending.add(() -> this.world.enemyObservation().during("dev:kill-all", () -> {
            this.noteIntervention();
            for (EnemyMob mob : this.world.enemies().getEnemies()) {
                if (!mob.isDead()) {
                    mob.doDamage(Damage.lethal(DamageType.PHYSICAL));
                }
            }
        }));
    }

    /** Removes every enemy, waiting ones included, paying nothing. A running wave counts as cleared. */
    public void clearAll() {
        this.pending.add(() -> {
            this.noteIntervention();
            for (EnemyMob mob : this.world.enemies().getEnemies()) {
                this.world.enemyObservation().end(mob.accept(EnemyMobVisitor.AS_DEFINED), "removed");
            }
            this.world.enemies().clear();
        });
    }

    /** Any thread. Before the change on the game loop, so that no round is seen to end by one not counted yet. */
    private void noteIntervention() {
        this.interventions.incrementAndGet();
    }

    /**
     * How often the panel has had a hand in the fight itself: enemies put on the board, killed, healed or taken off it, their
     * effects or the health they come with changed, or a tower given something no play gives it. A round during which this grew
     * went otherwise than it would have. What {@link #cheatsOn} names, and the credits and lives set, are not counted. Any
     * thread.
     */
    public long interventions() {
        return this.interventions.get();
    }

    /** Enemies the spawn box spawns from now on are observed from their first tick. */
    public void setObserveSpawns(boolean on) {
        this.observeSpawns = on;
    }

    public boolean observesSpawns() {
        return this.observeSpawns;
    }

    /**
     * Starts observing the selected enemy, or stops if it already is.
     *
     * @return what was queued, or why nothing was
     */
    public String toggleObserveSelected() {
        return this.onSelectedEnemy("Toggling whether it is observed", mob -> {
            boolean observed = mob.isObserved();
            if (observed) {
                this.world.enemyObservation().end(mob, "stopped");
            } else {
                this.world.enemyObservation().observe(mob, "selected");
            }
            this.report(observed ? "Stopped observing it" : "Observing #" + mob.id() + ": its trace goes to the log");
        });
    }

    /** Writes a full snapshot of every observed enemy to the log. */
    public void snapshotObserved() {
        this.pending.add(() -> {
            this.world.enemyObservation().snapshotAll();
            this.report("Snapshot written to the log");
        });
    }

    /** What the selection row works on, as of the last {@link #runPending}. */
    public DevSelection selection() {
        return this.selection;
    }

    /**
     * {@code values} fill the kind's {@link DevEffects#enemyFields fields}, in order. Whether the effect took hold is
     * known only once it runs, so that comes as a {@link #report()}.
     *
     * @return what was queued, or why nothing was
     */
    public String applyEffectToEnemy(EffectKind kind, List<Float> values) {
        return DevEffects.whyUnusable(kind).map(why -> kind.title() + " " + why)
                .or(() -> problemWith(DevEffects.enemyFields(kind), values))
                .orElseGet(() -> this.applyToSelectedEnemy(kind, values));
    }

    private String applyToSelectedEnemy(EffectKind kind, List<Float> values) {
        return this.onSelectedEnemy("Applying " + kind.title(), this.intervening("dev:effect", mob -> {
            AttackProfile dealtBy = kind == EffectKind.BLEEDING ? this.attack.pastArmorAndPlating() : this.attack;
            DamageSink sink = damage -> mob.doDamage(damage, dealtBy);
            DevEffects.enemyEffects(kind, values, sink).forEach(effect -> mob.applyEffect(effect, this.origin));
            if (kind.category() == EffectCategory.HEX && mob.hasEffect(kind)) {
                this.hexCaster.record(mob, kind);
            }
            this.report(mob.hasEffect(kind) ? "Applied " + kind.title()
                    : kind.title() + " didn't take hold: immune or kept out");
        }));
    }

    /** @return what happened, or why nothing did */
    public String clearEnemyEffects() {
        return this.onSelectedEnemy("Cleared its effects", this.intervening("dev:clear", DefinedEnemyMob::clearEffects));
    }

    /** Through the normal hit, so bounty and XP are paid. */
    public String killSelectedEnemy() {
        return this.onSelectedEnemy("Killed it",
                this.intervening("dev:kill", mob -> mob.doDamage(Damage.lethal(DamageType.PHYSICAL))));
    }

    public String healSelectedEnemy() {
        return this.onSelectedEnemy("Healed it to full", this.intervening("dev:heal", DefinedEnemyMob::restoreHealth));
    }

    /** Takes it off the board and pays nothing. */
    public String removeSelectedEnemy() {
        return this.onSelectedEnemy("Removed it", mob -> {
            this.noteIntervention();
            this.world.enemyObservation().end(mob, "removed");
            this.world.enemies().remove(mob);
        });
    }

    /** {@code change}, counted, with {@code cause} naming it in the trace of an observed enemy it touches. */
    private Consumer<DefinedEnemyMob> intervening(String cause, Consumer<DefinedEnemyMob> change) {
        return mob -> {
            this.noteIntervention();
            this.world.enemyObservation().during(cause, () -> change.accept(mob));
        };
    }

    /** Has {@code change} done to the selected tower, if there is one by then, and counts it. */
    private void interveneOnSelectedTower(Consumer<Tower> change) {
        this.pending.add(() -> this.selectedTower().ifPresent(tower -> {
            this.noteIntervention();
            change.accept(tower);
        }));
    }

    /**
     * A buff or a debuff: {@code values} fill the term's {@link DevEffects#towerFields fields}, in order.
     *
     * @return what happened, or why nothing did
     */
    public String grantToSelectedTower(TowerTerm term, List<Float> values) {
        return DevEffects.whyUngrantable(term).map(why -> term.title() + " " + why)
                .or(() -> Optional.of("Select a tower first")
                        .filter(_ -> this.selection.kind() != DevSelection.Kind.TOWER))
                .or(() -> problemWith(DevEffects.towerFields(term), values))
                .orElseGet(() -> this.grantSelectedTower(term, values));
    }

    private String grantSelectedTower(TowerTerm term, List<Float> values) {
        this.interveneOnSelectedTower(tower -> DevEffects.towerGrant(term, values).ifPresent(grant -> {
            switch (grant) {
                case DevEffects.TowerGrant.Status status -> tower.receiveStatus(status.status());
                case DevEffects.TowerGrant.Jam jam -> this.jammer.jam(tower, jam.ticks(), jam.aura());
            }
        }));
        return "Granted " + term.title() + " to " + this.selection.description();
    }

    /** The first value that doesn't fit its field, or a count that doesn't match. */
    private static Optional<String> problemWith(List<DevField> fields, List<Float> values) {
        if (values.size() != fields.size()) {
            return Optional.of("Expected " + fields.size() + " values, got " + values.size());
        }
        return IntStream.range(0, fields.size()).mapToObj(i -> fields.get(i).problemWith(values.get(i)))
                .flatMap(Optional::stream).findFirst();
    }

    private String onSelectedEnemy(String done, Consumer<DefinedEnemyMob> change) {
        if (this.selection.kind() != DevSelection.Kind.ENEMY) {
            return "Select an enemy first";
        }
        this.pending.add(() -> this.selectedEnemy().ifPresent(change));
        return done;
    }

    /** Game-loop thread only: the enemy selection belongs to it. */
    private Optional<DefinedEnemyMob> selectedEnemy() {
        return this.world.enemySelection().selectedAlive().map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED));
    }

    private DevSelection currentSelection() {
        return this.selectedTower().map(tower -> DevSelection.tower(tower.displayName()))
                .or(() -> this.selectedEnemy().map(mob -> DevSelection.enemy(
                        "#" + mob.id() + " " + mob.definition().title(), mob.isObserved())))
                .orElse(DevSelection.none());
    }

    /** @return what happened, or why nothing did */
    public String grantXpToSelected(int xp) {
        if (this.selection.kind() != DevSelection.Kind.TOWER) {
            return "Select a tower first";
        }
        this.interveneOnSelectedTower(tower -> tower.earnXp(xp));
        return "+" + xp + " XP to " + this.selection.description();
    }

    /**
     * Makes the selected tower's abilities ready: the ones it casts itself cast on its next turn that finds a target.
     *
     * @return what happened, or why nothing did
     */
    public String readySelectedTowerAbilities() {
        if (this.selection.kind() != DevSelection.Kind.TOWER) {
            return "Select a tower first";
        }
        this.interveneOnSelectedTower(Tower::readyAbilities);
        return "Readied the abilities of " + this.selection.description();
    }

    /** What the last queued change turned out to do, once the game-loop thread ran it. */
    public Report report() {
        return this.report;
    }

    /** Game-loop thread only, the one writer. */
    private void report(String text) {
        this.report = new Report(this.report.serial() + 1, text);
    }

    /** The installed level's paths, at least one: the spawn box picks among them. */
    public int pathCount() {
        return Math.max(1, this.world.level().pathCount());
    }

    public Optional<Tower> selectedTower() {
        return this.highlight.get().selectedAmong(this.world.towers().all(), this.world.getBoard().scale());
    }

    /** Runs the queued changes. Call on the game-loop thread only. */
    public void runPending() {
        for (Runnable change = this.pending.poll(); change != null; change = this.pending.poll()) {
            change.run();
        }
        // Here too, for a tower built while the game is paused.
        this.earlierRoundsXp.doTick();
        this.selection = this.currentSelection();
    }

    /**
     * One line saying what a queued change did; {@code serial} grows with every report, so the same words twice
     * still read as news.
     */
    public record Report(long serial, String text) {
    }

    /** A wave script's parse: the wave it would spawn, or the problem that stops it, in a few words and in full. */
    public record WaveScriptCheck(Optional<Wave> wave, String problem, String whole) {

        static WaveScriptCheck of(Wave wave) {
            return new WaveScriptCheck(Optional.of(wave), "", "");
        }

        static WaveScriptCheck problem(String problem) {
            return new WaveScriptCheck(Optional.empty(), problem, problem);
        }
    }
}
