package td.tower.mortar;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HitResult;
import td.path.Vec2;
import td.tower.MomentMemory;
import td.tower.ShotArming;
import td.tower.TowerHits;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;
import td.zone.Zone;
import td.zone.ZoneEffects;
import td.zone.ZoneOwner;
import td.zone.ZoneRoster;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Where a Mortar's shell lands: a hit on everyone within its edge, the core in full, with Crack, a carried payload's
 * share and a Heavy's pick; a Nuke's flash; the ground its kind leaves; and the mark the board draws of the blast. The
 * flares it keeps burning are fight state, which {@link #endFight()} replaces whole; the marks outlast a wave's end.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MortarImpact {

    private final EnemyRegistry enemies;
    private final ShotArming arming;
    private final TowerHits hits;
    private final ZoneRoster zones;
    private final MortarShells shells;
    private final MortarRules rules;
    private final ZoneOwner zoneOwner = new ZoneOwner() {
        @Override
        public void applyEffect(EnemyMob target, Function<DamageSink, Effect> effect) {
            MortarImpact.this.hits.apply(target, effect);
        }

        @Override
        public void dealPeriodicDamage(EnemyMob target, Damage damage) {
            MortarImpact.this.hits.dealPeriodic(target, damage);
        }
    };
    private final List<BlastMark> blastMarks = new ArrayList<>();
    private List<Zone> flares = new ArrayList<>();

    MortarImpact(EnemyRegistry enemies, ShotArming arming, TowerHits hits, ZoneRoster zones, MortarShells shells,
                 MortarRules rules) {
        this.enemies = enemies;
        this.arming = arming;
        this.hits = hits;
        this.zones = zones;
        this.shells = shells;
        this.rules = rules;
    }

    /** Lets go of the blasts the board no longer draws at {@code gameTime}. */
    void forget(int gameTime) {
        this.blastMarks.removeIf(mark -> MomentMemory.forgets(mark.startedAtTick(), gameTime));
    }

    /**
     * A shell lands at {@code x, y} with the stats it was fired with: everything within its edge takes a hit, the core
     * at full damage, and carries Crack, and a Heavy's pick; it leaves its kind's ground.
     */
    void land(double x, double y, FiredShell shell, int gameTime) {
        MortarSpec spec = this.rules.now();
        ShellKind kind = shell.kind();
        TowerStats stats = shell.stats();
        MortarShells.BlastRadii blast = this.shells.blastOf(shell, spec);
        int damage = kind.damage(stats.damage(), stats.value(TowerStat.NORMAL_DAMAGE),
                stats.value(TowerStat.HEAVY_DAMAGE));
        float core2 = blast.core() * blast.core();
        for (EnemyMob enemy : InRangeTargetQuery.everyone(x, y, blast.edge())
                .matching(this.enemies)) {
            double dx = enemy.getX() - x;
            double dy = enemy.getY() - y;
            boolean inCore = dx * dx + dy * dy <= core2;
            HitAdjustment adjustment = this.arming.adjustment(enemy, HitKind.BLAST, 0f, stats);
            int amount = Math.round(damage * (inCore ? 1f : blast.edgeShare()) * adjustment.damageFactor());
            HitResult hit = this.hits.land(enemy, Damage.of(kind.damageType(), amount), adjustment.applyTo(stats.attack()));
            if (hit.dodged()) {
                continue;
            }
            this.arming.report(enemy, HitKind.BLAST, hit.critical(), enemy.isDead());
            this.crack(enemy, spec);
            this.carryPayload(enemy, shell, spec);
            if (kind == ShellKind.HEAVY) {
                this.rideHeavy(enemy, spec.heavy(), inCore, stats, hit.credited());
            }
        }
        if (kind.irradiatesTheBoard()) {
            this.irradiateTheBoard();
        }
        this.blastMarks.add(BlastMark.of(new Vec2(x, y), blast.core(), blast.edge(), gameTime, shell.blastLook())
                .withRider(kind == ShellKind.HEAVY ? spec.heavy() : HeavyRider.NONE));
        this.leaveGround(x, y, shell, blast, spec);
    }

    /** A Nuke's flash: every enemy on the board, hidden or not, takes a dose of Radiation. */
    private void irradiateTheBoard() {
        for (EnemyMob enemy : this.enemies.getEnemies()) {
            if (enemy.validTarget()) {
                this.hits.apply(enemy, sink -> Effect.irradiated(ShellKind.RADIATION_POINTS_PER_SECOND,
                        ShellKind.RADIATION_HALF_LIFE_TICKS, sink));
            }
        }
    }

    /** A Normal that carries a payload puts a share of a pulse of that payload's ground on what its blast reaches. */
    private void carryPayload(EnemyMob enemy, FiredShell shell, MortarSpec spec) {
        shell.carried().flatMap(ShellKind::ground).ifPresent(ground -> ZoneEffects.touch(ground.kind(),
                MortarShells.carriedShare(ground, spec), this.zoneOwner, enemy));
    }

    private void crack(EnemyMob enemy, MortarSpec spec) {
        if (spec.crackStacks() == 0) {
            return;
        }
        this.hits.apply(enemy, sink -> Effect.cracked(spec.crackStacks(), EffectKind.CRACKED_TICKS, sink));
    }

    /**
     * What a Heavy's pick puts on an enemy its blast reached: a Daze by zone, or a Bleed from {@code dealt}, what the
     * blast did to it after its defences.
     */
    private void rideHeavy(EnemyMob enemy, HeavyRider rider, boolean inCore, TowerStats stats, int dealt) {
        switch (rider) {
            case NONE -> {
            }
            case CONCUSSION -> {
                int ticks = inCore ? ConcussionMechanic.CORE_DAZE_TICKS : ConcussionMechanic.EDGE_DAZE_TICKS;
                this.hits.apply(enemy, sink -> Effect.dazed(ticks, sink));
            }
            case SHRAPNEL -> {
                AttackProfile bleed = stats.attack().pastArmorAndPlating().asPeriodic();
                this.hits.apply(enemy, _ -> Effect.bleeding(ShrapnelMechanic.bleedPerCell(dealt), Effect.BLEED_TICKS,
                        bled -> this.hits.deal(enemy, bled, bleed)));
            }
        }
    }

    /** The ground a shell's kind leaves where it lands; only the newest flares keep burning. */
    private void leaveGround(double x, double y, FiredShell shell, MortarShells.BlastRadii blast, MortarSpec spec) {
        ShellKind kind = shell.kind();
        kind.ground().ifPresent(ground -> {
            Zone zone = new Zone(ground.kind(), x, y, this.shells.groundRadius(kind, ground, blast, spec),
                    MortarShells.groundLifetime(kind, ground, spec), ground.pulse(), this.zoneOwner);
            this.zones.add(zone);
            if (kind == ShellKind.FLARE) {
                this.keepNewestFlares(zone);
            }
        });
    }

    private void keepNewestFlares(Zone flare) {
        this.flares.removeIf(old -> !old.isBurning());
        this.flares.add(flare);
        while (this.flares.size() > FlareMechanic.FLARES_KEPT) {
            this.flares.removeFirst().putOut();
        }
    }

    /** Blasts that went off in the last few ticks, for the detonation the board draws. */
    List<BlastMark> blastMarks() {
        return List.copyOf(this.blastMarks);
    }

    /** A wave's end: it keeps no flare of the wave before. */
    void endFight() {
        this.flares = new ArrayList<>();
    }
}
