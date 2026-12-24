package td.tower.scorcher;

import td.board.BoardGeometry;
import td.enemy.EnemyRegistry;
import td.tower.ShatterMark;
import td.tower.TowerHits;
import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.TurnClock;
import td.util.ThreadConfined;
import td.zone.ZoneRoster;

import java.util.List;
import java.util.function.Supplier;

/**
 * What a Scorcher's fire does past its stream: the touch it pours with, the pools Possession passes on, the ground a
 * breath leaves burning, the ice its frost made that bursts, and the captives Unchained breaks loose with the Strain the stream earns. All of it goes on
 * while the tower is frozen; what it keeps is fight state, which {@link #endFight()} replaces whole, but for the bursts
 * of its ice and the captives whose time was over lately, which outlast a wave's end.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class LingeringFire {

    private final TowerSite site;
    private final ScorcherIce ice;
    private final PossessionLeaps leaps;
    private final FlameTouch touch;
    private final LaidGround ground;
    private final LooseCaptives loose;

    /**
     * The fire of the tower at {@code site}: it pours into {@code enemies}, lays its ground among {@code zones} and
     * lets its captive fly across {@code board}.
     */
    LingeringFire(TowerSite site, TurnClock clock, TowerHits hits, TowerStatPublisher published, EnemyRegistry enemies,
                  ZoneRoster zones, Supplier<BoardGeometry> board) {
        this.site = site;
        this.ice = new ScorcherIce(this.site, clock, enemies, hits);
        this.leaps = new PossessionLeaps(clock);
        this.touch = new FlameTouch(hits, published, enemies, this.site.cellPixels(), this.ice,
                this.leaps);
        this.ground = new LaidGround(zones, hits.zoneOwner(), this.site);
        this.loose = new LooseCaptives(this.site, clock, this.touch, enemies, this.ground, board);
    }

    /** How its fire lands on an enemy, the stream's and every loose captive's. */
    FlameTouch touch() {
        return this.touch;
    }

    /**
     * Each turn, frozen or not: the loose captives pour, but one whose captive {@code spec}'s fuel is no longer comes
     * back to its chains, and the ice it made that ended bursts while {@code spec} shatters.
     */
    void settle(ScorcherSpec spec, int gameTime) {
        this.loose.settle(spec.fuel(), gameTime);
        this.ice.settle(spec.aftermath(), gameTime);
    }

    /** Its captives, loose or in their chains. */
    LooseCaptives captives() {
        return this.loose;
    }

    /**
     * A breath of {@code spec} lies along {@code heading} this tick, {@code halfWidth} radians either side and out to
     * {@code reach}, {@code range} before it stretches: with scorched ground in {@code spec}, what it leaves burns on.
     */
    void breathes(ScorcherSpec spec, double heading, double halfWidth, float reach, float range) {
        ScorchedGround scorched = spec.aftermath().ground();
        if (scorched.burns()) {
            this.ground.breathe(heading, halfWidth, reach, range * spec.hold().reachTimes(), scorched);
        }
    }

    /** The ice its frost made that burst lately, for the shards the board draws. */
    public List<ShatterMark> shatterMarks() {
        return this.ice.marks();
    }

    /** The pools its Possession passed on lately, for the leaps the board draws. */
    public List<PossessionLeap> possessionLeaps() {
        return this.leaps.marks();
    }

    /** Every captive it has broken loose that is loose now. */
    public List<LooseMark> looseCaptives() {
        return this.loose.marks();
    }

    /** Every captive whose time loose was over lately, for the moment the board ends it with. */
    public List<SpentCaptive> spentCaptives() {
        return this.loose.spent();
    }

    /** A wave's end: no ground of its own is remembered, no ice watched, and the time of every captive is over. */
    void endFight() {
        this.ice.endFight();
        this.leaps.endFight();
        this.ground.endFight();
        this.loose.endFight();
    }
}
