package td.tower.beacon;

import td.effect.Effect;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.stat.DaylightField;
import td.stat.StatModifiers;
import td.term.Term;
import td.tower.BuffEmitter;
import td.tower.MomentMemory;
import td.tower.PrismMark;
import td.tower.TierRise;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerFactory;
import td.tower.TowerHits;
import td.tower.TowerKind;
import td.tower.TowerParts;
import td.tower.TowerRoster;
import td.tower.TowerSheetContent;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TowerVisitor;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeTree;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;


/**
 * The Beacon: a lantern that never attacks. It and every other tower whose centre is in its light is Lit; the Lantern
 * node makes the light reveal every enemy in it and a Lit tower take less of the jam and the blinding, and without it
 * Lit gives nothing. It gives no damage, range or fire rate; what its nodes add is a counter (Daylight, Glare,
 * Sanctuary), a direction (the Spotlight), time (Kinship, the Lessons), every Lit type's mark (Prism) or a watch over
 * a Lit tower that aims (the Watchman). Lights that overlap stack, each as if it stood alone.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class BeaconTower implements TowerKind, BuffEmitter {

    public static final int PRICE = 30;
    public static final float DAMAGE_POINTS = 0f;
    /** The light's radius; no node changes it. */
    public static final float RANGE = 2.5f;

    private static final int REVEAL_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    /** How long what the light holds an enemy to lasts once it leaves: Priority, Glare's Expose, Prism's timed marks. */
    private static final int LINGER_TICKS = Math.round(TickRate.TICKS_PER_SECOND / 2f);

    public static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, 0)
            .with(TowerStat.REVEAL_TIME, REVEAL_TICKS);

    private final TowerSite site;
    private final TowerRoster towers;
    private final DaylightField daylight;
    private final EnemyRegistry enemies;
    private final TowerStatPublisher published;
    private final TowerHits hits;
    private final OwnedMechanics<BeaconMechanic> mechanics;
    private final BeaconLight light;
    private final BeaconPrism prism;
    private final BeaconSheet sheet;
    /** The Lit towers with what they were derived from; the roster is compared by identity, since it publishes anew. */
    private volatile LitTowers lit = new LitTowers(List.of(), 0f, List.of());
    private volatile BeaconFight fight = BeaconFight.ready();
    /** The tick the light last stirred: it was built, or the towers it lights or what its nodes make it do changed. */
    private volatile OptionalInt stirredAt = OptionalInt.empty();
    /** The tick its light last taught the towers it lights: Breakthrough's lesson or Head Start's lift. */
    private volatile OptionalInt pulsedAt = OptionalInt.empty();
    private List<Tower> litBefore = List.of();
    private LightSpec specBefore = LightSpec.bare();

    BeaconTower(TowerSite site, TowerStatPublisher published, TowerHits hits, TowerRoster towers, DaylightField daylight,
                EnemyRegistry enemies, OwnedMechanics<BeaconMechanic> mechanics) {
        this.mechanics = mechanics;
        this.site = site;
        this.published = published;
        this.hits = hits;
        this.towers = towers;
        this.daylight = daylight;
        this.enemies = enemies;
        this.light = new BeaconLight(this.mechanics, published);
        this.prism = new BeaconPrism(site, hits);
        this.sheet = new BeaconSheet(this.light);
    }

    /**
     * Its behaviour from {@code parts}, holding {@code mechanics}: it lights {@code towers}, adds to {@code daylight}
     * and shines on {@code enemies}.
     */
    public static BeaconTower of(TowerParts parts, OwnedMechanics<BeaconMechanic> mechanics, TowerRoster towers,
                                 DaylightField daylight, EnemyRegistry enemies) {
        return new BeaconTower(parts.site(), parts.published(), parts.hits(), towers, daylight, enemies, mechanics);
    }

    @Override
    public OwnedMechanics<BeaconMechanic> ownedMechanics() {
        return this.mechanics;
    }

    @Override
    public TowerSheetContent sheet() {
        return this.sheet;
    }

    @Override
    public BuffEmitter emitter() {
        return this;
    }

    @Override
    public String displayName() {
        return TowerFactory.Type.BEACON.displayName();
    }

    @Override
    public boolean emitsBuffs() {
        return true;
    }

    @Override
    public Optional<PrismMark> prismMark() {
        return Optional.empty();
    }

    @Override
    public boolean aimsSingleShots() {
        return false;
    }

    @Override
    public boolean isPassive() {
        return true;
    }

    /** What a Lit tower takes from this light: the share of the jam and the blinding it lets through. */
    public StatModifiers<TowerStat> light() {
        return this.light.given();
    }

    /** Itself, and another tower whose centre is in the light. Never another Beacon. */
    private boolean lights(Tower other) {
        if (other.origin() == this.hits.origin()) {
            return true;
        }
        if (other.getType() == TowerFactory.Type.BEACON) {
            return false;
        }
        int dx = this.site.centerX() - other.getX();
        int dy = this.site.centerY() - other.getY();
        return (dx * dx + dy * dy) < this.published.stats().rangeReal2();
    }

    @Override
    public StatModifiers<TowerStat> buffFor(Tower other) {
        return this.lights(other) ? this.light() : StatModifiers.none();
    }

    /** The towers in the light, in the order they were built, derived again only when the roster or the light changed. */
    public List<Tower> litTowers() {
        List<Tower> roster = this.towers.all();
        float reach2 = this.published.stats().rangeReal2();
        LitTowers last = this.lit;
        if (last.roster() == roster && Float.compare(last.reach2(), reach2) == 0) {
            return last.towers();
        }
        List<Tower> towers = roster.stream().filter(this::lights).toList();
        this.lit = new LitTowers(roster, reach2, towers);
        return towers;
    }

    /** Kinship, and Mentor where the Lessons pick makes it; nothing for a tower out of the light. */
    @Override
    public float xpBonusFor(Tower earner) {
        if (!this.lights(earner)) {
            return 0f;
        }
        LightSpec spec = this.light.spec();
        float kinship = spec.kinship() ? KinshipMechanic.xpFor(this.otherTypesFor(earner)) : 0f;
        float lesson = switch (spec.lesson()) {
            case MENTOR -> this.apprentice().filter(apprentice -> apprentice == earner).isPresent() ? MentorMechanic.XP : 0f;
            case NONE, BREAKTHROUGH -> 0f;
        };
        return kinship + lesson;
    }

    /** The tower types in the light other than {@code earner}'s. */
    private int otherTypesFor(Tower earner) {
        // Membership only: the count is all that is read.
        Set<TowerFactory.Type> types = EnumSet.noneOf(TowerFactory.Type.class);
        for (Tower tower : this.litTowers()) {
            types.add(tower.getType());
        }
        types.remove(earner.getType());
        return types.size();
    }

    /** The Lit tower with the least XP, the earliest built on a tie; empty when the light holds none. */
    public Optional<Tower> apprentice() {
        return this.litTowers().stream().min(Comparator.comparingInt(tower -> tower.experience().xp()));
    }

    /** Whether the light reads which tower types it holds (Kinship, Prism), so the lantern shows them. */
    public boolean readsTowerTypes() {
        LightSpec spec = this.light.spec();
        return spec.kinship() || spec.prism();
    }

    /** Whether Mentor's lesson goes to its apprentice. */
    public boolean mentors() {
        return this.light.spec().lesson() == LightSpec.Lesson.MENTOR;
    }

    /** Whether its light lets none of the jam and the blinding reach a Lit tower: Sanctuary. */
    public boolean givesSanctuary() {
        return this.light().get(TowerStat.DISRUPTION_TAKEN).applyTo(1f) <= 0f;
    }

    /** Whether its light carries every Lit type's mark: Prism. */
    public boolean carriesPrism() {
        return this.light.spec().prism();
    }

    /** Whether its light carries Daylight, where an enemy gives its allies no aura. */
    public boolean givesDaylight() {
        return this.light.spec().edge() == LightSpec.Edge.DAYLIGHT;
    }

    /** Whether its light carries Glare, where every enemy is Exposed. */
    public boolean givesGlare() {
        return this.light.spec().edge() == LightSpec.Edge.GLARE;
    }

    /** Which Spotlight pick it owns, or none. */
    public SpotlightPick spotlightPick() {
        return this.light.spec().spotlight().pick();
    }

    /** The ticks since its light last taught the towers it lights, while within {@code window}. */
    public OptionalInt ticksSincePulse(int gameTime, int window) {
        return MomentMemory.ticksSince(this.pulsedAt, gameTime, window);
    }

    /** The tower the Watchman's light rests on now, if any. */
    public Optional<Tower> watchedTower() {
        return this.fight.watched;
    }

    /** The enemy the Spotlight holds now, if any. */
    public Optional<EnemyMob> heldEnemy() {
        return this.fight.held;
    }

    /** The hidden enemies the light revealed as they entered, over the last {@link MomentMemory#TICKS}. */
    public List<RevealedEnemy> reveals() {
        return this.fight.reveals;
    }

    /** The enemies in the light as of the last tick; the frame build lights each. */
    public List<EnemyMob> enemiesInLight() {
        return this.fight.inLight;
    }

    /** The tick the light last stirred, which the frame build shows as the edge of the light for a moment. */
    public OptionalInt stirredAt() {
        return this.stirredAt;
    }

    /** What Prism's light carried toward each Lit tower that leaves a mark at the last tick; none without Prism. */
    public List<PrismArc> prismArcs() {
        return this.fight.arcs;
    }

    /** The marks Prism carries now, one per Lit tower type that leaves one, in the pane's order; none without it. */
    public List<PrismMark> prismMarks() {
        return this.prism.marks(this.light.spec(), this.litTowers());
    }

    /** What {@code tower}'s light carries onto the enemies in it now: Prism's marks; nothing for any other tower. */
    public static List<Term> carriedBy(Tower tower) {
        return TowerVisitor.beaconOf(tower).map(beacon -> beacon.prismMarks().stream().map(PrismMark::term).toList())
                .orElse(List.of());
    }

    /**
     * The light's tick: Daylight's circle, the reveal and Glare on every enemy inside, the Spotlight's hold, the
     * Watchman's watch, Prism's marks and what its tags settle, and Breakthrough's lessons.
     */
    @Override
    public void settle(int gameTime) {
        // Its light falls anew each turn.
    }

    @Override
    public void act(int gameTime) {
        LightSpec spec = this.light.spec();
        List<Tower> lit = this.litTowers();
        if (spec.edge() == LightSpec.Edge.DAYLIGHT) {
            this.daylight.add(this.site.centerX(), this.site.centerY(), this.published.stats().rangeReal());
        }
        List<EnemyMob> inside = InRangeTargetQuery.everyone(this.site.centerX(), this.site.centerY(), this.published.stats().rangeReal())
                .matching(this.enemies);
        int revealTicks = Math.round(this.published.stats().value(TowerStat.REVEAL_TIME));
        List<RevealedEnemy> revealed = new ArrayList<>();
        for (RevealedEnemy earlier : this.fight.reveals) {
            if (!MomentMemory.forgets(earlier.atTick(), gameTime) && !earlier.enemy().isDead()) {
                revealed.add(earlier);
            }
        }
        List<PrismMark> marks = this.prism.marks(this.light.spec(), lit);
        Set<EnemyMob> nowInside = Collections.newSetFromMap(new IdentityHashMap<>());
        for (EnemyMob enemy : inside) {
            nowInside.add(enemy);
            boolean entered = !this.fight.lastInside.contains(enemy);
            if (spec.reveals()) {
                if (entered && enemy.isHidden()) {
                    revealed.add(new RevealedEnemy(enemy, gameTime));
                }
                this.hits.reveal(enemy, revealTicks);
            }
            if (spec.edge() == LightSpec.Edge.GLARE) {
                this.hits.apply(enemy, sink -> Effect.exposed(LINGER_TICKS, sink));
            }
            marks.forEach(mark -> this.prism.carry(mark, enemy, entered, LINGER_TICKS));
        }
        this.fight.lastInside = nowInside;
        this.fight.inLight = this.touchesEnemies(spec) ? List.copyOf(inside) : List.of();
        this.fight.reveals = List.copyOf(revealed);
        this.hold(spec.spotlight(), inside);
        this.watch(spec, lit, revealTicks);
        boolean taught = spec.lesson() == LightSpec.Lesson.BREAKTHROUGH && this.teachBreakthroughs(gameTime, lit);
        this.fight.arcs = this.prism.arcs(spec, lit);
        if ((spec.xpFloor() > 0 && this.liftToFloor(spec.xpFloor(), lit)) || taught) {
            this.pulsedAt = OptionalInt.of(gameTime);
        }
        if (this.stirredAt.isEmpty() || !lit.equals(this.litBefore) || !spec.equals(this.specBefore)) {
            this.stirredAt = OptionalInt.of(gameTime);
        }
        this.litBefore = lit;
        this.specBefore = spec;
    }

    /**
     * Head Start: a Lit tower under the floor earns what it lacks, every tick, so one built or lit later is lifted too.
     * Whether it lifted any.
     */
    private boolean liftToFloor(int floor, List<Tower> lit) {
        boolean lifted = false;
        for (Tower tower : lit) {
            int lacking = floor - tower.experience().xp();
            if (lacking > 0) {
                tower.earnXp(lacking);
                lifted = true;
            }
        }
        return lifted;
    }

    /** The beam keeps its enemy while it lives and stays in the light, then picks again. */
    private void hold(Spotlight spotlight, List<EnemyMob> inside) {
        if (!spotlight.isActive()) {
            this.fight.held = Optional.empty();
            return;
        }
        Optional<EnemyMob> keep = this.fight.held.filter(enemy -> !enemy.isDead() && inside.contains(enemy));
        Optional<EnemyMob> next = keep.or(() -> spotlight.selector(this.site.cellPixels()).selectFrom(inside));
        next.ifPresent(enemy -> this.hits.apply(enemy, sink -> Effect.priority(LINGER_TICKS, sink)));
        this.fight.held = next;
    }

    /**
     * The Watchman: the light keeps the tower it rests on while an enemy that hides stands in that tower's range, else
     * rests on the Lit tower that aims single shots and reaches furthest over one. Every enemy in its range is Revealed.
     */
    private void watch(LightSpec spec, List<Tower> lit, int revealTicks) {
        if (!spec.watches()) {
            this.fight.watched = Optional.empty();
            return;
        }
        Optional<Tower> keep = this.fight.watched.filter(tower -> lit.contains(tower) && this.hidesNear(tower));
        Optional<Tower> next = keep.or(() -> lit.stream().filter(Tower::aimsSingleShots).filter(this::hidesNear)
                .max(Comparator.comparingDouble(Tower::getRangeReal)));
        next.ifPresent(tower -> this.inRangeOf(tower).forEach(enemy -> this.hits.reveal(enemy, revealTicks)));
        this.fight.watched = next;
    }

    /** Whether an enemy that hides, shown or not, stands in {@code tower}'s range. */
    private boolean hidesNear(Tower tower) {
        return this.inRangeOf(tower).stream().anyMatch(EnemyMob::hides);
    }

    private List<EnemyMob> inRangeOf(Tower tower) {
        return InRangeTargetQuery.everyone(tower.getX(), tower.getY(), tower.getRangeReal()).matching(this.enemies);
    }

    /**
     * Breakthrough: a Lit tower whose tier rose this tick, beyond what Head Start gives, teaches every other Lit tower.
     * Only a tier that gives or holds a node teaches. Each tower opens each tier once, so the chain ends by itself.
     * Whether any taught.
     */
    private boolean teachBreakthroughs(int gameTime, List<Tower> lit) {
        int floor = this.light.spec().xpFloor();
        boolean any = false;
        for (Tower opener : lit) {
            TierRise rise = opener.tierRise();
            UpgradeTree tree = opener.upgradeTree();
            int taught = Math.min(rise.to(), tree.lastGivingTier());
            // A tier the light's own XP floor opens teaches no one, or building and selling towers would farm XP.
            if (rise.ticksSince(gameTime, 0).isPresent() && taught > rise.from() && tree.tiers().get(taught).xp() > floor) {
                lit.stream().filter(tower -> tower != opener).forEach(tower -> tower.earnXp(BreakthroughMechanic.XP));
                any = true;
            }
        }
        return any;
    }

    /** Whether the light does anything to an enemy in it, which is what shows it lit. */
    private boolean touchesEnemies(LightSpec spec) {
        return spec.reveals() || spec.edge() != LightSpec.Edge.NONE || spec.prism() || spec.spotlight().isActive();
    }

    /** Its light is out, so it holds nothing that stood in it. */
    @Override
    public void standDown(int gameTime) {
        this.endFight();
    }

    /** The beam lets go and the light's tags are dropped; what an enemy carries is its own. */
    @Override
    public void endFight() {
        this.fight = BeaconFight.ready();
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitBeaconTower(tower, this);
    }

    private record LitTowers(List<Tower> roster, float reach2, List<Tower> towers) {
    }

    /** What a fight changes, as {@link #ready()} builds it; a wave's end replaces it whole, through a volatile field. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class BeaconFight {
        /** The enemy the Spotlight holds; seen by the frame build, so published. */
        private volatile Optional<EnemyMob> held = Optional.empty();
        /** The tower the Watchman's light rests on; seen by the frame build, so published. */
        private volatile Optional<Tower> watched = Optional.empty();
        /** The hidden enemies the light revealed in the last moment, for the reveal ray; published whole. */
        private volatile List<RevealedEnemy> reveals = List.of();
        /** The enemies in the light at the last tick, for the frame build to light; published whole. */
        private volatile List<EnemyMob> inLight = List.of();
        /** What Prism carries toward each Lit tower at the last tick, for the frame build; published whole. */
        private volatile List<PrismArc> arcs = List.of();
        /** The enemies inside at the last tick: one entering gets Prism's stacks. Membership only. */
        private Set<EnemyMob> lastInside = Collections.newSetFromMap(new IdentityHashMap<>());

        static BeaconFight ready() {
            return new BeaconFight();
        }
    }
}
