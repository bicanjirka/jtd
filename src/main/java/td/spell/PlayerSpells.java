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
 * refused cast spends nothing. Only the game loop works it, but for the methods that say any thread may call them.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class PlayerSpells {

    private final TowerRoster towers;
    private final Supplier<LevelSpellSet> levelSpells;
    private final CastStock stock;
    private final RoundCast roundCast;
    private final MoraleSpell morale;
    private final BreachSpell breach;
    private final CastResolver resolver;
    private final BooleanSupplier castThemselves;
    private final BooleanSupplier endless;
    private final Queue<CastRequest> requests = new ConcurrentLinkedQueue<>();
    // Made once: the house caster runs on every tick.
    private final Consumer<LevelSpell> castAtOwnAim = spell -> AutoCaster.castAtOwnAim(this.casterOf(spell));
    // The whole bar in its keys' order, with the casts refused so far; empty until there is a first spell to cast.
    private final Map<SpellSource, Integer> slots = new LinkedHashMap<>();
    // The level's spells the slots were opened with.
    private LevelSpellSet opened = LevelSpellSet.none();
    // The render pulse's slots, filled again each pulse and copied only into a bar that differs from the published one.
    private final List<SpellBar.Slot> building = new ArrayList<>();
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
     * at its own aim; while {@code endless} says so, the level's spells are always ready and spend nothing.
     */
    public PlayerSpells(TowerRoster towers, EnemyRegistry enemies, EnemySelection enemySelection,
                        Supplier<BoardGeometry> board, Supplier<LevelSpellSet> levelSpells,
                        BooleanSupplier castThemselves, BooleanSupplier endless) {
        this.towers = towers;
        this.levelSpells = levelSpells;
        this.stock = new CastStock(endless);
        this.roundCast = new RoundCast(endless);
        this.morale = new MoraleSpell(enemies, towers, board, () -> this.now, this.stock);
        this.breach = new BreachSpell(enemies, board, () -> this.now, this.roundCast);
        this.resolver = new CastResolver(towers, enemies, enemySelection, board, this::casterOf);
        this.castThemselves = castThemselves;
        this.endless = endless;
    }

    /** What casts the level's spell {@code spell}. */
    private LevelSpellCaster casterOf(LevelSpell spell) {
        return switch (spell) {
            case MORALE -> this.morale;
            case BREACH -> this.breach;
        };
    }

    /** Any thread: asks for {@code cast}, which the next tick lands or refuses. */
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
        this.openBar();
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
     * The render pulse: publishes the bar as it stands with {@code selection}, replacing the published one only when it
     * changed.
     */
    public void publishBar(CellHighlight selection) {
        this.openBar();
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
            case SpellSource.OfLevel level -> ready.isEmpty() ? 0 : level.spell().advanced() ? 1 : this.stock.held();
            case SpellSource.OfTower _ -> ready.size();
        };
        boolean locked = switch (source) {
            case SpellSource.OfLevel level -> level.spell().advanced() && this.roundCast.locked();
            case SpellSource.OfTower _ -> false;
        };
        boolean castsEndlessly = switch (source) {
            case SpellSource.OfLevel _ -> this.endless.getAsBoolean();
            case SpellSource.OfTower _ -> false;
        };
        boolean waits = switch (source) {
            case SpellSource.OfLevel _ -> false;
            case SpellSource.OfTower _ -> ready.isEmpty();
        };
        SpellBar.Slot offered = SpellBar.Slot.offering(source, offer.spell(), offer.shape()).withReady(count)
                .withCastsOnSelection(onSelection).withEndless(castsEndlessly);
        SpellBar.Slot slot = waits ? offered.withWait(SpellBar.Wait.of(offer.left())) : offered;
        return locked ? slot.withOpensWith(this.levelSpells.get().advancedAfterWave() + 1) : slot;
    }

    /**
     * Gives every source its slot at once, as soon as the level or any tower has a spell, so no slot moves as another
     * spell comes; an act that gives the player other spells puts them in the last act's place. It runs on every tick:
     * once the bar is open it asks nobody.
     */
    private void openBar() {
        LevelSpellSet given = this.levelSpells.get();
        if (this.slots.isEmpty() ? this.anySpell() : !given.equals(this.opened)) {
            Map<SpellSource, Integer> refused = Map.copyOf(this.slots);
            this.slots.clear();
            SpellSource.inKeyOrder(given).forEach(source -> this.slots.put(source, refused.getOrDefault(source, 0)));
            this.opened = given;
        }
    }

    private boolean anySpell() {
        if (this.levelSpells.get().offersAny()) {
            return true;
        }
        List<Tower> all = this.towers.all();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).spellCaster().isPresent()) {
                return true;
            }
        }
        return false;
    }

    /**
     * A round won: one more cast of the level's basic spell is held and what that spell holds lets go, and the advanced
     * one opens once enough rounds are won.
     */
    public void roundWon() {
        this.stock.roundWon();
        this.morale.letGo();
        this.roundsDone++;
        this.roundCast.roundsDone(this.roundsDone, this.levelSpells.get().advancedAfterWave());
    }

    /** Debug: {@code rounds} rounds are passed over: the stock is as if each was won. */
    public void roundsSkipped(int rounds) {
        for (int round = 0; round < rounds; round++) {
            this.stock.roundWon();
        }
    }

    /** The board is cleared: what the level's spells hold lets go. */
    public void letGo() {
        this.morale.letGo();
        this.breach.letGo();
    }

    /** Round {@code round}, counted from 0, is sent: the advanced spell opens once enough rounds are won, and renews. */
    public void roundSent(int round) {
        this.roundsDone = round;
        this.roundCast.roundSent(round, this.levelSpells.get().advancedAfterWave());
        this.breach.letGo();
    }

    /** Game loop: whether the level's advanced spell opened with the round won last, however long ago that was. */
    public boolean lastRoundOpenedAdvanced() {
        return this.roundsDone == this.levelSpells.get().advancedAfterWave();
    }

    /** Any thread: the casts of the level's basic spell in stock, which a save keeps. */
    public int stock() {
        return this.stock.held();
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

    /**
     * Puts {@code stock} casts of the level's basic spell back, and its advanced one as {@code roundsDone} rounds over
     * leave it; no cast counts as refused, and one asked for before is dropped.
     */
    public void restore(int stock, int roundsDone) {
        this.requests.clear();
        this.slots.clear();
        this.letGo();
        this.stock.restore(stock);
        this.roundCast.clear();
        this.roundsDone = roundsDone;
        this.roundCast.roundsDone(roundsDone, this.levelSpells.get().advancedAfterWave());
    }

    /** A level unloaded: no slot, no cast waiting, an empty bar, the stock as a level starts it. */
    public void clear() {
        this.requests.clear();
        this.slots.clear();
        this.bar = SpellBar.empty();
        this.letGo();
        this.stock.restore(CastStock.AT_START);
        this.roundCast.clear();
        this.roundsDone = 0;
    }
}
