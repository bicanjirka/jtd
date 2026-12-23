package td.scripts;

import td.PlayedUpgrades;
import td.tower.TowerFactory.Type;
import td.util.TickSpeed;

import java.util.List;
import java.util.Set;

/**
 * What a Sniper's, a Burst's and a Scorcher's further nodes do, in two late rounds: one Burst of each fork, and a Scorcher
 * for each captive.
 */
public final class UpgradesAtWork extends PlayedUpgrades {

    public UpgradesAtWork() {
        super(9, 2, TickSpeed.NORMAL, List.of(
                new Owner(Type.SNIPER, 6, 3, Set.of("sniper.snap_shot", "sniper.long_shot", "sniper.executioner", "sniper.ricochet_always")),
                new Owner(Type.BURST, 7, 3, Set.of("burst.arc", "burst.shockwave", "burst.storm_cloud")),
                new Owner(Type.BURST, 8, 6, Set.of("burst.hex_of_doom", "burst.hex_of_backlash", "burst.effigy")),
                new Owner(Type.SCORCHER, 6, 4, Set.of("scorcher.daemons_blood", "scorcher.unchained")),
                new Owner(Type.SCORCHER, 10, 4, Set.of("scorcher.dragons_breath", "scorcher.unchained")),
                new Owner(Type.SCORCHER, 9, 6, Set.of("scorcher.yetis_breath", "scorcher.unchained"))));
    }
}
