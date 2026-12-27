package td.ui.paint;

import java.util.List;
import java.util.Map;

/** Enemy traits and abilities, keyed by {@code TraitTerm.key()} and {@code AbilityTerm.key()}. Each spec is {@link Pictogram#parse} input; "=key" reuses another pictogram. */
final class EnemyTermPictograms {

    static final List<Map.Entry<String, String>> SPECS = List.of(
            // Regeneration
            Map.entry("trait.regeneration", "S M19.6 12A7.6 7.6 0 1 1 15.2 5.2 ; F M13.6 2.2L19.8 4.6L15 8.8Z ; F M10.7 8.4H13.3V10.7H15.6V13.3H13.3V15.6H10.7V13.3H8.4V10.7H10.7Z"),
            // Adrenaline
            Map.entry("trait.adrenaline", "F M14.6 19C9.6 15.4 7.8 12.4 7.8 10A3.5 3.5 0 0 1 14.6 8.8A3.5 3.5 0 0 1 21.4 10C21.4 12.4 19.6 15.4 14.6 19Z ; S M2.4 8.4H5.4 M1.8 12.4H4.6 M2.4 16.4H5.6"),
            // Skittish
            Map.entry("trait.skittish", "D O10.4 13.6 4.4 ; S M2 13.6H15.4 ; F M21.6 13.6L15.6 10V17.2Z ; F O16.6 5.4 3.4"),
            // Footwork: two steps along a measure
            Map.entry("trait.footwork", "F M4.4 15.8C3.4 12.4 4.6 9.6 7 9.6C9.2 9.6 9.6 12.4 8.8 15.2Z M5 17.2L8.6 16.6L8.4 19C7.4 20.2 5.6 20 5 18.6Z M13.4 9.8C12.4 6.4 13.6 3.6 16 3.6C18.2 3.6 18.6 6.4 17.8 9.2Z M14 11.2L17.6 10.6L17.4 13C16.4 14.2 14.6 14 14 12.6Z ; T M11.4 21.4H21.6 M14.6 17.6H20"),
            // Quickstep: a boot that outruns its trail
            Map.entry("trait.quickstep", "F M10 3.6H14.6V11.4L20.6 13.8C21.6 14.2 22.2 15 22.2 16.2V17.4H10Z ; S M1.8 6.4H7 M3.4 11.4H7.6 M1.8 16.4H7"),
            // Adaptation
            Map.entry("trait.adaptation", "S M12 2.6L19.6 5.4V11C19.6 15.8 16.4 19.4 12 21.2C7.6 19.4 4.4 15.8 4.4 11V5.4Z ; T M15.4 10.6A3.6 3.6 0 0 0 8.8 9.8 M8.6 13.4A3.6 3.6 0 0 0 15.2 14.2 ; F M8 7.6L8.8 10.6L11.4 9.2Z M16 16.4L15.2 13.4L12.6 14.8Z"),
            // Hivemind
            Map.entry("trait.hivemind", "F M7 3.4L10.6 5.5V9.7L7 11.8L3.4 9.7V5.5Z M17 3.4L20.6 5.5V9.7L17 11.8L13.4 9.7V5.5Z M12 12.2L15.6 14.3V18.5L12 20.6L8.4 18.5V14.3Z"),
            // Crumble
            Map.entry("trait.crumble", "F M3.6 3.6H17.4V9.4L14.8 11.2L16 14L12.4 15.4L10.6 13.6L7.8 16.2H3.6Z ; F M16.4 16L19.6 15.2L20.4 18.4L17.2 19.2Z M10.4 18.2L13 18L12.8 20.6L10.2 20.8Z M19.6 10.4L21.8 11L21.2 13.2L19 12.6Z"),
            // Jam
            Map.entry("trait.jam", "F O12 12 2.4 ; S M7.6 8A5.8 5.8 0 0 0 7.6 16 M16.4 8A5.8 5.8 0 0 1 16.4 16 ; T M4 4.8A10 10 0 0 0 4 19.2 M20 4.8A10 10 0 0 1 20 19.2"),
            // Airborne: lifted clear of the ground line
            Map.entry("trait.airborne", "F M12 3L18.6 10H14.4V14.6H9.6V10H5.4Z ; S M2.6 19.4H21.4 ; T M6 16.6H9 M15 16.6H18"),
            // Sure-footed: a planted boot
            Map.entry("trait.sure_footed", "F M7 3.6H12.6V11.8L18.6 14.2C19.8 14.7 20.4 15.6 20.4 16.8V17.8H7Z ; S M2.6 20.6H21.4"),
            // Unstoppable
            Map.entry("trait.unstoppable", "=effect.unyielding"),
            // Ramparts: a battlement over its gate
            Map.entry("trait.ramparts", "F M3 20.6V5H7V8.6H10V5H14V8.6H17V5H21V20.6Z ; K M10.2 20.6V15.4A1.8 1.8 0 0 1 13.8 15.4V20.6Z"),
            // Tempered: a crack that has closed
            Map.entry("trait.tempered", "F M12 2.6L19.4 7V17L12 21.4L4.6 17V7Z ; K M12.8 5.4L10.6 11.2L13.4 12.6L11.2 18.6"),
            // Candles: three of them, the middle one tallest
            Map.entry("trait.candles", "F M3.6 12.4H7.6V21H3.6Z M10 9.4H14V21H10Z M16.4 12.4H20.4V21H16.4Z ; F M5.6 6.4C5.6 6.4 7.2 8.6 7.2 9.8A1.6 1.6 0 0 1 4 9.8C4 8.6 5.6 6.4 5.6 6.4Z M12 2.6C12 2.6 13.8 5.2 13.8 6.6A1.8 1.8 0 0 1 10.2 6.6C10.2 5.2 12 2.6 12 2.6Z M18.4 6.4C18.4 6.4 20 8.6 20 9.8A1.6 1.6 0 0 1 16.8 9.8C16.8 8.6 18.4 6.4 18.4 6.4Z"),
            // Consecrated: a ward with a flame on it
            Map.entry("trait.consecrated", "F M12 2.5L20 5.5V11C20 16 16.5 19.8 12 21.5C7.5 19.8 4 16 4 11V5.5Z ; K M12 5.6C12 5.6 15.4 10.2 15.4 12.8A3.4 3.4 0 0 1 8.6 12.8C8.6 10.2 12 5.6 12 5.6Z"),
            // Martyr: one flame, running
            Map.entry("trait.martyr", "F M15 4C15 4 20.6 10.4 20.6 14.2A5.6 5.6 0 0 1 9.4 14.2C9.4 10.4 15 4 15 4Z ; S M2.4 9.6H6.6 M1.6 14H6 M2.4 18.4H7.4"),
            // Crust: plates of rock parted by a seam
            Map.entry("trait.crust", "F M10.6 2.8L4.4 6.2L2.8 13L9 14.4L12.2 9.2Z M13.6 3L19.8 6.6L21.2 12.4L16 13.6L14 9Z M12.8 11.6L15 15.6L20 15.6L16.6 20.6L10.2 21.4L8.6 17Z M6.8 16.2L3.8 15.6L7 20Z"),
            // Stasis: a ward raised where it stands
            Map.entry("trait.stasis", "=effect.resolve"),
            // Frenzy: a broken cell of comb, and a run out of it
            Map.entry("trait.frenzy", "F M8.4 3.4L13.6 6.4V9.2L10.6 10.8L12.2 13.2L8.4 15.4L3.2 12.4V6.4Z ; F M14.8 10.4L22 14.6L14.8 18.8Z M10.4 15.8L15.2 18.6L10.4 21.4Z"),
            Map.entry("trait.amber_shell", "=effect.sealed"),
            // Stepped Back: an empty square between squares held
            Map.entry("trait.stepped_back", "F M3 3H9V9H3Z M15 3H21V9H15Z M3 15H9V21H3Z M15 15H21V21H15Z ; T M9.6 12H14.4"),
            // The Order: a chess knight
            Map.entry("ability.the_order", "F M5.6 21.4V19.2L7.4 17.8C6.6 12.6 7 7.6 11.4 5.4L13.4 2.4L15.4 6.2L19.8 11.2L18.4 13.6L13.8 12.6C15.4 14.6 16.2 16.2 16.4 17.8L18.4 19.2V21.4Z"),
            // Brace
            Map.entry("ability.brace", "F M12 2.5L20 5.5V11C20 16 16.5 19.8 12 21.5C7.5 19.8 4 16 4 11V5.5Z ; K M10.8 6.4H13.2V13.2H10.8Z ; K O12 16.4 1.4"),
            // Bulwark
            Map.entry("ability.bulwark", "F M5.6 2.8H18.4V14.6C18.4 18.2 15.6 20.6 12 21.6C8.4 20.6 5.6 18.2 5.6 14.6Z ; K M11 5.6H13V18.4H11Z M8 10.8H16V12.8H8Z"),
            // Stagger: a Bulwark in two
            Map.entry("ability.stagger", "F M4 2.8H11.2L8.6 8.8L11.8 12.2L9.2 20.6C6 19.2 4 17.2 4 14.6Z ; F M13.8 2.8H20V14.6C20 17.6 17.6 19.8 12.2 21.6L14.6 12.2L11.4 8.8Z"),
            // Shield Wall
            Map.entry("ability.shield_wall", "F M6.4 3.6L10.6 5.2V10.2C10.6 13.6 8.6 15.6 6.4 16.6C4.2 15.6 2.2 13.6 2.2 10.2V5.2Z M17.6 3.6L21.8 5.2V10.2C21.8 13.6 19.8 15.6 17.6 16.6C15.4 15.6 13.4 13.6 13.4 10.2V5.2Z ; K M12 6.2L17.6 8.4V14.4C17.6 18.4 15 20.8 12 22C9 20.8 6.4 18.4 6.4 14.4V8.4Z ; F M12 7.6L16.4 9.4V14.4C16.4 17.6 14.4 19.6 12 20.6C9.6 19.6 7.6 17.6 7.6 14.4V9.4Z"),
            // Guard
            Map.entry("ability.guard", "F M12 2.5L20 5.5V11C20 16 16.5 19.8 12 21.5C7.5 19.8 4 16 4 11V5.5Z ; X M15.2 11.4A3.4 3.4 0 1 1 13.4 8.4 ; K M12.6 6.4L16 7.6L13.6 10.2Z"),
            // Parry
            Map.entry("ability.parry", "=ability.guard"),
            // Panic
            Map.entry("ability.panic", "F M9.6 3.5L16.6 6.2V11.2C16.6 15.6 13.6 19 9.6 20.6C5.6 19 2.6 15.6 2.6 11.2V6.2Z ; F M19.6 3.6C19.6 3.6 21.6 6 21.6 7.4A2 2 0 0 1 17.6 7.4C17.6 6 19.6 3.6 19.6 3.6Z M19.6 11.6C19.6 11.6 21.4 13.8 21.4 15A1.8 1.8 0 0 1 17.8 15C17.8 13.8 19.6 11.6 19.6 11.6Z"),
            // Ectoplasm
            Map.entry("ability.ectoplasm", "F M12 2.5L20 5.5V11C20 16 16.5 19.8 12 21.5C7.5 19.8 4 16 4 11V5.5Z ; K M8.4 16.4V10.4C8.4 8.2 10 6.6 12 6.6C14 6.6 15.6 8.2 15.6 10.4V16.4L14.4 15.2L13.2 16.4L12 15.2L10.8 16.4L9.6 15.2Z ; F O10.6 10.6 0.8 O13.4 10.6 0.8"),
            // Ward
            Map.entry("ability.ward", "S O12 12 9.6 ; F M12 6.4L16.6 8.2V11.4C16.6 14.4 14.6 16.6 12 17.6C9.4 16.6 7.4 14.4 7.4 11.4V8.2Z"),
            // Mend
            Map.entry("ability.mend", "T O12 12 9.4 ; F M10.4 6.4H13.6V10.4H17.6V13.6H13.6V17.6H10.4V13.6H6.4V10.4H10.4Z"),
            // Recover
            Map.entry("ability.recover", "F M6.4 8.4H9.6V12.4H13.6V15.6H9.6V19.6H6.4V15.6H2.4V12.4H6.4Z ; F M19.4 2.6A5 5 0 1 0 21.8 10.6A3.9 3.9 0 1 1 19.4 2.6Z"),
            // Last Rites
            Map.entry("ability.last_rites", "F M5.8 20.6V10C5.8 6.4 8.6 3.4 12 3.4C15.4 3.4 18.2 6.4 18.2 10V20.6Z ; K M10.9 7.6H13.1V10.6H16V12.8H13.1V17.2H10.9V12.8H8V10.6H10.9Z ; T M2.6 21.4H21.4"),
            // Shed Skin
            Map.entry("ability.shed_skin", "F M10.4 7.4H13.6V11.4H17.6V14.6H13.6V18.6H10.4V14.6H6.4V11.4H10.4Z ; F M4.6 2.6L5.5 5.1L8 6L5.5 6.9L4.6 9.4L3.7 6.9L1.2 6L3.7 5.1Z M19.4 2.6L20.1 4.6L22.1 5.3L20.1 6L19.4 8L18.7 6L16.7 5.3L18.7 4.6Z M19.6 16.6L20.3 18.6L22.3 19.3L20.3 20L19.6 22L18.9 20L16.9 19.3L18.9 18.6Z"),
            // Shed Tail: a tail curling to its tip, scraps where it tore
            Map.entry("ability.shed_tail", "F M7.4 12.6C9.6 17.4 15.6 17.2 16.4 11.4C16.8 8 14.6 6.2 12.4 7.4C14 3.4 21.4 4.2 21.4 11.4C21.4 21.4 8.8 23.6 4.2 15.4Z ; F M5.4 8.4L6.4 10.8L4.2 11.2Z M2.6 11.2L3.4 13.4L1.2 13.6Z"),
            // Hunker
            Map.entry("ability.hunker", "F M2.8 17.6C2.8 11 7 6.6 12 6.6C17 6.6 21.2 11 21.2 17.6Z ; K M11 9.4H13V11.6H15.2V13.6H13V15.8H11V13.6H8.8V11.6H11Z ; T M1.8 20.2H22.2"),
            // Frozen Breath: breath curling onto a block of ice
            Map.entry("ability.frozen_breath", "S M2.4 6.6H9.4A2.4 2.4 0 1 0 7.2 3.2 M2.4 11H7.6 M2.4 15.4H6A2.2 2.2 0 1 1 4 18.6 ; F M15.4 7.4L21.6 11V18L15.4 21.6L9.2 18V11Z ; K M15.4 14.4L20.2 11.6 M15.4 14.4V20 M15.4 14.4L10.6 11.6"),
            // Whiteout: a snowflake
            Map.entry("ability.whiteout", "S M12 2.4V21.6 M3.7 7.2L20.3 16.8 M3.7 16.8L20.3 7.2 ; T M9.2 4L12 6.8L14.8 4 M9.2 20L12 17.2L14.8 20 M3.8 11L7.6 9.4L7 5.4 M20.2 13L16.4 14.6L17 18.6 M3.8 13L7.6 14.6L7 18.6 M20.2 11L16.4 9.4L17 5.4"),
            // Bolt
            Map.entry("ability.bolt", "F M9.4 2.6L3.4 12.6H7.6L6 21.4L13.2 10.4H8.8Z ; F M13.6 5.6L20 12L13.6 18.4H10.2L16.6 12L10.2 5.6Z"),
            // Sidestep
            Map.entry("ability.sidestep", "S M2.8 17.6C8 17.6 8.6 8.4 14 8.4H18.6 ; F M21.6 8.4L17.2 4.8V12Z ; T M3.6 21.2H10.4 M6 13.4H2.4"),
            // Second Wind
            Map.entry("ability.second_wind", "S M2.8 8.4H13.8A3 3 0 1 0 10.8 5.4 M2.8 13.2H18.2A3 3 0 1 1 15.2 16.2 M2.8 18H9.8"),
            // Fade
            Map.entry("ability.fade", "S M3 9.6C7 14.6 17 14.6 21 9.6 ; T M6 12.6L4.6 15 M12 14.2V17 M18 12.6L19.4 15 ; F O6 19.6 0.9 O10 20.8 0.8 O14.6 20.4 0.9 O18.6 19.4 0.7"),
            // Shroud
            Map.entry("ability.shroud", "S O12 12 9.6 ; S M6.6 11.2C9 14.2 15 14.2 17.4 11.2 ; T M8.4 13.4L7.4 15 M12 14.4V16.2 M15.6 13.4L16.6 15"),
            // Phase
            Map.entry("ability.phase", "F M12 3C7.6 3 5 6.4 5 10.6V20.6L7.4 18.8L9.8 20.8L12 19Z ; S M12 3C16.4 3 19 6.4 19 10.6V20.6L16.6 18.8L14.2 20.8L12 19 ; K O9 9.8 1.3"),
            Map.entry("ability.veil", "=ability.phase"),
            // Mist: three wisps, one over another
            // Three stretches of three lanes, and the way between them
            Map.entry("trait.restless", "F M2 3.6H10V7.2H2Z M14 10.2H22V13.8H14Z M2 16.8H10V20.4H2Z ; T M11.8 6.6L16 9 M16 15L11.8 17.6"),
            Map.entry("ability.mist", "F M2 7.4Q9 2.6 19 7.4Q9 10.4 2 7.4Z ; F M5 13Q14 8.2 22.4 13Q14 16.2 5 13Z ; F M1.6 18.8Q9 14.4 17.6 18.8Q9 21.8 1.6 18.8Z"),
            // The Haunting: an empty hood standing out of the mist
            Map.entry("ability.haunting", "F M4.6 17.4V10.4L7.4 5L12 1.8L16.6 5L19.4 10.4V17.4Z ; K M8.2 17.4V11L12 5.8L15.8 11V17.4Z ; F M1.4 20.4Q12 16.8 22.6 20.4Q12 23.4 1.4 20.4Z"),
            // Vanish
            Map.entry("ability.vanish", "F O8.6 14.4 4.2 O14.2 11.6 5 O17 16.2 3.6 O11.6 17.4 3.4 ; F M5 3.2L5.7 5.1L7.6 5.8L5.7 6.5L5 8.4L4.3 6.5L2.4 5.8L4.3 5.1Z M19.6 2.2L20.2 3.8L21.8 4.4L20.2 5L19.6 6.6L19 5L17.4 4.4L19 3.8Z"),
            // Reinforce
            Map.entry("ability.reinforce", "F O8 7.2 2.8 ; F M3.2 19.6V15C3.2 12.6 5.4 11 8 11C10.6 11 12.8 12.6 12.8 15V19.6Z ; F M16.9 3.6H19.1V6.9H22.4V9.1H19.1V12.4H16.9V9.1H13.6V6.9H16.9Z"),
            // Swarm
            Map.entry("ability.swarm", "F O6 6.6 1.9 O12.2 4.6 1.7 O18.2 7.4 1.9 O8.4 12.8 1.7 O15 13 2 O4.8 18.4 1.7 O11.2 19 1.9 O18.6 18.4 1.7"),
            // Brood
            Map.entry("ability.brood", "F O12 15.6 4.8 ; F O4.8 6.6 2.2 O12 3.6 2.2 O19.2 6.6 2.2 ; T M8.6 12L6.6 8.6 M12 10.4V6.4 M15.4 12L17.4 8.6"),
            // Bleed: a burning drop shedding three sparks behind it
            Map.entry("ability.bleed", "F M17 3.6C15 7.6 13 10.4 13 13.4A4 4 0 0 0 21 13.4C21 10.4 19 7.6 17 3.6Z ; F O9.6 16.2 1.9 O5.6 16.2 1.7 O2 16.2 1.4"),
            // Split
            Map.entry("ability.split", "F M10.4 4.8A7.2 7.2 0 0 0 10.4 19.2Z ; F M13.6 4.8A7.2 7.2 0 0 1 13.6 19.2Z ; T M3.6 12H1.2 M20.4 12H22.8"),
            // Hatch
            // Pupate
            Map.entry("ability.pupate", "F M12 2.6C16 2.6 17.8 7.4 17.8 12C17.8 16.6 16 21.4 12 21.4C8 21.4 6.2 16.6 6.2 12C6.2 7.4 8 2.6 12 2.6Z ; X M6.8 9.4L17.2 6.8 M6.4 13.6L17.6 11 M7.2 17.8L16.8 15.4"),
            // Gust
            Map.entry("ability.gust", "S M2.6 7.4H13.4A2.8 2.8 0 1 0 10.6 4.6 M2.6 12H17.8 M2.6 16.6H12.2A2.8 2.8 0 1 1 9.4 19.4 ; F M18.4 8.4L22.4 12L18.4 15.6Z"),
            // Bond
            Map.entry("ability.bond", "F O7 7.6 2.8 ; F M2.2 20V15.4C2.2 13 4.4 11.4 7 11.4C9.6 11.4 11.8 13 11.8 15.4V20Z ; D O17 7.6 2.8 ; D M12.2 20V15.4C12.2 13 14.4 11.4 17 11.4C19.6 11.4 21.8 13 21.8 15.4V20Z"),
            // Rewind
            Map.entry("ability.rewind", "S M19.6 12A7.6 7.6 0 1 1 15.2 5.2 ; F M13.6 2.2L19.8 4.6L15 8.8Z ; T M12 8V12.6L14.8 14.4"),
            // Last Ward
            Map.entry("ability.last_ward", "F M5.8 20.6V10C5.8 6.4 8.6 3.4 12 3.4C15.4 3.4 18.2 6.4 18.2 10V20.6Z ; K M12 6.4L16 8V11.4C16 14 14.4 15.8 12 16.8C9.6 15.8 8 14 8 11.4V8Z ; T M2.6 21.4H21.4"),
            // Healing Pool
            Map.entry("ability.healing_pool", "F M2.6 18.6C2.6 16.4 6.8 15 12 15C17.2 15 21.4 16.4 21.4 18.6C21.4 20.8 17.2 22 12 22C6.8 22 2.6 20.8 2.6 18.6Z ; F M10.6 2.6H13.4V6.6H17.4V9.4H13.4V13.4H10.6V9.4H6.6V6.6H10.6Z"),
            // Haste Field
            Map.entry("ability.haste_field", "S O12 12 9.6 ; F M6.4 7.6L11 12L6.4 16.4H8.8L13.4 12L8.8 7.6Z M11.6 7.6L16.2 12L11.6 16.4H14L18.6 12L14 7.6Z"),
            // Ward Mine
            Map.entry("ability.ward_mine", "F O12 14.4 6.4 ; K M12 9.6L15.2 10.8V13.4C15.2 15.2 14 16.6 12 17.4C10 16.6 8.8 15.2 8.8 13.4V10.8Z ; T M12 2.4V5.4 M4.6 5.6L6.6 7.6 M19.4 5.6L17.4 7.6"),
            // Blinding Burst
            Map.entry("ability.blinding_burst", "S M2.6 12C6 7 18 7 21.4 12C18 17 6 17 2.6 12Z ; F O12 12 3 ; T M4.4 4.6L19.6 19.4"),
            // Thunderclap
            Map.entry("ability.thunderclap", "=ability.blinding_burst"),
            // Stone Skin
            Map.entry("ability.stone_skin", "F M12 2.5L20.2 7.2V16.8L12 21.5L3.8 16.8V7.2Z ; X M9.6 6.4L11.4 10L9 13.2L10.8 17.6 M14.6 8.6L13.2 12L15.4 15"),
            // Spell Ward
            Map.entry("ability.spell_ward", "S O12 12 9.6 ; F M12 6.4L16.6 8.2V11.4C16.6 14.4 14.6 16.6 12 17.6C9.4 16.6 7.4 14.4 7.4 11.4V8.2Z ; K M12 8.6L12.8 10.8L15 11.6L12.8 12.4L12 14.6L11.2 12.4L9 11.6L11.2 10.8Z"),
            // Last Stand
            Map.entry("ability.last_stand", "=effect.unyielding"),
            // Eruption: a cone throwing out its core
            Map.entry("ability.eruption", "F M8.8 12.4H15.2L21.6 21.4H2.4Z ; S M12 9.8V2.6 M9 9.4L5.6 4.4 M15 9.4L18.4 4.4"),
            Map.entry("ability.hatch", "F M5.2 14L7.6 12L9.8 14.4L12 11.8L14.2 14.4L16.4 12L18.8 14C18.8 18.2 15.8 21.4 12 21.4C8.2 21.4 5.2 18.2 5.2 14Z ; F M6.6 8.8L8.8 7L11.2 9.4L13.4 7L15.6 8.8C14.8 5 13 2.2 11.2 2.2C9.2 2.2 7.4 4.6 6.6 8.8Z"),
            // Reforge
            Map.entry("ability.reforge", "F M12 2.2C10.4 4.6 8.6 6.6 8.6 8.6A3.4 3.4 0 0 0 15.4 8.6C15.4 6.6 13.6 4.6 12 2.2Z ; F M3 13.2H21V15.6H16.4L18 20.4H6L7.6 15.6H3Z"),
            // Mirror Image
            Map.entry("ability.mirror_image", "F M8.4 3.6L13.2 12L8.4 20.4L3.6 12Z ; S M15.6 3.6L20.4 12L15.6 20.4L10.8 12Z"),
            // Bronze Shell
            Map.entry("ability.bronze_shell", "F M12 2.2L20.6 5.6V11.4C20.6 16.6 16.8 20.4 12 22C7.2 20.4 3.4 16.6 3.4 11.4V5.6Z ; K M12 5.4L17.4 7.6V11.4C17.4 14.8 15 17.4 12 18.6C9 17.4 6.6 14.8 6.6 11.4V7.6Z ; F M12 8.2L14.6 9.4V11.6C14.6 13.4 13.4 14.8 12 15.4C10.6 14.8 9.4 13.4 9.4 11.6V9.4Z"),
            // Oxhide: a figure-eight shield of hide, stitched down its middle
            Map.entry("trait.oxhide", "F O12 6.8 5.2 ; F O12 17.2 5.2 ; F M8.2 8.6H15.8V15.4H8.2Z ; X M12 3.2V20.8"),
            // Topple: a wall with a gap broken through it
            // Open Furnace: a furnace whose door swings open on its fire
            Map.entry("ability.open_furnace", "F M7 3H21V21H7Z ; K M10 8H18V18H10Z ; F O14 14.4 2.4 ; F M2.4 7L8.6 8V18L2.4 19Z"),
            Map.entry("ability.topple", "F M3 4H21V9H3Z ; F M3 15H9V20H3Z ; F M15 15H21V20H15Z ; F M3 10H8L10 14H3Z ; F M21 10H16L14 14H21Z"),
            // Charge
            Map.entry("ability.charge", "F M3 9.6C3 6.4 4.4 4.2 6.6 3.2C5.8 5 6 6.6 7.4 7.6H16.6C18 6.6 18.2 5 17.4 3.2C19.6 4.2 21 6.4 21 9.6C21 13.2 18.6 15.4 16.2 16.2L12 21L7.8 16.2C5.4 15.4 3 13.2 3 9.6Z ; K O9 11 1.2 O15 11 1.2"),
            // Bloodlust
            Map.entry("trait.bloodlust", "F M12 2.4C12 2.4 5.6 9.6 5.6 14.2A6.4 6.4 0 0 0 18.4 14.2C18.4 9.6 12 2.4 12 2.4Z ; K M10.8 10.6H13.2V13.2H15.8V15.6H13.2V18.2H10.8V15.6H8.2V13.2H10.8Z"),
            // Command: a standard raised over the allies near it
            Map.entry("ability.command", "=effect.resolve"),
            // Vengeance: a skull with a dash of speed behind it
            Map.entry("ability.vengeance", "F O12 10 6.5 ; K O9.6 9.6 1.5 M14.4 8.1A1.5 1.5 0 1 1 14.4 11.1A1.5 1.5 0 1 1 14.4 8.1Z ; F M9 15.5H15V20H9Z ; S M2.5 6H5.5 M2 10H4.5 M2.5 14H5.5"),
            // The Champion abilities borrow the pictogram of the ability they grow from
            Map.entry("ability.trailblazer", "=ability.haste_field"),
            Map.entry("ability.wail", "=ability.blinding_burst"),
            Map.entry("ability.cleanse", "=ability.mend"),
            Map.entry("ability.signal_ahead", "=ability.reinforce"),
            Map.entry("ability.molt", "=ability.shed_skin"),
            Map.entry("ability.one_flesh", "=ability.bond"),
            Map.entry("ability.all_to_sand", "=ability.bond"),
            Map.entry("ability.turn_back_time", "=ability.rewind"),
            Map.entry("ability.turn_the_glass", "=ability.rewind"),
            Map.entry("ability.turn_back_the_hour", "=ability.rewind"),
            Map.entry("ability.stand", "=trait.sure_footed"),
            Map.entry("ability.horde", "=ability.reinforce"),
            Map.entry("ability.hardening_pool", "=ability.healing_pool"),
            Map.entry("ability.stone_ward", "=ability.stone_skin"),
            Map.entry("ability.en_garde", "=effect.en_garde"),
            Map.entry("ability.dispel", "=ability.recover"),
            Map.entry("ability.martyr", "F M12 6L17 7.9V11.4C17 14.6 14.8 17 12 18C9.2 17 7 14.6 7 11.4V7.9Z ; T M12 1.4V3.6 M12 20.4V22.6 M2 12H4.2 M19.8 12H22 M4.6 4.6L6.2 6.2 M17.8 17.8L19.4 19.4 M4.6 19.4L6.2 17.8 M17.8 6.2L19.4 4.6"),
            Map.entry("ability.dropped_parcel", "=ability.ward_mine"),
            Map.entry("ability.downpour", "=ability.healing_pool"),
            Map.entry("ability.alarm_pheromone", "=ability.vengeance"),
            Map.entry("ability.death_sting", "=ability.blinding_burst"),
            Map.entry("ability.updraft", "=ability.gust"),
            Map.entry("ability.totality", "=ability.shroud"),
            Map.entry("ability.shatter", "=ability.shield_wall"),
            Map.entry("ability.reap", "=ability.last_rites"),
            Map.entry("ability.frozen_signal", "=ability.reinforce"),
            Map.entry("ability.rime", "=ability.ectoplasm"),
            Map.entry("ability.brittle", "=trait.crumble"),
            Map.entry("ability.torpor", "=trait.regeneration"),
            // The bosses' own, some of which borrow one too
            // Ablution: a lotus on still water
            Map.entry("ability.ablution", "F M12 2.6C15.2 6.4 15.2 11 12 15.6C8.8 11 8.8 6.4 12 2.6Z M3.4 6.8C7 7.8 9.6 10.6 10.2 15.6C6 14.6 3.4 11.6 3.4 6.8Z M20.6 6.8C17 7.8 14.4 10.6 13.8 15.6C18 14.6 20.6 11.6 20.6 6.8Z ; S M3 18.2C7.4 21.6 16.6 21.6 21 18.2"),
            Map.entry("ability.lifeline", "=ability.mend"),
            Map.entry("ability.kinstone", "=ability.stone_skin"),
            // Crossed Blades
            Map.entry("ability.crossed_blades", "S M4 4L20 20 M20 4L4 20 ; F M2.4 16.2L7.8 21.6L6 22.4L1.6 18Z M21.6 16.2L16.2 21.6L18 22.4L22.4 18Z"),
            // The Cut: a tower parted by one slash
            Map.entry("ability.the_cut", "F M6.4 3.4H9.4V5.8H10.8V3.4H13.2V5.8H14.6V3.4H17.6V8.2L6.4 13.6Z M17.6 12.2V20.6H6.4V17.6Z ; S M2.4 18.6L21.6 8.2"),
            // Absolution: a flame throwing light off all round
            Map.entry("ability.absolution", "F M12 5.4C12 5.4 16.4 11 16.4 14A4.4 4.4 0 0 1 7.6 14C7.6 11 12 5.4 12 5.4Z ; T M12 0.8V2.8 M3.4 4.6L5 6.2 M20.6 4.6L19 6.2 M1.6 13H3.8 M20.2 13H22.4 M4.6 20.6L6.4 19 M19.4 20.6L17.6 19"),
            Map.entry("ability.divine_shield", "=trait.consecrated"),
            Map.entry("ability.last_prayer", "=effect.kneeling"),
            Map.entry("ability.amber_seal", "=effect.sealed"),
            // The March: a tolling bell
            Map.entry("ability.march", "F M12 2.6C15.8 2.6 17.6 5.6 17.6 9.4C17.6 13.4 18.6 15 20.4 16.8H3.6C5.4 15 6.4 13.4 6.4 9.4C6.4 5.6 8.2 2.6 12 2.6Z ; F O12 19.6 2"),
            Map.entry("ability.retinue", "=ability.march"),
            Map.entry("ability.last_mile", "=effect.sprinting"),
            // Blackout: a lamp struck out
            Map.entry("ability.blackout", "F M9.4 18.4H14.6V21.4H9.4Z M12 2.6C16 2.6 18.6 5.4 18.6 9C18.6 12 16.6 13.6 15.4 16.8H8.6C7.4 13.6 5.4 12 5.4 9C5.4 5.4 8 2.6 12 2.6Z ; S M2.6 3.4L21.4 20.6"),
            // Signals: a mast of lamps
            Map.entry("ability.signals", "S M12 6.4V21.6 M6.4 6.4H17.6 M8.2 21.6L12 14L15.8 21.6 ; F O4.6 6.4 2.8 ; F O19.4 6.4 2.8 ; F O12 4.4 2.8"),
            Map.entry("ability.bereft", "=effect.dazed"),
            Map.entry("ability.bedrock", "=ability.stone_skin"),
            Map.entry("ability.rockslide", "=effect.sprinting"),
            Map.entry("ability.overgrowth", "=trait.regeneration"),
            // Shared faith: a lantern
            Map.entry("trait.shared_faith", "F M7 4.6H17L20 10L16.6 20.6H7.4L4 10Z ; K M12 8.4L15 13L12 17.4L9 13Z"),
            // Beaten track: a line run between two flags, broken once
            Map.entry("trait.beaten_track", "F M2.4 10.4H9.6V13.6H2.4Z M14.4 10.4H21.6V13.6H14.4Z ; T M4 5.4H9 M15 5.4H20 M4 18.6H9 M15 18.6H20"),
            // Own shadow: one runner's hood, and the same one hollow before it
            Map.entry("ability.own_shadow", "F M2 19.6C2 12 3.6 6 7.4 6C11.2 6 12.4 12 12.4 19.6Z ; T M15 6.4C18.8 5.4 21.6 11.4 21.6 19.4H15.6"),
            // Hardened: a plate with two chevrons up it
            Map.entry("trait.hardened", "F M12 2.6L19.4 7V17L12 21.4L4.6 17V7Z ; K M7.8 12L12 7.8L16.2 12 M7.8 17L12 12.8L16.2 17"),
            // Procession: three pilgrims, one behind the other
            Map.entry("trait.procession", "F M1.6 19.6C1.6 14.6 2.6 12 4.8 12C7 12 8 14.6 8 19.6Z M8.8 19.6C8.8 13 10 9.6 12 9.6C14 9.6 15.2 13 15.2 19.6Z M16 19.6C16 10.6 17.2 5.6 19.2 5.6C21.2 5.6 22.4 10.6 22.4 19.6Z"),
            Map.entry("trait.in_step", "=trait.procession"),
            // Pavise: a square shield of four fields, two of them dark
            Map.entry("trait.pavise", "F M4 2.6H20V21.4H4Z ; K M6.4 5H11.2V11.2H6.4Z M12.8 12.8H17.6V19H12.8Z"),
            // Formation: one in the middle, two each way along one line
            Map.entry("ability.formation", "F M12 6.4L17.6 12L12 17.6L6.4 12Z ; F O2.8 4.4 1.9 ; F O2.8 19.6 1.9 ; F O21.2 4.4 1.9 ; F O21.2 19.6 1.9"));

    private EnemyTermPictograms() {
    }
}
