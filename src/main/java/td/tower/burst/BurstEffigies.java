package td.tower.burst;

import td.damage.Damage;
import td.damage.DamageType;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HitResult;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.spell.AimRefusal;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * The Hexer's Effigies: each binds one enemy, which then loses a share of the health every other enemy round it loses,
 * whoever took it, as true damage; as it is bound, it and all round it are laid under every hex. What an Effigy passes on
 * is tallied on the enemy it reaches, so no Effigy passes it on again; an enemy carries one Effigy, and a binding ends with its own. An Effigy goes on while its tower is frozen.
 * What is bound is fight state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BurstEffigies {

    private static final Comparator<EnemyMob> HIGHEST_RANK_THEN_HEALTHIEST =
            Comparator.comparing(EnemyMob::getRank).thenComparingInt(EnemyMob::getHealth);

    private final TowerSite site;
    private final EnemyRegistry enemies;
    private final TowerStatPublisher published;
    private final TowerHits hits;
    private final BurstHexes hexes;
    private List<Binding> bindings = new ArrayList<>();

    BurstEffigies(TowerSite site, EnemyRegistry enemies, TowerStatPublisher published, TowerHits hits,
                  BurstHexes hexes) {
        this.site = site;
        this.enemies = enemies;
        this.published = published;
        this.hits = hits;
        this.hexes = hexes;
    }

    /**
     * The enemy of the highest rank in {@code inReach}, the healthiest among equals, that carries no Effigy and has
     * another enemy a tower may see within {@code radiusCells}: whom the tower's own aim binds.
     */
    Optional<EnemyMob> pick(List<EnemyMob> inReach, float radiusCells) {
        float radius = radiusCells * this.site.cellPixels();
        return inReach.stream()
                .filter(enemy -> !enemy.hasEffect(EffectKind.EFFIGY) && this.anyVisibleAround(enemy, radius))
                .max(HIGHEST_RANK_THEN_HEALTHIEST);
    }

    /**
     * Whether an Effigy may be cast on {@code enemy}: one a tower may aim at that carries none yet. An enemy may still
     * keep the effect off as it lands, as a held shield keeps every debuff off; no enemy can be asked that beforehand,
     * so the cast learns it in {@link #bind}.
     */
    static boolean bindable(EnemyMob enemy) {
        return refusalOf(enemy).isEmpty();
    }

    /** Why an Effigy may not bind {@code enemy}, if it may not. */
    static Optional<AimRefusal> refusalOf(EnemyMob enemy) {
        if (!enemy.canBeTargeted()) {
            return Optional.of(AimRefusal.UNSEEN);
        }
        return enemy.hasEffect(EffectKind.EFFIGY) ? Optional.of(AimRefusal.BOUND) : Optional.empty();
    }

    /**
     * Binds {@code enemy} as {@code spell} says, if it is {@link #bindable}: it loses its share of what those round it
     * lose, and every enemy a tower may see within the same radius, itself too, is laid under every hex. Tells whether it
     * bound it: not when the enemy kept the effect off.
     */
    boolean bind(EnemyMob enemy, BurstSpell.Effigy spell) {
        if (!bindable(enemy)) {
            return false;
        }
        int ticks = Math.round(spell.seconds() * TickRate.TICKS_PER_SECOND);
        float radius = spell.radiusCells() * this.site.cellPixels();
        this.hits.apply(enemy, sink -> Effect.timed(EffectKind.EFFIGY, ticks, sink));
        Optional<Effect> taken = enemy.activeEffect(EffectKind.EFFIGY);
        taken.ifPresent(effigy -> {
            this.bindings.add(new Binding(enemy, effigy.sink(), spell.share(), radius, ticks));
            // Copied: the hexes' own damage may change who is on the board.
            this.hexes.layBare(List.copyOf(InRangeTargetQuery.visible(enemy.position(), radius).matching(this.enemies)));
        });
        return taken.isPresent();
    }

    /** Whether an enemy other than {@code enemy} stands within {@code radius} of it where a tower may see it. */
    private boolean anyVisibleAround(EnemyMob enemy, float radius) {
        // A hidden enemy counts for nothing, so whom an Effigy binds gives none away.
        return InRangeTargetQuery.visible(enemy.position(), radius).matching(this.enemies).stream()
                .anyMatch(other -> other != enemy);
    }

    /**
     * Each bound enemy loses its share of what every other enemy round it lost since the last tick, less what an Effigy
     * passed on to them; one whose own Effigy is gone is let go.
     */
    void pass() {
        if (this.bindings.isEmpty()) {
            return;
        }
        this.bindings.removeIf(Binding::isOver);
        if (this.bindings.isEmpty()) {
            return;
        }
        EnemyMob[] roster = this.enemies.getEnemies();
        // Indexed, so a tick an Effigy holds through makes no iterator.
        for (int i = 0; i < this.bindings.size(); i++) {
            Binding binding = this.bindings.get(i);
            int due = binding.watch(roster);
            if (due > 0) {
                HitResult hit = this.hits.land(binding.enemy, Damage.trueDamage(DamageType.MAGIC, due),
                        this.published.stats().attack().withoutCrits().asShadow());
                binding.enemy.raiseTally(EffectKind.EFFIGY, hit.landed().amount());
            }
        }
    }

    /** The enemies bound now. */
    List<EffigyHold> held() {
        if (this.bindings.isEmpty()) {
            return List.of();
        }
        return this.bindings.stream()
                .filter(binding -> !binding.enemy.isDead())
                .map(binding -> new EffigyHold(binding.enemy, binding.radius,
                        binding.enemy.activeEffect(EffectKind.EFFIGY).map(Effect::remainingTicks).orElse(0),
                        binding.castTicks))
                .toList();
    }

    /** A wave's end: nothing bound. */
    void endFight() {
        this.bindings = new ArrayList<>();
    }

    /**
     * An enemy bound by one Effigy, told from any other by the sink its effect was cast with, and what each enemy round
     * it had lost, less what Effigies passed on to it, when last watched. It keeps that in two pairs of arrays it swaps,
     * which grow only when more enemies stand round it than ever before, so a watch makes nothing new.
     */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class Binding {
        private static final int FIRST_ROOM = 8;

        private final EnemyMob enemy;
        private final DamageSink effigy;
        private final float share;
        private final float radius;
        private final int castTicks;
        private EnemyMob[] watched = new EnemyMob[FIRST_ROOM];
        private long[] lostAt = new long[FIRST_ROOM];
        private int count;
        private EnemyMob[] filling = new EnemyMob[FIRST_ROOM];
        private long[] fillingLost = new long[FIRST_ROOM];
        private long lost;
        private long passed;

        private Binding(EnemyMob enemy, DamageSink effigy, float share, float radius, int castTicks) {
            this.enemy = enemy;
            this.effigy = effigy;
            this.share = share;
            this.radius = radius;
            this.castTicks = castTicks;
        }

        /**
         * Whether its enemy is dead or no longer holds this binding's own Effigy: one that ran out or was lifted and
         * another Hexer's cast on the same tick ends this binding all the same.
         */
        private boolean isOver() {
            return this.enemy.isDead() || this.enemy.activeEffect(EffectKind.EFFIGY)
                    .filter(effect -> effect.sink() == this.effigy).isEmpty();
        }

        /**
         * Watches the enemies of {@code roster} round its enemy now, adding what each one already watched lost since,
         * and what one watched that has died since lost up to its death; one coming in is watched from now, one gone
         * out alive is forgotten. What it owes its bound enemy now, in damage units.
         */
        int watch(EnemyMob[] roster) {
            double x = this.enemy.getX();
            double y = this.enemy.getY();
            int seen = 0;
            // The roster keeps its order from tick to tick, so the next match is most often just after the last one.
            int from = 0;
            for (EnemyMob other : roster) {
                if (other == this.enemy || !this.reaches(other, x, y) || !other.validTarget()) {
                    continue;
                }
                long lostSoFar = lostSoFar(other);
                from = this.addSince(other, lostSoFar, from);
                this.fill(seen, other, lostSoFar);
                seen++;
            }
            for (int i = 0; i < this.count; i++) {
                EnemyMob gone = this.watched[i];
                if (gone != null && gone.isDead() && this.reaches(gone, x, y)) {
                    this.lost += Math.max(0L, lostSoFar(gone) - this.lostAt[i]);
                }
                this.watched[i] = null;
            }
            this.swap(seen);
            long due = Math.round(this.lost * (double) this.share) - this.passed;
            this.passed += due;
            return (int) Math.min(Integer.MAX_VALUE, due);
        }

        /** What {@code other} has lost so far, less what Effigies passed on to it. */
        private static long lostSoFar(EnemyMob other) {
            return other.damageTaken() - other.tally(EffectKind.EFFIGY);
        }

        /** Whether {@code other} stands within its radius of {@code x, y}. */
        private boolean reaches(EnemyMob other, double x, double y) {
            double dx = other.getX() - x;
            double dy = other.getY() - y;
            return dx * dx + dy * dy < (double) this.radius * this.radius;
        }

        /**
         * If {@code other} was watched last time, adds what it lost since, now {@code lostSoFar}, and takes it off that
         * list; looks from {@code from} on and round. Where to look for the next one.
         */
        private int addSince(EnemyMob other, long lostSoFar, int from) {
            for (int k = 0; k < this.count; k++) {
                int i = from + k < this.count ? from + k : from + k - this.count;
                if (this.watched[i] == other) {
                    this.lost += Math.max(0L, lostSoFar - this.lostAt[i]);
                    this.watched[i] = null;
                    return i + 1;
                }
            }
            return from;
        }

        /** Notes {@code other}, having lost {@code lostSoFar}, as the {@code at}th one this watch sees. */
        private void fill(int at, EnemyMob other, long lostSoFar) {
            if (at == this.filling.length) {
                this.filling = Arrays.copyOf(this.filling, at * 2);
                this.fillingLost = Arrays.copyOf(this.fillingLost, at * 2);
            }
            this.filling[at] = other;
            this.fillingLost[at] = lostSoFar;
        }

        /** The {@code seen} enemies this watch filled in become the ones watched last time. */
        private void swap(int seen) {
            EnemyMob[] enemies = this.watched;
            long[] losses = this.lostAt;
            this.watched = this.filling;
            this.lostAt = this.fillingLost;
            this.count = seen;
            this.filling = enemies;
            this.fillingLost = losses;
        }
    }
}
