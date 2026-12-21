package td.tower.obelisk;

import td.damage.Damage;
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
import td.tower.spell.SpellCaster;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;
import td.util.TickRate;
import td.wave.WaveAnnouncer;

import java.util.ArrayList;
import java.util.Collection;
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
    private final ShadowCaster shadow;
    private final RuneStriker striker;
    private final Menhir menhir;
    private final ObeliskSheet sheet = new ObeliskSheet();
    private ObeliskFight fight = ObeliskFight.ready();
    private KeptSpec kept;

    ObeliskTower(TowerParts parts, OwnedMechanics<ObeliskMechanic> mechanics, EnemyRegistry enemies,
                 WaveAnnouncer waves, StoneSky sky, Menhir menhir) {
        this.mechanics = mechanics;
        this.site = parts.site();
        this.published = parts.published();
        this.arming = parts.arming();
        this.hits = parts.hits();
        this.enemies = enemies;
        this.waves = waves;
        this.sky = sky;
        this.shadow = new ShadowCaster(this.site, enemies, waves, sky, this.arming, this.hits);
        this.striker = new RuneStriker(this.published, this.arming, this.hits, sky);
        this.menhir = menhir;
        this.kept = this.made(mechanics.all(), this.published.stats().rangeReal());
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
        this.shadow.forgetOld(gameTime);
        this.menhir.settle(gameTime, this.spec(this.mechanics.all()), this.tollPace());
    }

    private int tollPace() {
        return Math.max(1, Math.round(this.published.stats().value(TowerStat.TOLL_PACE)));
    }

    @Override
    public Optional<SpellCaster> spellCaster() {
        return this.menhir.caster();
    }

    @Override
    public void standDown(int gameTime) {
        this.fight.fullTollInside = false;
        this.fight.inside = List.of();
        this.fight.under.clear();
        this.fight.stonesReached = List.of();
    }

    @Override
    public void act(int gameTime) {
        ObeliskSpec spec = this.spec(this.mechanics.all());
        boolean menhir = this.menhir.owned();
        if (spec.bearsRune() || menhir) {
            this.sky.look(this.enemies, gameTime);
        }
        List<EnemyMob> inside = spec.reach().matching(this.enemies);
        if (menhir) {
            this.menhir.earn(inside);
        }
        this.fight.stonesReached = this.menhir.reached();
        int due = inside.isEmpty() ? 0 : this.fight.clock.shotsDue();
        int pace = this.tollPace();
        List<TowerStats> shots = this.fight.shots;
        shots.clear();
        for (int shot = 0; shot < due; shot++) {
            shots.add(this.arming.beginShot());
        }
        boolean full = false;
        for (EnemyMob enemy : inside) {
            if (spec.tollCap() > 0) {
                enemy.holdStacks(EffectKind.TOLL, pace, spec.tollCap(), spec.fadeTicks());
            }
            this.holdInside(enemy, spec);
            full |= spec.tollCap() > 0 && enemy.effectStacks(EffectKind.TOLL) >= spec.tollCap();
            this.fieldHits(enemy, shots);
        }
        this.fight.fullTollInside = full;
        this.fight.inside = inside;
        for (int hit = 0; hit < due; hit++) {
            this.fight.clock.spend();
        }
        this.fight.clock.advance(this.published.stats().attackRate());
        int tick = this.waves.tickOfWave(gameTime);
        List<EnemyMob> under = this.fight.under;
        this.shadow.gather(spec.sundial(), under);
        this.shadow.cast(spec, under, this.published.stats(), tick, gameTime);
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
     * The rune: every enemy in the field, in the shadow's reach or reached by a Menhir takes the strikes its Toll has
     * made due, which the sky lets each rune answer once; and at noon a knelling stone strikes everyone in its field besides, each rune once
     * as well.
     */
    private void strikeRunes(ObeliskSpec spec, List<EnemyMob> inside, List<EnemyMob> under, int tick, int gameTime) {
        if (this.sky.anyStrikeDue()) {
            for (EnemyMob enemy : inside) {
                this.striker.strikeDue(enemy, spec);
            }
            for (EnemyMob enemy : under) {
                this.striker.strikeDue(enemy, spec);
            }
            for (EnemyMob enemy : this.menhir.reached()) {
                this.striker.strikeDue(enemy, spec);
            }
        }
        if (spec.knells() && SunClock.isNoon(tick) && !inside.isEmpty()) {
            for (EnemyMob enemy : inside) {
                if (this.sky.takeKnell(enemy, spec.rune(), gameTime)) {
                    this.striker.strike(enemy, spec.strike());
                }
            }
            this.fight.lastKnell = OptionalInt.of(gameTime);
        }
    }

    @Override
    public void endFight() {
        this.fight = ObeliskFight.ready();
        this.shadow.endFight();
        this.menhir.endFight();
        this.sky.endWave();
    }

    /** Whether an enemy holding all the Toll this stone can give stood in its field at the last tick, which lights it. */
    public boolean holdsFullToll() {
        return this.fight.fullTollInside;
    }

    /** Where the shadow struck a moment ago. */
    public ShadowStrikes shadowStrikes() {
        return this.shadow.strikes();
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
     * radians: the heading that decides hits at {@code gameTime}. Between waves no day runs backward.
     */
    public double shadowRadians(int gameTime, double interpolationAlpha) {
        return this.shadow.headingAt(this.spec(this.mechanics.all()).yesterday(), gameTime, interpolationAlpha);
    }

    /**
     * Whether its shadow turns backward {@code interpolationAlpha} of the way from the tick before {@code gameTime} to
     * it: on a day Yesterday turns its sun back, while a wave is out.
     */
    public boolean shadowRunsBackward(int gameTime, double interpolationAlpha) {
        return this.shadow.runsBackward(this.spec(this.mechanics.all()).yesterday(), gameTime, interpolationAlpha);
    }

    /** Whether a moon's shadow turns opposite its sun's. */
    public boolean raisesMoon() {
        return this.spec(this.mechanics.all()).moon().rises();
    }

    /** How many notches it counts the days to its sun's next backward one in; none without Yesterday. */
    public int dayNotches() {
        return this.spec(this.mechanics.all()).yesterday().everyDays();
    }

    /**
     * How many of its notches are full at {@code gameTime}: one filled at every noon, and while no wave is out as many
     * as when one starts.
     */
    public int fullNotches(int gameTime) {
        return this.shadow.fullNotches(this.spec(this.mechanics.all()).yesterday(), gameTime);
    }

    /** How far the shadow reaches, in board pixels; 0 without the Sundial. */
    public float shadowReach() {
        return this.spec(this.mechanics.all()).sundial().reachCells() * this.site.cellPixels();
    }

    /** Whether it bears a rune, which strikes what its field and its shadow reach. */
    public boolean bearsRune() {
        return this.spec(this.mechanics.all()).bearsRune();
    }

    /**
     * Adds to {@code reached} whom its rune reached at the last tick, as its strikes do: who stood in its field, in
     * its shadow's reach or at one of its Menhirs then, one in two of them twice; nobody while it is frozen or bears no rune.
     */
    public void addRuneReached(Collection<EnemyMob> reached) {
        if (!this.bearsRune()) {
            return;
        }
        List<EnemyMob> inside = this.fight.inside;
        for (int i = 0; i < inside.size(); i++) {
            reached.add(inside.get(i));
        }
        List<EnemyMob> under = this.fight.under;
        for (int i = 0; i < under.size(); i++) {
            reached.add(under.get(i));
        }
        reached.addAll(this.fight.stonesReached);
    }

    /** The stones it dropped on the lanes. */
    public Menhir menhir() {
        return this.menhir;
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
        /** Who stood in the field this tick; replaced every tick. */
        private List<EnemyMob> inside = List.of();
        /** Whom its Menhirs reached this tick, while it acted; none while it stands down. */
        private List<EnemyMob> stonesReached = List.of();
        private boolean fullTollInside;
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
