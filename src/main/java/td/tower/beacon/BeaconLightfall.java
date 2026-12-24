package td.tower.beacon;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.stat.DaylightField;
import td.tower.AbilityBars;
import td.tower.Tower;
import td.tower.TowerHits;
import td.tower.TowerRoster;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TurnClock;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityUnits;
import td.tower.spell.SpellCaster;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;
import td.zone.ZoneRoster;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A Beacon's Lightfall: the bar the hits of the towers in its own light fill, and the light it threw, which stands for
 * a while and goes out with the wave. A tower lit only by the thrown light earns it nothing, so the light never feeds
 * itself.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class BeaconLightfall {

    private final OwnedMechanics<BeaconMechanic> mechanics;
    private final AbilityBars bars;
    private final TurnClock clock;
    private final TowerStatPublisher published;
    private final TowerHits hits;
    private final TowerSite site;
    private final BeaconLight light;
    private final TowerRoster towers;
    private final EnemyRegistry enemies;
    private final ZoneRoster zones;
    private final SpellCaster caster;
    // Asked for every tick: one kept, so asking builds nothing.
    private final Optional<SpellCaster> offered;
    /** The light it threw, while it stands; seen by the frame build, so published. */
    private volatile Optional<ThrownLight> thrown = Optional.empty();
    /** The hits each tower in its own light had landed when it last looked; a lookup, never walked. */
    private Map<Tower, int[]> seen = new IdentityHashMap<>();

    /**
     * The Lightfall of the Beacon at {@code site} holding {@code mechanics}, whose light is {@code light}: it lights
     * {@code towers}, shines on {@code enemies} and eases the fields in {@code zones}.
     */
    BeaconLightfall(OwnedMechanics<BeaconMechanic> mechanics, AbilityBars bars, TurnClock clock,
                    TowerStatPublisher published, TowerHits hits, TowerSite site, BeaconLight light, TowerRoster towers,
                    EnemyRegistry enemies, ZoneRoster zones) {
        this.mechanics = mechanics;
        this.bars = bars;
        this.clock = clock;
        this.published = published;
        this.hits = hits;
        this.site = site;
        this.light = light;
        this.towers = towers;
        this.enemies = enemies;
        this.zones = zones;
        this.caster = new BeaconSpellCaster(this, this.published, towers);
        this.offered = Optional.of(this.caster);
    }

    /** The player's caster of its Lightfall, while it owns one. */
    Optional<SpellCaster> caster() {
        return this.owned() ? this.offered : Optional.empty();
    }

    /** The charge of the Lightfall it owns, if it owns one. */
    Optional<AbilityCharge> charge() {
        List<BeaconMechanic> all = this.mechanics.all();
        for (int i = 0; i < all.size(); i++) {
            Optional<AbilityCharge> charge = all.get(i).ability().filter(held -> held.ability().byPlayer());
            if (charge.isPresent()) {
                return charge;
            }
        }
        return Optional.empty();
    }

    /** Whether it owns a Lightfall now. */
    boolean owned() {
        return this.charge().isPresent();
    }

    /** The light it threw, while it stands. */
    public Optional<ThrownLight> thrown() {
        return this.thrown;
    }

    /** Whether a charge is in and no light it threw stands. */
    boolean ready() {
        return this.thrown.isEmpty() && this.charge().filter(AbilityCharge::isReady).isPresent();
    }

    /** Whether the light it threw stands over ({@code x}, {@code y}). */
    boolean covers(double x, double y) {
        return this.thrown.filter(light -> light.covers(x, y)).isPresent();
    }

    /** Earns by the hits that {@code lit}, the towers in its own light, landed since it last looked. */
    void earn(List<Tower> lit) {
        this.look(lit, true);
    }

    /** Notes what {@code lit} landed while its light was out, so those hits never earn. */
    void overlook(List<Tower> lit) {
        this.look(lit, false);
    }

    private void look(List<Tower> lit, boolean earns) {
        if (!this.owned()) {
            return;
        }
        long landed = 0;
        for (Tower tower : lit) {
            int now = tower.hitsLanded();
            int[] last = this.seen.computeIfAbsent(tower, _ -> new int[]{-1});
            // A tower first seen now counts from now: what it landed before it stood in the light earns nothing.
            landed += last[0] < 0 ? 0 : now - last[0];
            last[0] = now;
        }
        if (earns && landed > 0) {
            this.bars.earn(new AbilityUnits(LightfallMechanic.HIT_UNITS.parts() * landed));
        }
    }

    /**
     * Throws the Beacon's light onto {@code at} and spends the charge, if it is {@link #ready()}. As it lands, every
     * field over a tower it lights does only the share of the jam the light lets through. Whether it threw.
     */
    boolean throwAt(Vec2 at) {
        Optional<AbilityCharge> charge = this.charge().filter(_ -> this.ready());
        charge.ifPresent(held -> {
            int now = this.clock.now();
            this.thrown = Optional.of(new ThrownLight(at, this.published.stats().rangeReal(), now,
                    now + LightfallMechanic.TICKS));
            this.bars.payForPlayerCast(held, at);
            List<Vec2> under = this.towers.all().stream()
                    .filter(tower -> this.covers(tower.getX(), tower.getY()) && BeaconTower.mayLight(tower, this.hits)
                            && !this.inOwnLight(tower))
                    .map(tower -> new Vec2(tower.getX(), tower.getY())).toList();
            this.zones.easeOver(under, this.light.given().get(TowerStat.DISRUPTION_TAKEN).applyTo(1f));
            this.towers.lightChanged();
        });
        return charge.isPresent();
    }

    /** Where the towers stand that its light would light, thrown onto {@code at} now. */
    List<Vec2> wouldLight(Vec2 at) {
        ThrownLight light = new ThrownLight(at, this.published.stats().rangeReal(), 0, 0);
        return this.towers.all().stream()
                .filter(tower -> light.covers(tower.getX(), tower.getY()) && BeaconTower.mayLight(tower, this.hits))
                .map(tower -> new Vec2(tower.getX(), tower.getY())).toList();
    }

    /** Whether {@code tower} stands in the Beacon's own light, whose fields its light already cuts. */
    private boolean inOwnLight(Tower tower) {
        int dx = this.site.centerX() - tower.getX();
        int dy = this.site.centerY() - tower.getY();
        return dx * dx + dy * dy < this.published.stats().rangeReal2();
    }

    /** {@code inside}, the enemies in its own light, and after them those in the light it threw but not in its own. */
    List<EnemyMob> withThrownLight(List<EnemyMob> inside) {
        Optional<ThrownLight> light = this.thrown;
        if (light.isEmpty()) {
            return inside;
        }
        List<EnemyMob> shone = new ArrayList<>(inside);
        for (EnemyMob enemy : InRangeTargetQuery.everyone(light.get().at(), light.get().radius()).matching(this.enemies)) {
            if (!inside.contains(enemy)) {
                shone.add(enemy);
            }
        }
        return shone;
    }

    /** Daylight's circle where the light it threw stands, if it stands. */
    void addDaylight(DaylightField daylight) {
        this.thrown.ifPresent(light -> daylight.add(light.at().x(), light.at().y(), light.radius()));
    }

    /** The light it threw goes out once its time is over, and the towers it lit are lit no more. */
    void settle(int gameTime) {
        if (this.thrown.filter(light -> gameTime >= light.endsAt()).isPresent()) {
            this.thrown = Optional.empty();
            this.towers.lightChanged();
        }
    }

    /** A wave's end: no light stands, and what the towers landed is counted afresh. */
    void endFight() {
        this.thrown = Optional.empty();
        this.seen = new IdentityHashMap<>();
    }
}
