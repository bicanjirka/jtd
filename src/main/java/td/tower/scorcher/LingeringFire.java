package td.tower.scorcher;

import td.board.BoardGeometry;
import td.enemy.EnemyRegistry;
import td.tower.AbilityBars;
import td.tower.ShatterMark;
import td.tower.TowerParts;
import td.tower.TowerSite;
import td.tower.TowerStats;
import td.tower.ability.AbilityCharge;
import td.util.ThreadConfined;
import td.zone.ZoneRoster;

import java.util.List;
import java.util.function.Supplier;

/**
 * What a Scorcher's fire does past its stream: the touch it pours with, the pools Possession passes on, the ground a
 * breath leaves burning, the ice its frost made that bursts, and the captives Unchained breaks loose with the Strain the stream earns. All of it goes on
 * while the tower is frozen; what it keeps is fight state, which {@link #endFight()} replaces whole.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class LingeringFire {

    private final TowerSite site;
    private final AbilityBars abilityBars;
    private final ScorcherIce ice;
    private final PossessionLeaps leaps;
    private final FlameTouch touch;
    private final LaidGround ground;
    private final LooseCaptives loose;

    /**
     * The fire of the tower made of {@code parts}: it pours into {@code enemies}, lays its ground among {@code zones} and
     * lets its captive fly across {@code board}.
     */
    public LingeringFire(TowerParts parts, EnemyRegistry enemies, ZoneRoster zones, Supplier<BoardGeometry> board) {
        this.site = parts.site();
        this.abilityBars = parts.abilityBars();
        this.ice = new ScorcherIce(this.site, parts.clock(), enemies, parts.hits());
        this.leaps = new PossessionLeaps(parts.clock());
        this.touch = new FlameTouch(parts.hits(), parts.published(), enemies, this.site.cellPixels(), this.ice,
                this.leaps);
        this.ground = new LaidGround(zones, parts.hits().zoneOwner(), this.site.cellPixels());
        this.loose = new LooseCaptives(this.site, this.touch, enemies, this.ground, board);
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

    /**
     * Breaks its captive loose, with {@code spec} and {@code stats}, once Unchained's cost is in and a crowd is on the
     * board; the bar waits, full, for one.
     */
    void castReady(List<ScorcherMechanic> owned, ScorcherSpec spec, TowerStats stats) {
        for (ScorcherMechanic mechanic : owned) {
            if (mechanic.ability().filter(AbilityCharge::isReady).isPresent()) {
                this.abilityBars.castReady(owned, ready -> ready.breaksLoose()
                        && this.loose.breakLoose(spec, stats));
                return;
            }
        }
    }

    /** A breath along {@code heading} out to {@code reach} ended: with a burning line in {@code spec}, the line burns on. */
    void breathEnded(ScorcherSpec spec, double heading, float reach) {
        BurningLine line = spec.aftermath().line();
        if (line.burns()) {
            this.ground.layLine(this.site.centerX(), this.site.centerY(), heading, reach, line);
        }
    }

    List<ShatterMark> shatterMarks() {
        return this.ice.marks();
    }

    List<PossessionLeap> possessionLeaps() {
        return this.leaps.marks();
    }

    List<LooseMark> looseCaptives() {
        return this.loose.marks();
    }

    List<SpentCaptive> spentCaptives() {
        return this.loose.spent();
    }

    /** A wave's end: no ground of its own is remembered, no ice watched, and every captive is back in its chains. */
    void endFight() {
        this.ice.endFight();
        this.leaps.endFight();
        this.ground.endFight();
        this.loose.endFight();
    }
}
