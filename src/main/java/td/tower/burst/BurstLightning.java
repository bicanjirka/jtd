package td.tower.burst;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Effect;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HitResult;
import td.path.Vec2;
import td.tower.AbilityBars;
import td.tower.Arrivals;
import td.tower.MomentMemory;
import td.tower.ShotArming;
import td.tower.ShotFlight;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStats;
import td.tower.TurnClock;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.tower.targeting.HighestHealthSelector;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.NearestSelector;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.TargetSelector;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The Stormcaller's lightning: an Arc's jumps from where a charged stone landed, each leaving the passive's stack, and a
 * cast's bolts, each leaving the bolt the board draws. What is on its way and drawn is fight state, which
 * {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BurstLightning {

    /** The pause between two jumps of an Arc, so each reads on its own. */
    private static final int HOP_TICKS = 4;
    /** How far above its target a Thunderstrike's bolt starts, in cells. */
    private static final float THUNDERSTRIKE_HEIGHT_CELLS = 2f;
    private static final TargetSelector THUNDERSTRIKE_AIM = PreferringSelector.priority(new HighestHealthSelector());

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final ShotArming arming;
    private final TowerHits hits;
    private final AbilityBars abilityBars;
    private final BurstPassive passive;
    private Strikes strikes = new Strikes();

    BurstLightning(TowerSite site, TurnClock clock, EnemyRegistry enemies, ShotArming arming, TowerHits hits,
                   AbilityBars abilityBars, BurstPassive passive) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.arming = arming;
        this.hits = hits;
        this.abilityBars = abilityBars;
        this.passive = passive;
    }

    /** Lets go of the bolts the board no longer draws. */
    void forgetOldBolts() {
        this.strikes.bolts.removeIf(bolt -> MomentMemory.forgets(bolt.tick(), this.clock.now()));
    }

    /** An Arc of {@code arc} starts from {@code at}, where the stone thrown with {@code stats} landed. */
    void startArc(Vec2 at, TowerStats stats, ArcSpec arc) {
        ArcRun run = new ArcRun(stats, arc);
        this.jumpOn(at, Optional.empty(), run);
    }

    /**
     * An Arc of {@code arc} starts from {@code struck}, which something else hit, thrown with {@code stats}: it jumps on
     * from there and counts that enemy as one it hit.
     */
    private void startArcOff(EnemyMob struck, TowerStats stats, ArcSpec arc) {
        ArcRun run = new ArcRun(stats, arc);
        run.counts(struck);
        this.jumpOn(struck.position(), Optional.of(struck), run);
    }

    /** Lands every jump whose pause ends now. */
    void landArrived(BurstSpec spec) {
        Arrivals.takeDue(this.strikes.hops, hop -> hop.hop().flight().landsAt(), this.clock.now())
                .forEach(hop -> this.landHop(hop, spec));
    }

    /**
     * Sends the Arc on from {@code from}, off {@code current}, to the nearest enemy it may strike, if it has a jump
     * left; one that may revisit stays on {@code current} when no other is near.
     */
    private void jumpOn(Vec2 from, Optional<EnemyMob> current, ArcRun run) {
        if (run.jumpsLeft() <= 0) {
            return;
        }
        List<EnemyMob> near = InRangeTargetQuery.everyone(from, ArcSpec.REACH_CELLS * this.site.cellPixels())
                .matching(this.enemies).stream()
                .filter(enemy -> current.stream().noneMatch(off -> off == enemy) && enemy.validTarget()
                        && (run.spec().revisits() || !run.struck(enemy)))
                .toList();
        Optional<EnemyMob> next = new NearestSelector(from.x(), from.y()).selectFrom(near)
                .or(() -> current.filter(stay -> run.spec().revisits() && stay.validTarget()));
        next.ifPresent(to -> this.strikes.hops.add(new PendingHop(new Hop(from, to,
                ShotFlight.lasting(this.clock.now(), HOP_TICKS)), run)));
    }

    /**
     * One jump of an Arc lands as magic, unable to crit unless the Arc can, and leaves the passive's stack, which goes
     * off at once on an enemy badly hurt; then the Arc jumps on.
     */
    private void landHop(PendingHop pending, BurstSpec spec) {
        Hop hop = pending.hop();
        EnemyMob target = hop.to();
        ArcRun run = pending.run();
        if (!target.validTarget()) {
            return;
        }
        TowerStats stats = run.stats();
        ArcSpec arc = run.spec();
        HitAdjustment adjustment = this.arming.adjustment(target, HitKind.ARC, stats);
        int amount = DamageUnits.ofPoints(arc.points() * adjustment.damageFactor());
        AttackProfile attack = adjustment.applyTo(stats.attack()).withCritChance(arc.critChance());
        attack = attack.withCritMultiplier(Math.max(attack.critMultiplier(), arc.critMultiplier()));
        Vec2 at = target.position();
        HitResult hit = this.hits.land(target, Damage.magic(amount), attack);
        run.spend(target);
        if (!hit.dodged()) {
            this.arming.report(target, HitKind.ARC, target.isDead());
            if (hit.critical()) {
                this.abilityBars.earn(arc.critRefund());
            }
            this.passive.tag(target, hit, spec);
            this.passive.struck(List.of(target), at, spec);
            this.strikes.bolts.add(Bolt.jump(hop.from(), target, this.clock.now(), hit.critical()));
            if (arc.spell() && spec.spellsMark()) {
                this.leaveJolted(target);
            }
        }
        this.jumpOn(at, Optional.of(target), run);
    }

    /** A Shockwave: every enemy in {@code inReach} takes a bolt of {@code points} from the tower; {@code marks} as a spell. */
    void shockwave(List<EnemyMob> inReach, float points, TowerStats stats, boolean marks) {
        Vec2 from = BurstFlight.centerOf(this.site);
        for (EnemyMob enemy : inReach) {
            this.marked(enemy, this.strike(enemy, from, DamageUnits.ofPoints(points), stats, BoltKind.SHOCKWAVE), marks);
        }
    }

    /**
     * A Thunderstrike: the healthiest enemy in {@code inReach} takes a bolt of {@code points} from above and is dazed
     * for {@code dazeSeconds}; {@code marks} as a spell. Tells whether it found one.
     */
    boolean thunderstrike(List<EnemyMob> inReach, float points, float dazeSeconds, TowerStats stats, boolean marks) {
        return THUNDERSTRIKE_AIM.selectFrom(inReach).map(enemy -> {
            Vec2 above = new Vec2(enemy.getX(), enemy.getY() - THUNDERSTRIKE_HEIGHT_CELLS * this.site.cellPixels());
            this.marked(enemy, this.strike(enemy, above, DamageUnits.ofPoints(points), stats, BoltKind.THUNDERSTRIKE),
                    marks);
            if (!enemy.isDead()) {
                this.hits.apply(enemy, sink -> Effect.dazed(Math.round(dazeSeconds * TickRate.TICKS_PER_SECOND), sink));
            }
            return true;
        }).orElse(false);
    }

    /**
     * A Storm Cloud's bolt from the cloud at {@code from}: {@code points} of magic onto {@code enemy}, which, as no other
     * spell's hit does, leaves the passive's stack and sets off one that is due; the tower's Arc, if it owns one,
     * starts from there. {@code marks} as a spell.
     */
    void cloudBolt(EnemyMob enemy, Vec2 from, float points, TowerStats stats, boolean marks, BurstSpec spec) {
        HitResult hit = this.strike(enemy, from, DamageUnits.ofPoints(points), stats, BoltKind.CLOUD);
        if (hit.dodged()) {
            return;
        }
        this.marked(enemy, hit, marks);
        this.passive.tag(enemy, hit, spec);
        this.passive.struck(List.of(enemy), enemy.position(), spec);
        if (spec.arc().owned()) {
            this.startArcOff(enemy, stats, spec.arc());
        }
    }

    /** A spell's lightning struck {@code enemy} with {@code hit}: one that landed leaves it Vulnerable. */
    private void marked(EnemyMob enemy, HitResult hit, boolean marks) {
        if (marks && !hit.dodged()) {
            this.leaveJolted(enemy);
        }
    }

    /** A cast's bolt: magic that never crits, and tags nothing. */
    private HitResult strike(EnemyMob enemy, Vec2 from, int amount, TowerStats stats, BoltKind kind) {
        HitResult hit = this.hits.land(enemy, Damage.magic(amount), stats.attack().withoutCrits());
        if (!hit.dodged()) {
            this.arming.report(enemy, HitKind.ARC, enemy.isDead());
        }
        Bolt bolt = Bolt.cast(from, enemy, this.clock.now(), kind);
        this.strikes.bolts.add(hit.dodged() ? bolt.missed() : bolt);
        return hit;
    }

    /** A spell's lightning leaves {@code enemy} Vulnerable for a while. */
    private void leaveJolted(EnemyMob enemy) {
        this.hits.apply(enemy, sink -> Effect.vulnerable(1,
                Math.round(SpellMarkMechanic.JOLT_SECONDS * TickRate.TICKS_PER_SECOND), sink));
    }

    /** The bolts that struck in the last few ticks: the Arc's jumps and the casts. */
    List<Bolt> recentBolts() {
        return List.copyOf(this.strikes.bolts);
    }

    /** A wave's end: no jump on its way and no bolt to draw. */
    void endFight() {
        this.strikes = new Strikes();
    }

    /** One Arc on its way: what it was thrown with, how many jumps it has left and whom it has hit. */
    private static final class ArcRun {

        private final TowerStats stats;
        private final ArcSpec spec;
        /** Membership only: who the Arc has hit. */
        private final Set<EnemyMob> struck = Collections.newSetFromMap(new IdentityHashMap<>());
        private int jumpsLeft;

        private ArcRun(TowerStats stats, ArcSpec spec) {
            this.stats = stats;
            this.spec = spec;
            this.jumpsLeft = spec.jumps();
        }

        TowerStats stats() {
            return this.stats;
        }

        ArcSpec spec() {
            return this.spec;
        }

        int jumpsLeft() {
            return this.jumpsLeft;
        }

        boolean struck(EnemyMob enemy) {
            return this.struck.contains(enemy);
        }

        void spend(EnemyMob hit) {
            this.struck.add(hit);
            this.jumpsLeft--;
        }

        /** Counts {@code hit} as struck, though no jump of this Arc struck it. */
        void counts(EnemyMob hit) {
            this.struck.add(hit);
        }
    }

    /** A jump of an Arc on its way, from where it is to the enemy it strikes. */
    private record Hop(Vec2 from, EnemyMob to, ShotFlight flight) {
    }

    private record PendingHop(Hop hop, ArcRun run) {
    }

    /** The jumps on their way and the bolts drawn; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class Strikes {
        private final List<PendingHop> hops = new ArrayList<>();
        private final List<Bolt> bolts = new ArrayList<>();
    }
}
