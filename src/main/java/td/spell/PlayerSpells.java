package td.spell;

import td.board.BoardGeometry;
import td.cell.CellHighlight;
import td.enemy.EnemyRegistry;
import td.enemy.EnemySelection;
import td.save.SpellsSave;
import td.tower.Tower;
import td.tower.TowerRoster;
import td.tower.spell.AimPreview;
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
import java.util.function.Supplier;

/**
 * The player's spells: the bar's slots, the casts the window asks for, and who casts them. A cast lands on the first
 * tick of a running round after it was asked for; the engine alone decides which tower casts it and on what, and a
 * cast with nothing valid to land on is refused and spends nothing. Only the game loop works it, but for
 * {@link #request}, {@link #bar} and {@link #save}.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class PlayerSpells {

    private final TowerRoster towers;
    private final CastResolver resolver;
    private final BooleanSupplier castThemselves;
    private final Queue<CastRequest> requests = new ConcurrentLinkedQueue<>();
    // In the order each source first had a spell to offer, with the casts refused so far.
    private final Map<SpellSource, Integer> slots = new LinkedHashMap<>();
    // The slots' order as a save reads it, from any thread; replaced whole as a slot is added.
    private volatile List<SpellSource> order = List.of();
    private volatile SpellBar bar = SpellBar.empty();

    /**
     * The spells of {@code towers}, cast on {@code enemies} on {@code board}, with {@code enemySelection} what a tap
     * casts on; while {@code castThemselves} says so, every ready tower casts at its own aim.
     */
    public PlayerSpells(TowerRoster towers, EnemyRegistry enemies, EnemySelection enemySelection,
                        Supplier<BoardGeometry> board, BooleanSupplier castThemselves) {
        this.towers = towers;
        this.resolver = new CastResolver(towers, enemies, enemySelection, board);
        this.castThemselves = castThemselves;
    }

    /** Any thread: asks for {@code cast}, which lands on the next tick of a running round. */
    public void request(CastRequest cast) {
        this.requests.add(cast);
    }

    /**
     * Each tick, before the towers' turns: every cast asked for lands, or is dropped when {@code roundRuns} is false;
     * then, while the rule says so, every ready tower casts at its own aim. {@code selection} is the selected cell.
     */
    public void castDue(boolean roundRuns, CellHighlight selection) {
        for (CastRequest cast = this.requests.poll(); cast != null; cast = this.requests.poll()) {
            if (roundRuns && !this.land(cast, selection)) {
                this.slots.computeIfPresent(cast.source(), (_, refused) -> refused + 1);
            }
        }
        if (roundRuns && this.castThemselves.getAsBoolean()) {
            this.castOwnAims();
        }
    }

    private boolean land(CastRequest cast, CellHighlight selection) {
        return this.resolver.resolve(cast, selection).filter(resolved -> resolved.caster().cast(resolved.aim()))
                .isPresent();
    }

    /** Every ready tower casts where its own targeting would: the balance tools' caster. */
    private void castOwnAims() {
        this.towers.all().forEach(AutoCaster::castAtOwnAim);
    }

    /** Frame build: what a cast of {@code aiming} would do now, without casting. */
    public AimSight sight(CastRequest aiming, CellHighlight selection) {
        return this.resolver.resolve(aiming, selection).map(resolved -> {
            AimPreview preview = resolved.caster().preview(resolved.aim());
            return new AimSight(preview.valid(), Optional.of(resolved.tower()), preview.marks());
        }).orElse(AimSight.none());
    }

    /**
     * The render pulse: notes any source that has a spell to offer for the first time, and publishes the bar as it
     * stands with {@code selection}, replacing the published one only when it changed.
     */
    public void publishBar(CellHighlight selection) {
        this.noteSlots();
        List<SpellBar.Slot> shown = new ArrayList<>(this.slots.size());
        this.slots.forEach((source, refused) -> shown.add(this.slotOf(source, selection).withRefusals(refused)));
        SpellBar next = new SpellBar(shown);
        if (!next.equals(this.bar)) {
            this.bar = next;
        }
    }

    private SpellBar.Slot slotOf(SpellSource source, CellHighlight selection) {
        List<Tower> ready = this.resolver.readyTowers(source, selection);
        Optional<SpellCaster> shown = ready.stream().findFirst().flatMap(Tower::spellCaster)
                .or(() -> this.resolver.anyCaster(source));
        if (shown.isEmpty()) {
            return SpellBar.Slot.empty(source);
        }
        SpellOffer offer = shown.get().offer();
        boolean onSelection = offer.shape().takesOneUnit() && !ready.isEmpty()
                && this.resolver.onSelection().filter(aim -> shown.get().preview(aim).valid()).isPresent();
        return SpellBar.Slot.offering(source, offer.spell(), offer.shape()).withReady(ready.size())
                .withCastsOnSelection(onSelection);
    }

    /** Gives every tower type that owns a spell now a slot, at the bar's end, if it has none yet. */
    private void noteSlots() {
        for (Tower tower : this.towers.all()) {
            if (tower.spellCaster().isPresent()
                    && this.slots.putIfAbsent(new SpellSource.OfTower(tower.getType()), 0) == null) {
                this.order = List.copyOf(this.slots.keySet());
            }
        }
    }

    /** Any thread: the bar as the last render pulse published it. */
    public SpellBar bar() {
        return this.bar;
    }

    /** Any thread: what a save keeps, the slots in their order as the last render pulse found them. */
    public SpellsSave save() {
        return new SpellsSave(0, this.order.stream().map(SpellSource::word).toList());
    }

    /** Puts {@code saved} back: its slots, in their order, none refused; a cast asked for before is dropped. */
    public void restore(SpellsSave saved) {
        this.requests.clear();
        this.slots.clear();
        saved.slots().forEach(word -> SpellSource.ofWord(word).ifPresent(source -> this.slots.put(source, 0)));
        this.order = List.copyOf(this.slots.keySet());
    }

    /** A level unloaded: no slot, no cast waiting, an empty bar. */
    public void clear() {
        this.requests.clear();
        this.slots.clear();
        this.order = List.of();
        this.bar = SpellBar.empty();
    }
}
