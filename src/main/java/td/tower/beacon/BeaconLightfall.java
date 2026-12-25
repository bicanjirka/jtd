package td.tower.beacon;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.stat.DaylightField;
import td.tower.SpellCooldowns;
import td.tower.Tower;
import td.tower.TowerHits;
import td.tower.TowerRoster;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TurnClock;
import td.tower.ability.SpellCooldown;
import td.tower.spell.SpellCaster;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;
import td.zone.ZoneRoster;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A Beacon's Lightfall: the player's spell and the light it threw, which stands for a while and goes out with the wave.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class BeaconLightfall {

    private final SpellCooldowns cooldowns;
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

    /**
     * The Lightfall of the Beacon at {@code site}, whose cooldown is in {@code cooldowns} and whose light is
     * {@code light}: it lights {@code towers}, shines on {@code enemies} and eases the fields in {@code zones}.
     */
    BeaconLightfall(SpellCooldowns cooldowns, TurnClock clock,
                    TowerStatPublisher published, TowerHits hits, TowerSite site, BeaconLight light, TowerRoster towers,
                    EnemyRegistry enemies, ZoneRoster zones) {
        this.cooldowns = cooldowns;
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

    /** The cooldown of the Lightfall it owns, if it owns one. */
    Optional<SpellCooldown> cooldown() {
        return this.cooldowns.first();
    }

    /** Whether it owns a Lightfall now. */
    boolean owned() {
        return this.cooldown().isPresent();
    }

    /** The light it threw, while it stands. */
    public Optional<ThrownLight> thrown() {
        return this.thrown;
    }

    /** Whether the cooldown is over and no light it threw stands. */
    boolean ready() {
        return this.thrown.isEmpty() && this.cooldown().filter(SpellCooldown::isReady).isPresent();
    }

    /** Whether the light it threw stands over ({@code x}, {@code y}). */
    boolean covers(double x, double y) {
        return this.thrown.filter(light -> light.covers(x, y)).isPresent();
    }

    /**
     * Throws the Beacon's light onto {@code at} and starts the cooldown over, if it is {@link #ready()}. As it lands, every
     * field over a tower it lights does only the share of the jam the light lets through. Whether it threw.
     */
    boolean throwAt(Vec2 at) {
        Optional<SpellCooldown> cooldown = this.cooldown().filter(_ -> this.ready());
        cooldown.ifPresent(held -> {
            int now = this.clock.now();
            this.thrown = Optional.of(new ThrownLight(at, this.published.stats().rangeReal(), now,
                    now + LightfallMechanic.TICKS));
            this.cooldowns.startOver(held, at);
            List<Vec2> under = this.towers.all().stream()
                    .filter(tower -> this.covers(tower.getX(), tower.getY()) && BeaconTower.mayLight(tower, this.hits)
                            && !this.inOwnLight(tower))
                    .map(tower -> new Vec2(tower.getX(), tower.getY())).toList();
            this.zones.easeOver(under, this.light.given().get(TowerStat.DISRUPTION_TAKEN).applyTo(1f));
            this.towers.lightChanged();
        });
        return cooldown.isPresent();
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

    /** A wave's end: no light stands. */
    void endFight() {
        this.thrown = Optional.empty();
    }
}
