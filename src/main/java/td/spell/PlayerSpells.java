package td.spell;

import td.board.BoardGeometry;
import td.cell.CellHighlight;
import td.enemy.EnemyRegistry;
import td.enemy.EnemySelection;
import td.tower.Tower;
import td.tower.TowerRoster;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The player's spells: the bar's slots, the casts the window asks for, and who casts them. A cast lands on the first
 * tick after it was asked for if that tick has enemies out, a wave's or ones no wave sent, and is refused otherwise; the
 * engine alone decides which tower casts it and on what, and a cast with nothing valid to land on is refused too. A
 * refused cast spends nothing. Only the game loop works it, but for
 * {@link #request}, {@link #bar} and {@link #save}.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class PlayerSpells {

    private final TowerRoster towers;
    private final Supplier<LevelSpellSet> levelSpells;
    private final MoraleSpell morale;
    private final BreachSpell breach;
    private final CastResolver resolver;
    private final BooleanSupplier castThemselves;
    private final Queue<CastRequest> requests = new ConcurrentLinkedQueue<>();
    // Made once: the house caster runs on every tick.
    private final Consumer<LevelSpell> castAtOwnAim = spell -> AutoCaster.castAtOwnAim(this.casterOf(spell));
    // In the order each source first had a spell to offer, with the casts refused so far.
    private final Map<SpellSource, Integer> slots = new LinkedHashMap<>();
    // The render pulse's slots, filled again each pulse and copied only into a bar that differs from the published one.
    private final List<SpellBar.Slot> building = new ArrayList<>();
    // The slots' order as a save reads it, from any thread; replaced whole as a slot is added.
    private volatile List<SpellSource> order = List.of();
    private volatile SpellBar bar = SpellBar.empty();
    private volatile boolean lastAimLands;
    private volatile boolean aimBlocked;
    // The tick the last castDue ran on: what a level's spell is cast on.
    private int now;
    // The rounds over before the next, or the one out: what opens the level's advanced spell.
    private int roundsDone;

    /**
     * The spells of {@code towers} and the ones {@code levelSpells} gives, cast on {@code enemies} on {@code board},
     * with {@code enemySelection} what a tap casts on; while {@code castThemselves} says so, every ready caster casts
     * at its own aim.
     */
    public PlayerSpells(TowerRoster towers, EnemyRegistry enemies, EnemySelection enemySelection,
                        Supplier<BoardGeometry> board, Supplier<LevelSpellSet> levelSpells,
                        BooleanSupplier castThemselves) {
        this.towers = towers;
        this.levelSpells = levelSpells;
        this.morale = new MoraleSpell(enemies, towers, board, () -> this.now);
        this.breach = new BreachSpell(enemies, board, () -> this.now);
        this.resolver = new CastResolver(towers, enemies, enemySelection, board, this::casterOf);
        this.castThemselves = castThemselves;
    }

    /** What casts the level's spell {@code spell}. */
    private SpellCaster casterOf(LevelSpell spell) {
        return switch (spell) {
            case MORALE -> this.morale;
            case BREACH -> this.breach;
        };
    }

    /** Any thread: asks for {@code cast}, which lands on the next tick with enemies out. */
    public void request(CastRequest cast) {
        this.requests.add(cast);
    }

    /**
     * Each tick, before the towers' turns: what the level's spells hold lets go once its time is over; every cast asked
     * for lands, or is refused, and so dropped, when {@code enemiesOut} is false; then, while the rule says so, every
     * ready caster casts at its own aim. {@code gameTime} is the tick, {@code selection} the selected cell.
     */
    public void castDue(int gameTime, boolean enemiesOut, CellHighlight selection) {
        this.now = gameTime;
        this.morale.settle(gameTime);
        this.breach.settle(gameTime);
        this.noteSlots();
        for (CastRequest cast = this.requests.poll(); cast != null; cast = this.requests.poll()) {
            if (!enemiesOut || !this.land(cast, selection)) {
                this.slots.computeIfPresent(cast.source(), (_, refused) -> refused + 1);
            }
        }
        if (enemiesOut && this.castThemselves.getAsBoolean()) {
            this.castOwnAims();
        }
    }

    private boolean land(CastRequest cast, CellHighlight selection) {
        return this.resolver.resolve(cast, selection).map(resolved -> resolved.caster().cast(resolved.aim()))
                .orElse(false);
    }

    /** Every ready caster casts where its own targeting would: the balance tools' caster. */
    private void castOwnAims() {
        List<Tower> all = this.towers.all();
        for (int i = 0; i < all.size(); i++) {
            AutoCaster.castAtOwnAim(all.get(i));
        }
        LevelSpellSet level = this.levelSpells.get();
        level.basic().ifPresent(this.castAtOwnAim);
        level.advanced().ifPresent(this.castAtOwnAim);
    }

    /**
     * Frame build: what a cast of {@code aiming} would do now, without casting. Whether it would land is kept for
     * {@link #lastAimLands}, and whether it is blocked for {@link #aimBlocked}.
     */
    public AimSight sight(CastRequest aiming, CellHighlight selection) {
        AimSight sight = this.resolver.resolve(aiming, selection).map(resolved ->
                AimSight.of(resolved.offer(), resolved.caster().preview(resolved.aim())).withCaster(resolved.tower())
                        .withPointer(aiming.aim().pointer())).orElse(AimSight.none());
        this.lastAimLands = sight.valid();
        this.aimBlocked = sight.blocked();
        return sight;
    }

    /**
     * Any thread: whether a cast of the aim the last frame showed would have landed. The window reads it as a click ends
     * an aim, so a click on a spot shown invalid keeps the aim; the cast it posts is still checked as it lands.
     */
    public boolean lastAimLands() {
        return this.lastAimLands;
    }

    /** Any thread: whether the aim the last frame showed points at what the spell may not be cast on. */
    public boolean aimBlocked() {
        return this.aimBlocked;
    }

    /**
     * The render pulse: notes any source that has a spell to offer for the first time, and publishes the bar as it
     * stands with {@code selection}, replacing the published one only when it changed.
     */
    public void publishBar(CellHighlight selection) {
        this.noteSlots();
        this.building.clear();
        this.slots.forEach((source, refused) -> this.building.add(this.slotOf(source, selection).withRefusals(refused)));
        if (!this.building.equals(this.bar.slots())) {
            this.bar = new SpellBar(this.building);
        }
    }

    private SpellBar.Slot slotOf(SpellSource source, CellHighlight selection) {
        List<CastResolver.Ready> ready = this.resolver.ready(source, selection);
        Optional<SpellCaster> shown = ready.stream().findFirst().map(CastResolver.Ready::caster)
                .or(() -> this.resolver.anyCaster(source));
        if (shown.isEmpty()) {
            return SpellBar.Slot.empty(source);
        }
        SpellOffer offer = shown.get().offer();
        boolean onSelection = offer.shape().takesOneUnit() && !ready.isEmpty() && this.resolver
                .onSelection(offer.shape(), selection).filter(aim -> shown.get().preview(aim).valid()).isPresent();
        int count = switch (source) {
            case SpellSource.OfLevel level -> ready.isEmpty() ? 0 : this.castsHeld(level.spell());
            case SpellSource.OfTower _ -> ready.size();
        };
        boolean locked = switch (source) {
            case SpellSource.OfLevel level -> this.locked(level.spell());
            case SpellSource.OfTower _ -> false;
        };
        boolean waits = switch (source) {
            case SpellSource.OfLevel _ -> false;
            case SpellSource.OfTower _ -> ready.isEmpty();
        };
        SpellBar.Slot offered = SpellBar.Slot.offering(source, offer.spell(), offer.shape()).withReady(count)
                .withCastsOnSelection(onSelection);
        SpellBar.Slot slot = waits ? offered.withWait(SpellBar.Wait.of(offer.left())) : offered;
        return locked ? slot.withOpensWith(this.levelSpells.get().advancedAfterWave() + 1) : slot;
    }

    /** Whether the level's spell {@code spell} waits for its round to be won before it opens. */
    private boolean locked(LevelSpell spell) {
        return switch (spell) {
            case MORALE -> false;
            case BREACH -> this.breach.locked();
        };
    }

    /** How many casts of the level's spell {@code spell} are held now: its stock. */
    private int castsHeld(LevelSpell spell) {
        return switch (spell) {
            case MORALE -> this.morale.stock();
            case BREACH -> 1;
        };
    }

    /**
     * Gives the level's spells their slots ahead of every other, and every tower type that owns a spell now a slot, at
     * the bar's end, if it has none yet. It runs on every tick and builds nothing but a slot: a tower of a type with a
     * slot is not asked again.
     */
    private void noteSlots() {
        if (this.slots.isEmpty() && this.levelSpells.get().offersAny()) {
            this.noteLevelSlots();
        }
        List<Tower> all = this.towers.all();
        for (int i = 0; i < all.size(); i++) {
            Tower tower = all.get(i);
            SpellSource source = SpellSource.OfTower.of(tower.getType());
            if (!this.slots.containsKey(source) && tower.spellCaster().isPresent()) {
                this.slots.put(source, 0);
                this.order = List.copyOf(this.slots.keySet());
            }
        }
    }

    private void noteLevelSlots() {
        LevelSpellSet level = this.levelSpells.get();
        level.basic().ifPresent(this::noteLevelSlot);
        level.advanced().ifPresent(this::noteLevelSlot);
    }

    private void noteLevelSlot(LevelSpell spell) {
        if (this.slots.putIfAbsent(new SpellSource.OfLevel(spell), 0) == null) {
            this.order = List.copyOf(this.slots.keySet());
        }
    }

    /**
     * A round won: Morale gains a cast in stock, what the level's spells hold lets go, and the Breach opens once
     * enough rounds are won.
     */
    public void roundWon() {
        this.morale.roundWon();
        this.roundsDone++;
        this.breach.roundsDone(this.roundsDone, this.levelSpells.get().advancedAfterWave());
    }

    /** Debug: {@code rounds} rounds are passed over: Morale's stock is as if each was won. */
    public void roundsSkipped(int rounds) {
        for (int round = 0; round < rounds; round++) {
            this.morale.roundWon();
        }
    }

    /** The board is cleared: what the level's spells hold lets go. */
    public void letGo() {
        this.morale.letGo();
        this.breach.letGo();
    }

    /** Round {@code round}, counted from 0, is sent: the Breach opens once enough rounds are won, and renews. */
    public void roundSent(int round) {
        this.roundsDone = round;
        this.breach.roundSent(round, this.levelSpells.get().advancedAfterWave());
    }

    /** Game loop: whether the level's advanced spell opened with the round won last, however long ago that was. */
    public boolean lastRoundOpenedAdvanced() {
        return this.roundsDone == this.levelSpells.get().advancedAfterWave();
    }

    /** Any thread: Morale's casts in stock, which a save keeps. */
    public int stock() {
        return this.morale.stock();
    }

    /** Game loop: whom Morale works on now, for the board. */
    public List<MoraleMark> moraleMarks() {
        return this.morale.marks();
    }

    /** Game loop: the breaches open now, for the board. */
    public List<BreachMark> breaches() {
        return this.breach.marks();
    }

    /** Any thread: the bar as the last render pulse published it. */
    public SpellBar bar() {
        return this.bar;
    }

    /** Any thread: the slots in their order as the game loop last found them, which a save keeps. */
    public List<SpellSource> slots() {
        return this.order;
    }

    /**
     * Puts {@code saved} back: the level's slots first, then those, in their order, none refused, {@code stock} casts
     * of Morale, and the Breach as {@code roundsDone} rounds over leave it; a cast asked for before is dropped.
     */
    public void restore(List<SpellSource> saved, int stock, int roundsDone) {
        this.requests.clear();
        this.slots.clear();
        this.noteLevelSlots();
        saved.forEach(source -> this.slots.putIfAbsent(source, 0));
        this.order = List.copyOf(this.slots.keySet());
        this.morale.restore(stock);
        this.breach.clear();
        this.roundsDone = roundsDone;
        this.breach.roundsDone(roundsDone, this.levelSpells.get().advancedAfterWave());
    }

    /** A level unloaded: no slot, no cast waiting, an empty bar, Morale's stock as a level starts it. */
    public void clear() {
        this.requests.clear();
        this.slots.clear();
        this.order = List.of();
        this.bar = SpellBar.empty();
        this.morale.restore(MoraleSpell.STOCK_AT_START);
        this.breach.clear();
        this.roundsDone = 0;
    }
}
