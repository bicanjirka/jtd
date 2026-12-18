package td.tower.obelisk;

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
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.wave.WaveAnnouncer;

import java.util.ArrayList;
import java.util.List;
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
    private static final int TOLL_PACE_TICKS = Math.round(2 * TickRate.TICKS_PER_SECOND);

    public static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, 0)
            .with(TowerStat.DRAG, BASE_DRAG).with(TowerStat.TOLL_PACE, TOLL_PACE_TICKS)
            .with(TowerStat.DRAG_PER_TOLL, DRAG_PER_TOLL);

    private final TowerSite site;
    private final EnemyRegistry enemies;
    private final WaveAnnouncer waves;
    private final StoneSky sky;
    private final TowerStatPublisher published;
    private final ShotArming arming;
    private final TowerHits hits;
    private final OwnedMechanics<ObeliskMechanic> mechanics;
    private final ObeliskSheet sheet = new ObeliskSheet();
    private ObeliskFight fight = ObeliskFight.ready();
    private KeptSpec kept;

    ObeliskTower(TowerSite site, TowerStatPublisher published, ShotArming arming, TowerHits hits, EnemyRegistry enemies,
                 WaveAnnouncer waves, StoneSky sky, OwnedMechanics<ObeliskMechanic> mechanics) {
        this.mechanics = mechanics;
        this.site = site;
        this.published = published;
        this.arming = arming;
        this.hits = hits;
        this.enemies = enemies;
        this.waves = waves;
        this.sky = sky;
        this.kept = this.made(mechanics.all(), published.stats().rangeReal());
    }

    /**
     * Its behaviour from {@code parts}, holding {@code mechanics}: it strikes at {@code enemies}, keeps time by the
     * waves {@code waves} sends and shares {@code sky} with every other stone.
     */
    public static ObeliskTower of(TowerParts parts, OwnedMechanics<ObeliskMechanic> mechanics, EnemyRegistry enemies,
                                  WaveAnnouncer waves, StoneSky sky) {
        return new ObeliskTower(parts.site(), parts.published(), parts.arming(), parts.hits(), enemies, waves, sky,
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
    public boolean aimsSingleShots() {
        return false;
    }

    @Override
    public boolean isPassive() {
        return false;
    }

    @Override
    public String displayName() {
        return TowerFactory.Type.OBELISK.displayName();
    }

    /**
     * The field and the shadow, as the mechanics in {@code owned} make them. Every tick and every frame asks for it, so
     * it is made again only when what it is made from changes.
     */
    private ObeliskSpec spec(List<ObeliskMechanic> owned) {
        float range = this.published.stats().rangeReal();
        KeptSpec kept = this.kept;
        if (!kept.madeFrom(owned, range)) {
            kept = this.made(owned, range);
            this.kept = kept;
        }
        return kept.spec();
    }

    private KeptSpec made(List<ObeliskMechanic> owned, float range) {
        ObeliskSpec spec = ObeliskSpec.from(this.site.viewpoint(range));
        for (ObeliskMechanic mechanic : owned) {
            spec = mechanic.refineSpec(spec);
        }
        return new KeptSpec(owned, range, spec);
    }

    @Override
    public void settle(int gameTime) {
        this.fight.strikes.forgetOld(gameTime);
    }

    @Override
    public void standFrozen(int gameTime) {
        this.fight.fullTollInside = false;
        this.fight.pastPlainTollInside = false;
    }

    @Override
    public void act(int gameTime) {
        ObeliskSpec spec = this.spec(this.mechanics.all());
        if (spec.bearsRune()) {
            this.sky.look(this.enemies, gameTime);
        }
        List<EnemyMob> inside = spec.reach().matching(this.enemies);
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
            if (spec.tollCap() > 0) {
                enemy.holdStacks(EffectKind.TOLL, pace, spec.tollCap(), spec.fadeTicks());
            }
            this.holdInside(enemy, spec);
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
        int tick = this.waves.tickOfWave(gameTime);
        List<EnemyMob> under = this.underShadow(spec.sundial());
        this.castShadow(spec, under, tick, gameTime);
        if (spec.bearsRune()) {
            this.strikeRunes(spec, inside, under, tick, gameTime);
        }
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
     * What holds while an enemy is inside: the drag Toll deepens, as long after it leaves as the stone says, and Hush's
     * Silence. Each is refreshed every tick it stays.
     */
    private void holdInside(EnemyMob enemy, ObeliskSpec spec) {
        float drag = Math.min(ObeliskSpec.DRAG_CAP,
                this.published.stats().value(TowerStat.DRAG)
                        + this.published.stats().value(TowerStat.DRAG_PER_TOLL) * enemy.effectStacks(EffectKind.TOLL));
        this.hits.apply(enemy, sink -> Effect.dragged(drag, spec.dragLingerTicks(), sink));
        if (spec.silences()) {
            this.hits.apply(enemy, sink -> Effect.silenced(ObeliskSpec.LINGER_TICKS, sink));
        }
    }

    /**
     * Everyone the shadow reaches, hidden ones included; nobody without the Sundial. Refilled every tick, so a tick
     * allocates nothing for it.
     */
    private List<EnemyMob> underShadow(SundialSpec sundial) {
        List<EnemyMob> under = this.fight.under;
        under.clear();
        if (sundial.isActive()) {
            float reach = sundial.reachCells() * this.site.cellPixels();
            float reach2 = reach * reach;
            double x = this.site.centerX();
            double y = this.site.centerY();
            for (EnemyMob enemy : this.enemies.getEnemies()) {
                double dx = enemy.getX() - x;
                double dy = enemy.getY() - y;
                if (dx * dx + dy * dy < reach2 && enemy.validTarget()) {
                    under.add(enemy);
                }
            }
        }
        return under;
    }

    /**
     * The Sundial: the shadow turns by the {@link SunClock}, whatever the stone's attack speed, and every enemy in
     * {@code under} whose bearing it swept this tick takes a hit no agility dodges and is kept for the board to draw.
     * The sun gives each enemy one Toll a day, whichever stone's shadow passes it first; at the Toll the shadow builds
     * to, the Toll still reaches it and counts, but adds no stack.
     */
    private void castShadow(ObeliskSpec spec, List<EnemyMob> under, int tick, int gameTime) {
        int dayBegan = gameTime - (tick - SunClock.dayOf(tick) * SunClock.DAY_TICKS);
        TowerStats shot = this.published.stats();
        double stepStart = SunClock.stepStart(tick);
        for (EnemyMob enemy : under) {
            if (!SunClock.sweptFrom(stepStart, this.site.bearingTo(enemy))) {
                continue;
            }
            HitAdjustment adjustment = this.arming.adjustment(enemy, HitKind.BEAM, shot);
            Damage hit = Damage.magic(DamageUnits.ofPoints(spec.sundial().damagePoints()))
                    .scaledBy(adjustment.damageFactor());
            if (this.hits.land(enemy, hit, shot.attack().asShadow()).dodged()) {
                continue;
            }
            this.fight.strikes.struck(enemy.position(), gameTime);
            if (this.sky.takeSunToll(enemy, dayBegan)) {
                this.toll(enemy, spec);
            }
            this.arming.report(enemy, HitKind.BEAM, enemy.isDead());
        }
    }

    /** One stack of Toll from the sun, up to the Toll the shadow builds; past it the Toll is counted all the same. */
    private void toll(EnemyMob enemy, ObeliskSpec spec) {
        if (enemy.effectStacks(EffectKind.TOLL) < spec.sunTollCap()) {
            this.hits.apply(enemy, _ -> Effect.toll(1).withFadeTicks(spec.fadeTicks()));
        } else {
            enemy.raiseTally(EffectKind.TOLL, 1);
        }
    }

    /**
     * The rune: every enemy in the field or in the shadow's reach takes the strikes its Toll has made due, which the
     * sky lets each rune answer once; and at noon a knelling stone strikes everyone in its field besides, each rune once
     * as well.
     */
    private void strikeRunes(ObeliskSpec spec, List<EnemyMob> inside, List<EnemyMob> under, int tick, int gameTime) {
        if (this.sky.anyStrikeDue()) {
            for (EnemyMob enemy : inside) {
                this.strikeDue(enemy, spec);
            }
            for (EnemyMob enemy : under) {
                this.strikeDue(enemy, spec);
            }
        }
        if (spec.knells() && SunClock.isNoon(tick) && !inside.isEmpty()) {
            for (EnemyMob enemy : inside) {
                if (this.sky.takeKnell(enemy, spec.rune(), gameTime)) {
                    this.strike(enemy, spec.strike());
                }
            }
            this.fight.lastKnell = OptionalInt.of(gameTime);
        }
    }

    private void strikeDue(EnemyMob enemy, ObeliskSpec spec) {
        for (int owed = this.sky.strikesFor(enemy, spec.rune()); owed > 0 && !enemy.isDead(); owed--) {
            this.strike(enemy, spec.strike());
        }
    }

    /** One strike of the rune on {@code enemy}: what it puts on, then its Shadow damage. It takes no Toll away. */
    private void strike(EnemyMob enemy, RuneStrike strike) {
        if (strike.dazeTicks() > 0) {
            this.hits.apply(enemy, sink -> Effect.dazed(strike.dazeTicks(), sink));
        }
        if (strike.agesTicks() > 0) {
            this.hits.apply(enemy, sink -> Effect.aged(strike.agesTicks(), sink));
        }
        if (strike.crackStacks() > 0) {
            this.hits.apply(enemy, sink -> Effect.cracked(strike.crackStacks(), strike.crackTicks(), sink));
            this.hits.apply(enemy, sink -> Effect.shares(EffectKind.SINGED, strike.crackStacks(), strike.crackTicks(),
                    sink));
        }
        if (strike.shadowPoints() > 0f) {
            TowerStats shot = this.published.stats();
            HitAdjustment adjustment = this.arming.adjustment(enemy, HitKind.FIELD, shot);
            Damage hit = Damage.magic(DamageUnits.ofPoints(strike.shadowPoints())).scaledBy(adjustment.damageFactor());
            if (!this.hits.land(enemy, hit, shot.attack().asShadow()).dodged()) {
                this.arming.report(enemy, HitKind.FIELD, enemy.isDead());
            }
        }
    }

    @Override
    public void endFight() {
        this.fight = ObeliskFight.ready();
    }

    /** Whether an enemy at full Toll stood in the field at the last tick, which lights the stone. */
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

    /** How many ticks ago the stone last rang its knell; a large number before the first. */
    public int ticksSinceKnell(int gameTime) {
        return this.fight.lastKnell.stream().map(rang -> gameTime - rang).findFirst().orElse(Integer.MAX_VALUE);
    }

    /** Whether it casts a turning shadow: whether it has the Sundial. */
    public boolean castsShadow() {
        return this.spec(this.mechanics.all()).sundial().isActive();
    }

    /**
     * The shadow's heading {@code interpolationAlpha} of the way from the tick before {@code gameTime} to it, in
     * radians: the heading that decides hits at {@code gameTime}.
     */
    public double shadowRadians(int gameTime, double interpolationAlpha) {
        return SunClock.radiansAt(this.waves.tickOfWave(gameTime) - 1 + interpolationAlpha);
    }

    /** How far the shadow reaches, in board pixels; 0 without the Sundial. */
    public float shadowReach() {
        return this.spec(this.mechanics.all()).sundial().reachCells() * this.site.cellPixels();
    }

    /** Whether it bears a rune, which strikes what its field and its shadow reach. */
    public boolean bearsRune() {
        return this.spec(this.mechanics.all()).bearsRune();
    }

    /** Whether its field Silences what stands inside. */
    public boolean silences() {
        return this.spec(this.mechanics.all()).silences();
    }

    /** Which rune the stone bears. */
    public StoneLook stoneLook() {
        return this.spec(this.mechanics.all()).rune();
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitObeliskTower(tower, this);
    }

    /** What a fight changes, as {@link #ready()} builds it; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class ObeliskFight {
        private final FireClock clock = new FireClock(0);
        /** The stats each of this tick's shots began with; refilled every tick, so a tick allocates nothing for it. */
        private final List<TowerStats> shots = new ArrayList<>();
        /** Whom the shadow reaches this tick; refilled every tick. */
        private final List<EnemyMob> under = new ArrayList<>();
        private final ShadowStrikes strikes = new ShadowStrikes();
        private boolean fullTollInside;
        private boolean pastPlainTollInside;
        private OptionalInt lastKnell = OptionalInt.empty();

        static ObeliskFight ready() {
            return new ObeliskFight();
        }
    }

    /** The spec made from {@code owned} at a field of {@code range}: made again once either is another. */
    private record KeptSpec(List<ObeliskMechanic> owned, float range, ObeliskSpec spec) {

        /** Whether it was made from these: the mechanics held are one list until they change. */
        boolean madeFrom(List<ObeliskMechanic> now, float rangeNow) {
            return now == this.owned && Float.compare(rangeNow, this.range) == 0;
        }
    }
}
