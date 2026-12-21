package td.tower.mortar;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.HitResult;
import td.path.Vec2;
import td.tower.AbilityBars;
import td.tower.Arrivals;
import td.tower.MomentMemory;
import td.tower.ShotArming;
import td.tower.TowerHits;
import td.tower.TowerStats;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;
import td.zone.Zone;
import td.zone.ZoneEffects;
import td.zone.ZoneRoster;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a Mortar's shell lands: a hit on everyone within its edge, the core in full, with Crack, a carried payload's
 * share and a Heavy's pick; a Nuke's flash; the ground its kind leaves; the aftershock that follows; the call a Flare
 * makes; and the mark the board draws of each blast. The flares it keeps burning, the aftershocks to come and the calls
 * not yet made are fight state, which {@link #endFight()} replaces whole; the marks outlast a wave's end.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MortarImpact {

    private final EnemyRegistry enemies;
    private final ShotArming arming;
    private final TowerHits hits;
    private final ZoneRoster zones;
    private final MortarShells shells;
    private final MortarRules rules;
    private final AbilityBars bars;
    private final List<BlastMark> blastMarks = new ArrayList<>();
    private List<Zone> flares = new ArrayList<>();
    private List<Aftershock> aftershocks = new ArrayList<>();
    private List<FlareCall> calls = new ArrayList<>();

    MortarImpact(EnemyRegistry enemies, ShotArming arming, TowerHits hits, ZoneRoster zones, MortarShells shells,
                 MortarRules rules, AbilityBars bars) {
        this.enemies = enemies;
        this.arming = arming;
        this.hits = hits;
        this.zones = zones;
        this.shells = shells;
        this.rules = rules;
        this.bars = bars;
    }

    /** Lands each aftershock due by {@code gameTime}, and lets go of the blasts the board no longer draws then. */
    void settle(int gameTime) {
        for (Aftershock shock : Arrivals.takeDue(this.aftershocks, Aftershock::landsAt, gameTime)) {
            this.shake(shock, gameTime);
        }
        this.blastMarks.removeIf(mark -> MomentMemory.forgets(mark.startedAtTick(), gameTime));
    }

    /**
     * A shell lands at {@code x, y} with the stats it was fired with: everything within its edge takes a hit, the core
     * at full damage, and carries Crack, and a Heavy's pick; it leaves its kind's ground, the aftershock to come, and a
     * Flare's call. One that hurt an enemy charges an Air Strike, if it may.
     */
    void land(double x, double y, FiredShell shell, int gameTime) {
        MortarSpec spec = this.rules.now();
        ShellKind kind = shell.kind();
        TowerStats stats = shell.stats();
        Vec2 at = new Vec2(x, y);
        MortarShells.BlastRadii blast = this.shells.blastOf(shell);
        int caught = this.burst(at, shell, blast, 1f, (enemy, inCore, hit) -> {
            this.arming.report(enemy, HitKind.BLAST, enemy.isDead());
            this.crack(enemy, spec);
            this.carryPayload(enemy, shell, spec);
            if (kind == ShellKind.HEAVY) {
                this.rideHeavy(enemy, spec.heavy(), inCore, stats, hit.credited());
            }
        });
        if (caught > 0 && shell.charges()) {
            this.bars.earn(AirStrikeMechanic.SHELL_UNITS);
        }
        if (kind.irradiatesTheBoard()) {
            this.irradiateTheBoard();
        }
        BlastMark mark = BlastMark.of(at, blast.core(), blast.edge(), gameTime, shell.blastLook())
                .withRider(kind == ShellKind.HEAVY ? spec.heavy() : HeavyRider.NONE);
        this.leaveGround(x, y, shell, blast, spec);
        LandingSpec landing = spec.landing();
        if (kind.shakesTheGround() && landing.shakesAfter()) {
            BlastMark.Tremor tremor = new BlastMark.Tremor(gameTime, gameTime + landing.aftershockTicks());
            this.aftershocks.add(new Aftershock(at, shell, landing.aftershockShare(), tremor));
            mark = mark.inTremor(tremor);
        }
        this.blastMarks.add(mark);
        if (shell.calls() && kind.callsFire() && landing.calledShells() > 0) {
            this.calls.add(new FlareCall(at, shell.source().answer()));
        }
    }

    /**
     * Everything within {@code blast}'s edge around {@code at} takes {@code share} of {@code shell}'s hit, the core in
     * full and the edge its share of that; {@code then} follows each hit that was not dodged. How many it hurt.
     */
    private int burst(Vec2 at, FiredShell shell, MortarShells.BlastRadii blast, float share, AfterHit then) {
        ShellKind kind = shell.kind();
        TowerStats stats = shell.stats();
        float damage = kind.damage(stats) * share;
        float core2 = blast.core() * blast.core();
        long credited = 0L;
        int caught = 0;
        for (EnemyMob enemy : InRangeTargetQuery.everyone(at.x(), at.y(), blast.edge())
                .matching(this.enemies)) {
            double dx = enemy.getX() - at.x();
            double dy = enemy.getY() - at.y();
            boolean inCore = dx * dx + dy * dy <= core2;
            HitAdjustment adjustment = this.arming.adjustment(enemy, HitKind.BLAST, stats);
            int amount = Math.round(damage * (inCore ? 1f : blast.edgeShare()) * adjustment.damageFactor());
            HitResult hit = this.hits.land(enemy, Damage.of(kind.damageType(), amount), adjustment.applyTo(stats.attack()));
            credited += hit.credited();
            caught += hit.credited() > 0 ? 1 : 0;
            if (!hit.dodged()) {
                then.follow(enemy, inCore, hit);
            }
        }
        this.hits.noteBlast(credited, caught);
        return caught;
    }

    /** The ground bursts again where a shell landed: damage only, no Crack, rider, ground or call. */
    private void shake(Aftershock shock, int gameTime) {
        MortarShells.BlastRadii blast = this.shells.blastOf(shock.shell());
        this.burst(shock.at(), shock.shell(), blast, shock.share(), (_, _, _) -> {
        });
        this.blastMarks.add(BlastMark.of(shock.at(), blast.core(), blast.edge(), gameTime, shock.shell().kind().look())
                .inTremor(shock.tremor()));
    }

    /** The Flares that landed and called shells since it last took them, oldest first. */
    List<FlareCall> takeCalls() {
        if (this.calls.isEmpty()) {
            return List.of();
        }
        List<FlareCall> taken = List.copyOf(this.calls);
        this.calls.clear();
        return taken;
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
                MortarShells.carriedShare(ground, spec), this.hits.zoneOwner(), enemy));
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
            Zone zone = new Zone(ground.kind(), x, y, this.shells.groundRadius(ground, blast),
                    MortarShells.groundLifetime(kind, ground, spec), ground.pulse(), this.hits.zoneOwner());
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

    /** A wave's end: it keeps no flare, aftershock or call of the wave before. */
    void endFight() {
        this.flares = new ArrayList<>();
        this.aftershocks = new ArrayList<>();
        this.calls = new ArrayList<>();
    }

    /** A Flare's call: where it landed, and the source of the shells it calls. */
    record FlareCall(Vec2 at, FiredShell.Source answer) {
    }

    /** What follows a blast's hit on an enemy that did not dodge it. */
    @FunctionalInterface
    private interface AfterHit {
        void follow(EnemyMob enemy, boolean inCore, HitResult hit);
    }

    /** The ground bursting again {@code share} of {@code shell}'s hit at {@code at}, as {@code tremor} says when. */
    private record Aftershock(Vec2 at, FiredShell shell, float share, BlastMark.Tremor tremor) {

        int landsAt() {
            return this.tremor.burstsAtTick();
        }
    }
}
