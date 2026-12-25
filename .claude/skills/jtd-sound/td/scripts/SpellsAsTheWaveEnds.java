package td.scripts;

import td.PlayedTowers;
import td.tower.TowerFactory.Type;
import td.util.TickRate;
import td.util.TickSpeed;

/** Every spell a tower casts for the player, all cast on the last tick before their wave ends, with no pulse between the two. */
public class SpellsAsTheWaveEnds extends PlayedTowers {

    /** How far into the wave the rifle takes aim: in time for its shot to find a crowd near the end of the short lane. */
    private static final int AIMS_AT = 560;

    /** How long a Long Shot aims; with another number the play tells of a shot cast on another tick than the rest. */
    private static final int AIM_TICKS = Math.round(2 * TickRate.TICKS_PER_SECOND);

    public SpellsAsTheWaveEnds() {
        this(TickSpeed.NORMAL);
    }

    SpellsAsTheWaveEnds(TickSpeed speed) {
        super(speed, 1 + secondsOf(AIMS_AT, speed) + 5, "", "veteran (4 knight e 4 runner e 4 knight)");
        this.build(Type.AERIE, 4, 0, "aerie.moonstone");
        this.build(Type.AERIE, 2, 1, "aerie.bloodstone");
        this.build(Type.OBELISK, 5, 3, "obelisk.menhir");
        this.build(Type.MORTAR, 7, 6, "mortar.air_strike");
        this.build(Type.BURST, 2, 3, "burst.storm_cloud");
        this.build(Type.BURST, 5, 4, "burst.effigy");
        this.build(Type.SCORCHER, 9, 6, "scorcher.daemons_blood", "scorcher.unchained");
        this.build(Type.SCORCHER, 10, 4, "scorcher.dragons_breath", "scorcher.unchained");
        this.build(Type.SCORCHER, 9, 3, "scorcher.yetis_breath", "scorcher.unchained");
        this.build(Type.BEACON, 14, 4, "beacon.lightfall");
        this.build(Type.SNIPER, 14, 6, "sniper.long_shot");
        this.send(1);
        this.readyAllAsTheWaveEnds(1 + secondsOf(AIMS_AT, speed), AIM_TICKS);
    }

    private static double secondsOf(int ticks, TickSpeed speed) {
        return ticks / (TickRate.TICKS_PER_SECOND * speed.multiplier());
    }
}
