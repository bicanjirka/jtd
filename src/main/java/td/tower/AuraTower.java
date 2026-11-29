package td.tower;

import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.StackingDebuff;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.stat.DaylightField;
import td.stat.StatBreakdown;
import td.stat.StatModifiers;
import td.stat.StatPart;
import td.term.Term;
import td.tower.aura.AuraMechanic;
import td.tower.aura.AuraUpgrades;
import td.tower.aura.BeaconSheet;
import td.tower.aura.BreakthroughMechanic;
import td.tower.aura.KinshipMechanic;
import td.tower.aura.LightSpec;
import td.tower.aura.MentorMechanic;
import td.tower.aura.PrismArc;
import td.tower.aura.PrismMark;
import td.tower.aura.RevealedEnemy;
import td.tower.aura.Spotlight;
import td.tower.cinder.CinderTower;
import td.tower.pulse.PulseTower;
import td.tower.seeker.SeekerTower;
import td.tower.sniper.SniperTower;
import td.tower.splash.SplashTower;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeState;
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
import java.util.function.Function;


/**
 * The Beacon: a lantern that never attacks. Every other tower whose centre is in its light is Lit; the Lantern node
 * makes the light reveal every enemy in it and a Lit tower take less of the jam and the blinding, and without it Lit
 * gives nothing. It gives no damage, range or fire rate; what its nodes add is a counter (Daylight, Glare,
 * Sanctuary), a direction (the Spotlight), time (the Lessons) or every Lit type's mark (Prism). Lights that overlap
 * stack, each as if it stood alone.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class AuraTower implements TowerKind, TowerSheetContent, BuffEmitter {

    public static final int PRICE = 30;
    public static final float DAMAGE_POINTS = 0f;
    /** The light's radius; no node changes it. */
    public static final float RANGE = 2.5f;

    private static final int REVEAL_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    /** How long what the light holds an enemy to lasts once it leaves: Priority, Glare's Expose, Prism's timed marks. */
    private static final int LINGER_TICKS = Math.round(TickRate.TICKS_PER_SECOND / 2f);

    /** The mark each kind of tower leaves, as Prism carries it; none for a tower that leaves none. */
    private static final TowerVisitor<Optional<PrismMark>> MARK_OF = new TowerVisitor<>() {
        @Override
        public Optional<PrismMark> visitSniperTower(Tower tower, SniperTower sniper) {
            return Optional.of(PrismMark.SUNDER);
        }

        @Override
        public Optional<PrismMark> visitSplashTower(Tower tower, SplashTower splash) {
            return Optional.of(PrismMark.VULNERABLE);
        }

        @Override
        public Optional<PrismMark> visitPulseTower(Tower tower, PulseTower pulse) {
            return Optional.of(PrismMark.TOLL);
        }

        @Override
        public Optional<PrismMark> visitAuraTower(Tower tower, AuraTower aura) {
            return Optional.empty();
        }

        @Override
        public Optional<PrismMark> visitMortarTower(Tower tower, MortarTower mortar) {
            return Optional.of(PrismMark.CRACK);
        }

        @Override
        public Optional<PrismMark> visitSeekerTower(Tower tower, SeekerTower seeker) {
            return Optional.of(PrismMark.UNRAVEL);
        }

        @Override
        public Optional<PrismMark> visitCinderTower(Tower tower, CinderTower cinder) {
            return Optional.of(PrismMark.SINGE);
        }
    };

    private static final TowerVisitor<Optional<AuraTower>> AS_BEACON = new TowerVisitor<>() {
        @Override
        public Optional<AuraTower> visitSniperTower(Tower tower, SniperTower sniper) {
            return Optional.empty();
        }

        @Override
        public Optional<AuraTower> visitSplashTower(Tower tower, SplashTower splash) {
            return Optional.empty();
        }

        @Override
        public Optional<AuraTower> visitPulseTower(Tower tower, PulseTower pulse) {
            return Optional.empty();
        }

        @Override
        public Optional<AuraTower> visitAuraTower(Tower tower, AuraTower aura) {
            return Optional.of(aura);
        }

        @Override
        public Optional<AuraTower> visitMortarTower(Tower tower, MortarTower mortar) {
            return Optional.empty();
        }

        @Override
        public Optional<AuraTower> visitSeekerTower(Tower tower, SeekerTower seeker) {
            return Optional.empty();
        }

        @Override
        public Optional<AuraTower> visitCinderTower(Tower tower, CinderTower cinder) {
            return Optional.empty();
        }
    };

    static final TowerBaseStats BASE = new TowerBaseStats(DAMAGE_POINTS, RANGE, 0)
            .with(TowerStat.REVEAL_TIME, REVEAL_TICKS);

    private final TowerSite site;
    private final TowerRoster towers;
    private final DaylightField daylight;
    private final EnemyRegistry enemies;
    private final TowerStatPublisher published;
    private final TowerHits hits;
    private final OwnedMechanics<AuraMechanic> mechanics = new OwnedMechanics<>(AuraUpgrades.MECHANICS);
    // Both threads ask for the spec; the fold is cached per mechanic list, which a purchase replaces whole.
    private final KeptAnswer<List<AuraMechanic>, LightSpec> folded = KeptAnswer.byIdentity();
    /** The Lit towers with what they were derived from; the roster is compared by identity, since it publishes anew. */
    private volatile LitTowers lit = new LitTowers(List.of(), 0f, false, List.of());
    /** What the light gives, with the spec and upgrades it was made from: every tower asks for it when stats republish. */
    private volatile Optional<GivenLight> given = Optional.empty();
    /** Prism's marks and arcs, as the Lit towers they were derived from give them; published whole. */
    private volatile PrismLight prismLight = new PrismLight(List.of(), List.of(), List.of());
    private volatile AuraFight fight = AuraFight.ready();
    /** The tick the light last stirred: it was built, or the towers it lights or what its nodes make it do changed. */
    private volatile OptionalInt stirredAt = OptionalInt.empty();
    private List<Tower> litBefore = List.of();
    private LightSpec specBefore = LightSpec.bare();

    AuraTower(TowerSite site, TowerStatPublisher published, TowerHits hits, TowerRoster towers, DaylightField daylight,
              EnemyRegistry enemies) {
        this.site = site;
        this.published = published;
        this.hits = hits;
        this.towers = towers;
        this.daylight = daylight;
        this.enemies = enemies;
    }

    @Override
    public OwnedMechanics<AuraMechanic> ownedMechanics() {
        return this.mechanics;
    }

    @Override
    public TowerSheetContent sheet() {
        return this;
    }

    @Override
    public BuffEmitter emitter() {
        return this;
    }

    @Override
    public String displayName() {
        return TowerFactory.Type.AURA.displayName();
    }

    /** What the owned mechanics make the light do, folded once per set of mechanics. */
    private LightSpec spec() {
        return this.folded.get(this.mechanics.all(), AuraTower::fold);
    }

    private static LightSpec fold(List<AuraMechanic> owned) {
        LightSpec spec = LightSpec.bare();
        for (AuraMechanic mechanic : owned) {
            spec = mechanic.refineSpec(spec);
        }
        return spec;
    }

    @Override
    public boolean emitsBuffs() {
        return true;
    }

    @Override
    public boolean isPassive() {
        return true;
    }

    @Override
    public SheetHeading heading() {
        return BeaconSheet.HEADING.withGives(this.light());
    }

    /** What a Lit tower takes from this light: the share of the jam and the blinding it lets through. */
    public StatModifiers<TowerStat> light() {
        LightSpec spec = this.spec();
        UpgradeState upgrades = this.published.upgrades();
        return this.given.filter(last -> last.spec() == spec && last.upgrades() == upgrades).map(GivenLight::light)
                .orElseGet(() -> {
                    StatModifiers<TowerStat> light = TowerModifiers.disruptionTaken(spec.jamTaken())
                            .plus(upgrades.totalEmission());
                    this.given = Optional.of(new GivenLight(spec, upgrades, light));
                    return light;
                });
    }

    /** Another tower whose centre is in the light, and itself once Self Light lets it. Never another Beacon. */
    private boolean lights(Tower other) {
        if (other.origin() == this.hits.origin()) {
            return this.spec().litsSelf();
        }
        if (other.getType() == TowerFactory.Type.AURA) {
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
        boolean litsSelf = this.spec().litsSelf();
        LitTowers last = this.lit;
        if (last.roster() == roster && Float.compare(last.reach2(), reach2) == 0 && last.litsSelf() == litsSelf) {
            return last.towers();
        }
        List<Tower> towers = roster.stream().filter(this::lights).toList();
        this.lit = new LitTowers(roster, reach2, litsSelf, towers);
        return towers;
    }

    /** Kinship or Mentor, as the Lessons pick makes it; nothing for a tower out of the light. */
    @Override
    public float xpBonusFor(Tower earner) {
        if (!this.lights(earner)) {
            return 0f;
        }
        return switch (this.spec().lesson()) {
            case KINSHIP -> KinshipMechanic.xpFor(this.otherTypesFor(earner));
            case MENTOR -> this.apprentice().filter(apprentice -> apprentice == earner).isPresent() ? MentorMechanic.XP : 0f;
            case NONE, BREAKTHROUGH -> 0f;
        };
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
    private Optional<Tower> apprentice() {
        return this.litTowers().stream().min(Comparator.comparingInt(tower -> tower.experience().xp()));
    }

    /** Whether the light reads which tower types it holds (Kinship, Prism), so the lantern shows them. */
    public boolean readsTowerTypes() {
        LightSpec spec = this.spec();
        return spec.lesson() == LightSpec.Lesson.KINSHIP || spec.prism();
    }

    /** Whether its light carries Daylight, where an enemy gives its allies no aura. */
    public boolean givesDaylight() {
        return this.spec().edge() == LightSpec.Edge.DAYLIGHT;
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

    /** What Prism would carry from {@code lit}, derived again only when the Lit towers changed. */
    private PrismLight prismLightOf(List<Tower> lit) {
        PrismLight last = this.prismLight;
        if (last.lit() == lit) {
            return last;
        }
        PrismLight derived = new PrismLight(lit, everyMarkOf(lit), this.arcsToward(lit));
        this.prismLight = derived;
        return derived;
    }

    private List<PrismArc> arcsToward(List<Tower> lit) {
        List<PrismArc> toward = new ArrayList<>();
        for (Tower tower : lit) {
            tower.accept(MARK_OF).ifPresent(mark -> toward.add(new PrismArc(
                    (float) Math.atan2(tower.getY() - this.site.centerY(), tower.getX() - this.site.centerX()), mark)));
        }
        return List.copyOf(toward);
    }

    /** The marks Prism carries now, one per Lit tower type that leaves one, in the pane's order; none without it. */
    public List<PrismMark> prismMarks() {
        return this.marksOf(this.litTowers());
    }

    private List<PrismMark> marksOf(List<Tower> lit) {
        return this.spec().prism() ? this.prismLightOf(lit).marks() : List.of();
    }

    private static List<PrismMark> everyMarkOf(List<Tower> lit) {
        Set<PrismMark> marks = EnumSet.noneOf(PrismMark.class);
        for (Tower tower : lit) {
            tower.accept(MARK_OF).ifPresent(marks::add);
        }
        return List.copyOf(marks);
    }

    /** What {@code tower}'s light carries onto the enemies in it now: Prism's marks; nothing for any other tower. */
    public static List<Term> carriedBy(Tower tower) {
        return tower.accept(AS_BEACON).map(beacon -> beacon.prismMarks().stream().map(PrismMark::term).toList())
                .orElse(List.of());
    }

    /**
     * The light's tick: Daylight's circle, the reveal and Glare on every enemy inside, the Spotlight's hold, Prism's
     * marks and what its tags settle, and Breakthrough's lessons.
     */
    @Override
    public void act(int gameTime) {
        LightSpec spec = this.spec();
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
        List<PrismMark> marks = this.marksOf(lit);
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
            marks.forEach(mark -> this.carry(mark, enemy, entered));
        }
        this.fight.lastInside = nowInside;
        this.fight.inLight = this.touchesEnemies(spec) ? List.copyOf(inside) : List.of();
        this.fight.reveals = List.copyOf(revealed);
        this.hold(spec.spotlight(), inside);
        if (spec.lesson() == LightSpec.Lesson.BREAKTHROUGH) {
            this.teachBreakthroughs(gameTime, lit);
        }
        this.fight.arcs = spec.prism() ? this.prismLightOf(lit).arcs() : List.of();
        if (spec.xpFloor() > 0) {
            this.liftToFloor(spec.xpFloor(), lit);
        }
        if (this.stirredAt.isEmpty() || !lit.equals(this.litBefore) || !spec.equals(this.specBefore)) {
            this.stirredAt = OptionalInt.of(gameTime);
        }
        this.litBefore = lit;
        this.specBefore = spec;
    }

    /** Head Start: a Lit tower under the floor earns what it lacks. */
    private void liftToFloor(int floor, List<Tower> lit) {
        for (Tower tower : lit) {
            int lacking = floor - tower.experience().xp();
            if (lacking > 0) {
                tower.earnXp(lacking);
            }
        }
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
     * The light's stack of a mark that stacks lands on top of what the enemy carries, up to the mark's own cap, as it
     * enters, and again while it stays once the mark has worn off it; a timed mark is renewed while it stays.
     */
    private void carry(PrismMark mark, EnemyMob enemy, boolean entered) {
        switch (mark) {
            case SUNDER -> {
                if (landsAgain(enemy, EffectKind.SUNDERED, entered)) {
                    this.hits.applyStacks(enemy, StackingDebuff.SUNDERED, mark.stacks());
                }
            }
            case UNRAVEL -> {
                if (landsAgain(enemy, EffectKind.UNRAVELED, entered)) {
                    this.hits.applyStacks(enemy, StackingDebuff.UNRAVELED, mark.stacks());
                }
            }
            case TOLL -> {
                if (landsAgain(enemy, EffectKind.TOLL, entered)) {
                    this.hits.apply(enemy, _ -> Effect.toll(mark.stacks()));
                }
            }
            case CRACK -> this.hits.apply(enemy, sink -> Effect.cracked(mark.stacks(), MortarTower.CRACKED_TICKS, sink));
            case SINGE -> this.hits.apply(enemy, sink -> Effect.singed(LINGER_TICKS, sink));
            case VULNERABLE -> this.hits.apply(enemy, sink -> Effect.vulnerable(mark.stacks(), LINGER_TICKS, sink));
        }
    }

    /** A stacking mark lands as the enemy enters, and again while it stays once the mark has worn off it. */
    private static boolean landsAgain(EnemyMob enemy, EffectKind mark, boolean entered) {
        return entered || enemy.effectStacks(mark) == 0;
    }

    /** Breakthrough: a Lit tower whose tier rose this tick, beyond what Head Start gives, teaches every other Lit tower. */
    private void teachBreakthroughs(int gameTime, List<Tower> lit) {
        int floor = this.spec().xpFloor();
        for (Tower opener : lit) {
            TierRise rise = opener.tierRise();
            // A tier the light's own XP floor opens teaches no one, or building and selling towers would farm XP.
            if (rise.ticksSince(gameTime, 0).isPresent() && opener.upgradeTree().tiers().get(rise.to()).xp() > floor) {
                lit.stream().filter(tower -> tower != opener).forEach(tower -> tower.earnXp(BreakthroughMechanic.XP));
            }
        }
    }

    /** Whether the light does anything to an enemy in it, which is what shows it lit. */
    private boolean touchesEnemies(LightSpec spec) {
        return spec.reveals() || spec.edge() != LightSpec.Edge.NONE || spec.prism() || spec.spotlight().isActive();
    }

    /** The beam lets go and the light's tags are dropped; what an enemy carries is its own. */
    @Override
    public void endFight() {
        this.fight = AuraFight.ready();
    }

    @Override
    public List<AppliedEffect> baseApplies() {
        return BeaconSheet.applies(this.spec(), this.displayName(), this.published.stats(), this.light());
    }

    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        return List.of();
    }

    @Override
    public Set<TowerStat> unlistedRows() {
        return Set.of();
    }

    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        return FightReadout.none();
    }

    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        return visitor.visitAuraTower(tower, this);
    }

    private record LitTowers(List<Tower> roster, float reach2, boolean litsSelf, List<Tower> towers) {
    }

    private record GivenLight(LightSpec spec, UpgradeState upgrades, StatModifiers<TowerStat> light) {
    }

    private record PrismLight(List<Tower> lit, List<PrismMark> marks, List<PrismArc> arcs) {
    }

    /** What a fight changes, as {@link #ready()} builds it; a wave's end replaces it whole, through a volatile field. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class AuraFight {
        /** The enemy the Spotlight holds; seen by the frame build, so published. */
        private volatile Optional<EnemyMob> held = Optional.empty();
        /** The hidden enemies the light revealed in the last moment, for the reveal ray; published whole. */
        private volatile List<RevealedEnemy> reveals = List.of();
        /** The enemies in the light at the last tick, for the frame build to light; published whole. */
        private volatile List<EnemyMob> inLight = List.of();
        /** What Prism carries toward each Lit tower at the last tick, for the frame build; published whole. */
        private volatile List<PrismArc> arcs = List.of();
        /** The enemies inside at the last tick: one entering gets Prism's stacks. Membership only. */
        private Set<EnemyMob> lastInside = Collections.newSetFromMap(new IdentityHashMap<>());

        static AuraFight ready() {
            return new AuraFight();
        }
    }
}
