package td.balance;

import td.tower.TowerFactory;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The builds a tower's retune names as its strategies, each a set of nodes bought whole: the bench measures them beside
 * the builds it reads off the tree, since a strategy cuts across tiers and clusters.
 */
final class StrategyBuilds {

    /** One named build: the nodes it buys, whatever their tier. */
    record Strategy(String name, Set<String> nodes) {
    }

    private static final Map<TowerFactory.Type, List<Strategy>> STRATEGIES = new EnumMap<>(Map.of(
            TowerFactory.Type.BURST, List.of(
                    new Strategy("doom", Set.of("base.range", "burst.hexer", "burst.hex_of_doom", "burst.reckoning", "burst.contagion", "burst.twin_hex", "base.range.2", "burst.soul_harvest", "burst.hard_stones")),
                    new Strategy("blight", Set.of("base.range", "burst.hexer", "burst.hex_of_blight", "burst.blight_cloud", "burst.choking_hexes", "burst.twin_hex", "base.range.2", "burst.soul_harvest", "burst.hard_stones")),
                    new Strategy("shockwave", Set.of("base.range", "burst.stormcaller",
                            "burst.arc", "burst.chain_lightning", "base.range.2",
                            "burst.shockwave", "burst.high_voltage",
                            "burst.hard_stones")),
                    new Strategy("thunderstrike", Set.of("base.range", "burst.stormcaller",
                            "burst.arc", "burst.chain_lightning", "base.range.2",
                            "burst.thunderstrike", "burst.high_voltage",
                            "burst.hard_stones"))),
            TowerFactory.Type.SNIPER, List.of(
                    new Strategy("crit", Set.of("sniper.steady_aim", "sniper.rifling",
                            "sniper.fourth_shot", "sniper.keen_eye", "sniper.deadeye", "sniper.hollow_point",
                            "sniper.ricochet", "sniper.headhunter",
                            "sniper.heavy_rounds", "sniper.hard_rounds")),
                    new Strategy("speed", Set.of("sniper.steady_aim", "sniper.rifling",
                            "sniper.fourth_shot", "sniper.deadeye", "sniper.deep_breath",
                            "sniper.silver_round", "sniper.ricochet", "sniper.executioner",
                            "sniper.killing_spree", "sniper.unbroken_aim", "sniper.hard_rounds"))),
            TowerFactory.Type.AERIE, aerie(),
            TowerFactory.Type.SCORCHER, scorcher(),
            TowerFactory.Type.OBELISK, obelisk(),
            TowerFactory.Type.MORTAR, mortar()));

    /** Both nozzles and everything that feeds the Flame, with Soulfire (more Flame) or Dragon's Breath (longer streams). */
    private static List<Strategy> scorcher() {
        Set<String> flame = Set.of("base.range", "scorcher.wide_nozzle", "scorcher.hot_flame", "scorcher.long_stream",
                "scorcher.core", "scorcher.hot_flame_2");
        return List.of(new Strategy("soulfire", with(flame, "scorcher.soulfire")),
                new Strategy("dragon", with(flame, "scorcher.dragons_breath")));
    }

    /** Focus (one enemy at a time), Volley (many at once) and Wither (long holds, no healing), each with its stronger Apex. */
    private static List<Strategy> aerie() {
        Set<String> focus = Set.of("aerie.wide_comb", "aerie.hatching", "aerie.sharp_sting", "aerie.wide_comb_2",
                "aerie.feeding", "base.range.2", "aerie.ruby", "aerie.rich_brood", "aerie.shatter");
        Set<String> volley = Set.of("aerie.wide_comb", "aerie.volley", "aerie.sharp_sting", "aerie.wide_comb_2",
                "aerie.feeding", "base.range.2", "aerie.shade", "aerie.rich_brood", "aerie.shatter");
        Set<String> wither = Set.of("aerie.deep_freeze", "aerie.wide_comb", "aerie.hatching", "aerie.sharp_sting",
                "aerie.wide_comb_2", "aerie.feeding", "base.range.2", "aerie.deep_freeze_2", "aerie.shade",
                "aerie.rich_brood", "aerie.ice_wake");
        return List.of(new Strategy("focus", with(focus, "aerie.quick_brood")),
                new Strategy("volley", with(volley, "aerie.quick_brood")),
                new Strategy("wither", with(wither, "aerie.sharp_sting_2")));
    }

    /** Hold (a deep, long drag for the towers around), Stop (a Daze and the Knell) and Shadow (the Sundial's hits). */
    private static List<Strategy> obelisk() {
        Set<String> field = Set.of("base.range", "obelisk.hum", "base.range.2");
        Set<String> hold = with(with(field, "obelisk.quick_toll"), "obelisk.deep_pull");
        return List.of(new Strategy("hold", with(with(hold, "obelisk.burden"), "obelisk.deep_toll")),
                new Strategy("stop", with(with(hold, "obelisk.gravity"), "obelisk.knell")),
                new Strategy("shadow", Set.of("base.range", "obelisk.hum", "base.range.2", "obelisk.sundial",
                        "obelisk.umbra", "obelisk.deep_shadow", "obelisk.swift_shadow", "obelisk.knell")));
    }

    private static Set<String> with(Set<String> nodes, String added) {
        Set<String> all = new LinkedHashSet<>(nodes);
        all.add(added);
        return Set.copyOf(all);
    }

    private static final String PREDICTIVE = "mortar.predictive_fire";
    private static final String WIDE_CRATER = "mortar.wide_crater";
    private static final String CONCUSSION = "mortar.concussion";
    private static final String SHRAPNEL = "mortar.shrapnel";
    private static final String OVERCHARGE = "mortar.overcharge";

    /**
     * Nuke, Heavy shells (to tier II with both Big Bores, then the whole build without them), a Payload per kind and
     * Normal shells loaded fast; every one with Concussion also with Shrapnel, and the Payloads also without Concussion
     * or Overcharge.
     */
    private static List<Strategy> mortar() {
        Set<String> nuke = Set.of(WIDE_CRATER, "mortar.big_bore", CONCUSSION, OVERCHARGE, "mortar.heavy_rack",
                "mortar.barrage", "mortar.fusion", "mortar.deep_crack");
        Set<String> bores = Set.of(WIDE_CRATER, "mortar.big_bore", CONCUSSION, OVERCHARGE,
                "mortar.heavy_rack");
        Set<String> heavy = Set.of(WIDE_CRATER, "mortar.big_bore", "mortar.heavy_rack", CONCUSSION, OVERCHARGE, "mortar.barrage",
                "mortar.rich_mix", "mortar.deep_crack");
        Set<String> normal = Set.of(PREDICTIVE, "mortar.flare", "mortar.packed_charge", "mortar.hard_casings",
                "mortar.quick_load");
        List<Strategy> strategies = new ArrayList<>(List.of(new Strategy("nuke", nuke), bled("nuke", nuke),
                new Strategy("heavy-bores", bores), bled("heavy-bores", bores),
                new Strategy("heavy", heavy), bled("heavy", heavy), new Strategy("normal", normal)));
        for (String payload : List.of("napalm", "tar_shell", "cryo")) {
            Set<String> nodes = Set.of("mortar.packed_charge", "mortar.hard_casings", CONCUSSION, "mortar." + payload, OVERCHARGE,
                    "mortar.carpet_bombing", "mortar.coated_shells", "mortar.rich_mix", "mortar.deep_crack",
                    "mortar.lasting_mix");
            strategies.addAll(List.of(new Strategy(payload, nodes), bled(payload, nodes),
                    new Strategy(payload + "-no-concussion", without(nodes, CONCUSSION)),
                    new Strategy(payload + "-no-overcharge", without(nodes, OVERCHARGE))));
        }
        return List.copyOf(strategies);
    }

    /** {@code nodes} with Shrapnel's Bleed in place of Concussion's Daze. */
    private static Strategy bled(String name, Set<String> nodes) {
        Set<String> swapped = new LinkedHashSet<>(without(nodes, CONCUSSION));
        swapped.add(SHRAPNEL);
        return new Strategy(name + "-bleed", Set.copyOf(swapped));
    }

    private static Set<String> without(Set<String> nodes, String left) {
        return nodes.stream().filter(node -> !node.equals(left)).collect(Collectors.toUnmodifiableSet());
    }

    private StrategyBuilds() {
    }

    /** The strategies named for {@code type}, none if its retune has named none. */
    static List<Strategy> of(TowerFactory.Type type) {
        return STRATEGIES.getOrDefault(type, List.of());
    }
}
