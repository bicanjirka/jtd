package td.tower.burst;

import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;

/**
 * The hexes one Hexer has on enemies now. The enemy's effect is the hex's timer; the ledger only watches for it to
 * end or for its carrier to go, and remembers how much damage the enemy had taken when it was cast and how long it was
 * cast for.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class HexLedger {

    /** A hex that ends with no more than this left when last watched ran its time out. */
    private static final int LAST_TICKS = 1;

    private final List<Entry> entries = new ArrayList<>();

    /** A hex of {@code kind}, cast for {@code castTicks}, just went on {@code enemy}; one it had already starts over. */
    public void record(EnemyMob enemy, EffectKind kind, int castTicks) {
        this.entries.removeIf(entry -> entry.enemy() == enemy && entry.kind() == kind);
        this.entries.add(Entry.watching(enemy, kind, -enemy.damageTaken(), castTicks));
    }

    /**
     * A hex of {@code kind} jumped onto {@code enemy} carrying {@code stored}: one it already had merges with it,
     * keeping both records and the longer cast.
     */
    public void recordJump(EnemyMob enemy, EffectKind kind, int castTicks, long stored) {
        long held = this.entries.stream()
                .filter(entry -> entry.enemy() == enemy && entry.kind() == kind)
                .mapToLong(Entry::stored).sum();
        int cast = this.entries.stream()
                .filter(entry -> entry.enemy() == enemy && entry.kind() == kind)
                .mapToInt(Entry::castTicks).max().orElse(castTicks);
        this.entries.removeIf(entry -> entry.enemy() == enemy && entry.kind() == kind);
        this.entries.add(Entry.watching(enemy, kind, held + stored - enemy.damageTaken(),
                Math.max(cast, castTicks)));
    }

    public boolean isEmpty() {
        return this.entries.isEmpty();
    }

    /** Each hex watched on a living enemy, in the order it was cast, with the damage it has recorded. */
    public List<Watched> watched() {
        return this.entries.stream()
                .filter(entry -> !entry.enemy().isDead())
                .map(entry -> new Watched(entry.enemy(), entry.kind(), entry.stored()))
                .toList();
    }

    /**
     * What happened to the hexes since the last call: each one that ran out on a living enemy, and each enemy that is
     * gone carrying some, once with all of them. Either way they are no longer watched.
     */
    public List<HexEvent> settle() {
        List<HexEvent> events = new ArrayList<>();
        // In the order the hexes were cast, so a run reproduces.
        Map<EnemyMob, List<HexEvent.CarriedHex>> gone = new LinkedHashMap<>();
        for (ListIterator<Entry> it = this.entries.listIterator(); it.hasNext(); ) {
            Entry entry = it.next();
            if (entry.enemy().isDead()) {
                gone.computeIfAbsent(entry.enemy(), _ -> new ArrayList<>())
                        .add(new HexEvent.CarriedHex(entry.kind(), entry.castTicks(), entry.stored()));
                it.remove();
            } else if (entry.enemy().hasEffect(entry.kind())) {
                it.set(entry.withLeft(left(entry.enemy(), entry.kind(), entry.left())));
            } else {
                events.add(new HexEvent.Ended(entry.enemy(), entry.kind(), entry.stored(), entry.left() <= LAST_TICKS));
                it.remove();
            }
        }
        gone.forEach((enemy, hexes) -> events.add(new HexEvent.Gone(enemy, hexes)));
        return events;
    }

    /** The ticks {@code kind} has left on {@code enemy}, or {@code otherwise} when it has none. */
    private static int left(EnemyMob enemy, EffectKind kind, int otherwise) {
        return enemy.activeEffect(kind).map(Effect::remainingTicks).orElse(otherwise);
    }

    /** A hex watched, with the damage it has recorded, in units. */
    record Watched(EnemyMob enemy, EffectKind kind, long stored) {
    }

    /**
     * {@code offset} is what the hex carried in less what the enemy had taken when it went on; {@code left} the ticks
     * it had to run when last watched.
     */
    private record Entry(EnemyMob enemy, EffectKind kind, long offset, int castTicks, int left) {

        /** A hex of {@code kind} on {@code enemy} watched from now, with the time it has to run. */
        static Entry watching(EnemyMob enemy, EffectKind kind, long offset, int castTicks) {
            return new Entry(enemy, kind, offset, castTicks, HexLedger.left(enemy, kind, castTicks));
        }

        Entry withLeft(int ticks) {
            return new Entry(this.enemy, this.kind, this.offset, this.castTicks, ticks);
        }


        /** What the enemy took under the hex, and what the hex carried in. */
        long stored() {
            return this.enemy.damageTaken() + this.offset;
        }
    }
}
