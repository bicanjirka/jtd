package td.tower.obelisk;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.BuffEmitter;
import td.tower.FireClock;
import td.tower.PrismMark;
import td.tower.ShotArming;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerFactory;
import td.tower.TowerHits;
import td.tower.TowerKind;
import td.tower.TowerParts;
import td.tower.TowerSheetContent;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TowerStats;
import td.tower.TowerVisitor;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.wave.WaveAnnouncer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;


/**
 * The Obelisk: a kill box. Every enemy in its field, hidden ones included, takes a little magic damage every tick and
 * the field's drag, whether or not a visible one is there to trigger it. Once its spec says so it builds Toll on those
 * inside: each stack deepens the drag and makes it take more damage from every source. Toll is the enemy's, so fields that overlap add to
 * the same stacks and the deeper drag holds. Its worth is how long it holds the enemies and how much harder every
 * tower hits them meanwhile.
 * <p>
 * What each owned node does lives in its data or in a {@link ObeliskMechanic}: the tower reads one spec from them every
 * tick.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class ObeliskTower implements TowerKind {

    public static final int PRICE = 15;
    /** Damage a second to every enemy in the field. */
    public static final float DAMAGE_POINTS = 8f;
    public static final float RANGE = 1.5f;


    private static final float BASE_DRAG = 0.1f;
    private static final float DRAG_PER_TOLL = 0.04f;
    private static final int TOLL_PACE_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    /** How long what the field holds an enemy to lasts once it leaves. */
    private static final int LINGER_TICKS = Math.round(TickRate.TICKS_PER_SECOND / 2f);
    /** The stone rings on this beat. */
    private static final int KNELL_EVERY_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    /** The shadow's rhythm is paid on a clock of periods this long, so attack speed quickens it. */
    private static final int SHADOW_PERIOD_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    /**
     * Every turn starts where the board's light, falling from the top left, casts a shadow, so no turn depends on the
     * one before it and a loaded game turns as a played-on one does.
     */
    private static final double SHADOW_START_RADIANS = Math.PI / 4;

    public static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, 0)
            .with(TowerStat.DRAG, BASE_DRAG).with(TowerStat.TOLL_PACE, TOLL_PACE_TICKS)
            .with(TowerStat.DRAG_PER_TOLL, DRAG_PER_TOLL);

    private final TowerSite site;
    private final EnemyRegistry enemies;
    private final WaveAnnouncer waves;
    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final TowerHits hits;
    private final OwnedMechanics<ObeliskMechanic> mechanics;
    private final ObeliskSheet sheet = new ObeliskSheet(TowerFactory.Type.OBELISK.displayName());
    private ObeliskFight fight = ObeliskFight.ready();
    // Built anew as each turn starts, so a wave's end leaves it where it stopped: the look draws it there.
    private SonarSweep shadow = SonarSweep.perRevolution(1, TickRate.TICKS_PER_SECOND);

    ObeliskTower(TowerSite site, TowerStatPublisher published, ShotArming arming, TowerHits hits, EnemyRegistry enemies,
                 WaveAnnouncer waves, OwnedMechanics<ObeliskMechanic> mechanics) {
        this.mechanics = mechanics;
        this.site = site;
        this.published = published;
        this.arming = arming;
        this.hits = hits;
        this.enemies = enemies;
        this.waves = waves;
    }

    /**
     * Its behaviour from {@code parts}, holding {@code mechanics}: it strikes at {@code enemies} and keeps time by the
     * waves {@code waves} sends.
     */
    public static ObeliskTower of(TowerParts parts, OwnedMechanics<ObeliskMechanic> mechanics, EnemyRegistry enemies,
                                  WaveAnnouncer waves) {
        return new ObeliskTower(parts.site(), parts.published(), parts.arming(), parts.hits(), enemies, waves,
                mechanics);
    }

    @Override
    public OwnedMechanics<ObeliskMechanic> ownedMechanics() {
        return this.mechanics;
    }

    @Override
    public TowerSheetContent sheet() {
        return this.sheet;
    }

    @Override
    public BuffEmitter emitter() {
        return BuffEmitter.none();
    }

    @Override
    public Optional<PrismMark> prismMark() {
        return Optional.of(PrismMark.TOLL);
    }

    @Override
    public boolean isPassive() {
        return false;
    }

    @Override
    public String displayName() {
        return TowerFactory.Type.OBELISK.displayName();
    }

    /** The field and the shadow, as the mechanics in {@code owned} make them. */
    private ObeliskSpec spec(List<ObeliskMechanic> owned) {
        ObeliskSpec spec = ObeliskSpec.from(this.site.viewpoint(this.published.stats().rangeReal()));
        for (ObeliskMechanic mechanic : owned) {
            spec = mechanic.refineSpec(spec);
        }
        return spec;
    }

    @Override
    public void settle(int gameTime) {
        this.fight.strikes.forgetOld(gameTime);
    }

    @Override
    public void standFrozen(int gameTime) {
        this.fight.visits.clear();
        this.fight.fullTollInside = false;
        this.fight.pastPlainTollInside = false;
    }

    @Override
    public void act(int gameTime) {
        ObeliskSpec spec = this.spec(this.mechanics.all());
        List<EnemyMob> inside = spec.reach().matching(this.enemies);
        this.fight.visits.keySet().retainAll(inside);
        int due = inside.isEmpty() ? 0 : this.fight.clock.shotsDue();
        int pace = Math.max(1, Math.round(this.published.stats().value(TowerStat.TOLL_PACE)));
        List<TowerStats> shots = this.fight.shots;
        shots.clear();
        for (int shot = 0; shot < due; shot++) {
            shots.add(this.arming.beginShot());
        }
        boolean full = false;
        boolean past = false;
        for (EnemyMob enemy : inside) {
            int ticksInside = this.fight.visits.merge(enemy, 1, Integer::sum);
            if (spec.tollCap() > 0) {
                enemy.holdStacks(EffectKind.TOLL, pace, spec.tollCap());
            }
            this.holdInside(enemy, spec, ticksInside);
            full |= enemy.effectStacks(EffectKind.TOLL) >= ObeliskSpec.TOLL_CAP;
            past |= enemy.effectStacks(EffectKind.TOLL) > ObeliskSpec.TOLL_CAP;
            this.fieldHits(enemy, shots);
        }
        this.fight.fullTollInside = full;
        this.fight.pastPlainTollInside = past && spec.tollCap() > ObeliskSpec.TOLL_CAP;
        for (int hit = 0; hit < due; hit++) {
            this.fight.clock.spend();
        }
        this.fight.clock.advance(this.published.stats().attackRate());
        if (full && spec.knell() > 0f && this.waves.tickOfWave(gameTime) % KNELL_EVERY_TICKS == 0) {
            this.knell(spec, inside, gameTime);
        }
        this.castShadow(spec.sundial(), inside, gameTime);
    }

    /**
     * This tick's shots on {@code enemy}, each with the stats it began with: a charge one shot spent is not the next
     * shot's. Shots that began alike fold their hit bonuses once, before the first of them lands.
     */
    private void fieldHits(EnemyMob enemy, List<TowerStats> shots) {
        HitAdjustment adjustment = HitAdjustment.none();
        for (int hit = 0; hit < shots.size() && !enemy.isDead(); hit++) {
            TowerStats shot = shots.get(hit);
            if (hit == 0 || shot != shots.get(hit - 1)) {
                adjustment = this.arming.adjustment(enemy, HitKind.FIELD, shot);
            }
            int perTick = Math.round(shot.damage() / TickRate.TICKS_PER_SECOND * adjustment.damageFactor());
            this.hits.deal(enemy, Damage.magic(perTick), shot.attack().asPeriodic());
        }
    }

    /**
     * What holds while an enemy is inside: the drag Toll deepens, Hush's Silence, and Gravity's Daze once it has stood
     * a beat inside this visit. Each lasts a moment, refreshed every tick it stays.
     */
    private void holdInside(EnemyMob enemy, ObeliskSpec spec, int ticksInside) {
        float drag = Math.min(spec.dragCap(),
                this.published.stats().value(TowerStat.DRAG)
                        + this.published.stats().value(TowerStat.DRAG_PER_TOLL) * enemy.effectStacks(EffectKind.TOLL));
        this.hits.apply(enemy, sink -> Effect.dragged(drag, LINGER_TICKS, sink));
        if (spec.silences()) {
            this.hits.apply(enemy, sink -> Effect.silenced(LINGER_TICKS, sink));
        }
        GravitySpec gravity = spec.gravity();
        if (gravity.isActive() && ticksInside == gravity.afterTicks()) {
            this.hits.apply(enemy, sink -> Effect.dazed(gravity.dazeTicks(), sink));
        }
    }

    /** One ring of the stone: every enemy in the field takes its hit. */
    private void knell(ObeliskSpec spec, List<EnemyMob> inside, int gameTime) {
        TowerStats shot = this.published.stats();
        Damage ring = Damage.magic(DamageUnits.ofPoints(spec.knell()));
        for (EnemyMob enemy : inside) {
            HitAdjustment adjustment = this.arming.adjustment(enemy, HitKind.FIELD, shot);
            this.hits.deal(enemy, ring.scaledBy(adjustment.damageFactor()), shot.attack());
            this.arming.report(enemy, HitKind.FIELD, enemy.isDead());
        }
        this.fight.lastKnell = OptionalInt.of(gameTime);
    }

    /**
     * The Sundial: its rhythm counts on whatever is in reach, and a turn starts once it is due and an enemy is within
     * the shadow's reach, so the first comes at once when one walks in. While it turns, every visible enemy whose
     * bearing it swept this tick takes an aimed hit and a stack of Toll, and the hit is kept for the board to draw.
     */
    private void castShadow(SundialSpec sundial, List<EnemyMob> inside, int gameTime) {
        if (!sundial.isActive()) {
            this.fight.shadowLeft = 0;
            return;
        }
        float reach = sundial.reachCells() * this.site.cellPixels();
        List<EnemyMob> within = InRangeTargetQuery.visible(this.site.centerX(), this.site.centerY(), reach)
                .matching(this.enemies);
        if (this.fight.shadowLeft == 0 && this.fight.shadowClock.isReady() && !within.isEmpty()) {
            this.fight.shadowClock.spend((double) sundial.periodTicks() / SHADOW_PERIOD_TICKS);
            this.shadow = SonarSweep.perRevolution((double) sundial.turnTicks() / TickRate.TICKS_PER_SECOND,
                    TickRate.TICKS_PER_SECOND).startingAt(SHADOW_START_RADIANS);
            this.fight.shadowLeft = sundial.turnTicks();
        }
        this.fight.shadowClock.advance(this.published.stats().attackRate());
        if (this.fight.shadowLeft == 0) {
            return;
        }
        this.shadow.advance();
        this.fight.shadowLeft--;
        TowerStats shot = this.published.stats();
        AttackProfile aimed = sundial.shadow() ? shot.attack().asShadow().asAimed() : shot.attack().asAimed();
        for (EnemyMob enemy : within) {
            if (!this.shadow.sweptThisTick(this.site.bearingTo(enemy))) {
                continue;
            }
            float factor = inside.contains(enemy) ? sundial.inFieldFactor() : 1f;
            HitAdjustment adjustment = this.arming.adjustment(enemy, HitKind.BEAM, shot);
            Damage hit = Damage.magic(DamageUnits.ofPoints(sundial.damagePoints() * factor))
                    .scaledBy(adjustment.damageFactor());
            if (this.hits.land(enemy, hit, aimed).dodged()) {
                continue;
            }
            this.fight.strikes.struck(enemy.position(), factor, gameTime);
            if (enemy.effectStacks(EffectKind.TOLL) < ObeliskSpec.TOLL_CAP) {
                this.hits.apply(enemy, _ -> Effect.toll(1));
            }
            this.arming.report(enemy, HitKind.BEAM, enemy.isDead());
        }
    }

    @Override
    public void endFight() {
        this.fight = ObeliskFight.ready();
    }

    /** Whether an enemy at full Toll stood in the field at the last tick. */
    public boolean holdsFullToll() {
        return this.fight.fullTollInside;
    }

    /**
     * Whether an enemy stood in the field at the last tick holding more Toll than a plain field builds, while this field
     * builds past it: what another field gave it does not count.
     */
    public boolean holdsPastPlainToll() {
        return this.fight.pastPlainTollInside;
    }

    /** Where the shadow struck a moment ago. */
    public ShadowStrikes shadowStrikes() {
        return this.fight.strikes;
    }

    /** How many ticks ago the stone last rang; a large number before the first. */
    public int ticksSinceKnell(int gameTime) {
        return this.fight.lastKnell.stream().map(rang -> gameTime - rang).findFirst().orElse(Integer.MAX_VALUE);
    }

    /** Whether the shadow is turning now. */
    public boolean isCastingShadow() {
        return this.fight.shadowLeft > 0;
    }

    /** The shadow's heading between the last two ticks, in radians. */
    public double shadowRadians(double interpolationAlpha) {
        return this.shadow.radiansAt(interpolationAlpha);
    }

    /** How far the shadow reaches, in board pixels; 0 without the Sundial. */
    public float shadowReach() {
        return this.spec(this.mechanics.all()).sundial().reachCells() * this.site.cellPixels();
    }

    /** What share of the shadow's turn is still to come; 0 while it is not turning. */
    public float shadowShareLeft() {
        int turn = this.spec(this.mechanics.all()).sundial().turnTicks();
        return turn == 0 ? 0f : (float) this.fight.shadowLeft / turn;
    }

    /** Whether its field Silences what stands inside. */
    public boolean silences() {
        return this.spec(this.mechanics.all()).silences();
    }

    /** Which stone the identity pick made it. */
    public StoneLook stoneLook() {
        return this.spec(this.mechanics.all()).look();
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitObeliskTower(tower, this);
    }

    /** What a fight changes, as {@link #ready()} builds it; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class ObeliskFight {
        /** How many ticks each enemy inside has stood in the field this visit, in the order they came in. */
        private final Map<EnemyMob, Integer> visits = new LinkedHashMap<>();
        private final FireClock clock = new FireClock(0);
        /** The stats each of this tick's shots began with; refilled every tick, so a tick allocates nothing for it. */
        private final List<TowerStats> shots = new ArrayList<>();
        private final FireClock shadowClock = new FireClock(SHADOW_PERIOD_TICKS - 1);
        private int shadowLeft;
        private final ShadowStrikes strikes = new ShadowStrikes();
        private boolean fullTollInside;
        private boolean pastPlainTollInside;
        private OptionalInt lastKnell = OptionalInt.empty();

        static ObeliskFight ready() {
            return new ObeliskFight();
        }
    }
}
