package td.ui.paint;

import java.util.List;
import java.util.Map;

/** The effect kinds, keyed by {@code EffectKind.key()}. Each spec is {@link Pictogram#parse} input; "=key" reuses another pictogram. */
final class EffectPictograms {

    static final List<Map.Entry<String, String>> SPECS = List.of(
            // Chill
            Map.entry("effect.chill", "S M12 2.5V21.5 M3.77 7.25L20.23 16.75 M3.77 16.75L20.23 7.25 ; T M10.16 3.66L12 5.5L13.84 3.66 M10.16 20.34L12 18.5L13.84 20.34 M18.3 17.76L17.63 15.25L20.14 14.58 M5.7 6.24L6.37 8.75L3.86 9.42 M18.3 6.24L17.63 8.75L20.14 9.42 M3.86 14.58L6.37 15.25L5.7 17.76"),
            // Burn
            Map.entry("effect.burn", "E M12 2C12 2 19.5 8 19.5 14.2A7.5 7.5 0 0 1 4.5 14.2C4.5 10.8 6.6 8.6 8.2 7.2C8.6 9.6 9.8 11 11 11.4C10.4 8.2 10.9 4.8 12 2Z M12 12.6C13.6 14.2 14.6 15.6 14.6 17.1A2.6 2.6 0 0 1 9.4 17.1C9.4 15.6 10.4 14.2 12 12.6Z"),
            // Freeze
            Map.entry("effect.freeze", "D M12 2.8L20.2 7.4L12 12L3.8 7.4Z ; S M12 2.8L20.2 7.4V16.6L12 21.2L3.8 16.6V7.4Z M3.8 7.4L12 12L20.2 7.4 M12 12V21.2 ; T M6.4 12.6V15.4 M8.6 13.8V16.6"),
            // Shield
            Map.entry("effect.shield", "F M12 2.5L20 5.5V11C20 16 16.5 19.8 12 21.5C7.5 19.8 4 16 4 11V5.5Z ; K M12 5.2L17.6 7.3V11C17.6 14.6 15.4 17.6 12 19Z ; D M12 5.2L17.6 7.3V11C17.6 14.6 15.4 17.6 12 19Z"),
            // Invisibility
            Map.entry("effect.invisible", "S M3 10.5C7 15.5 17 15.5 21 10.5 ; S M6 13.6L4.4 16.2 M12 15.2V18.3 M18 13.6L19.6 16.2"),
            // Heal
            Map.entry("effect.heal", "F M9.5 3H14.5V9.5H21V14.5H14.5V21H9.5V14.5H3V9.5H9.5Z"),
            // Vulnerable
            Map.entry("effect.vulnerable", "F M12 20.8C5 15.8 2.5 11.6 2.5 8.4A4.9 4.9 0 0 1 12 6.6A4.9 4.9 0 0 1 21.5 8.4C21.5 11.6 19 15.8 12 20.8Z ; X M12.2 6.4L10.4 10.4L13.6 13L11.4 17.4"),
            // Reveal
            Map.entry("effect.revealed", "S M2.5 12C6 6.2 18 6.2 21.5 12C18 17.8 6 17.8 2.5 12Z ; F O12 12 3.2"),
            // Poison
            Map.entry("effect.poison", "S M9.5 2.8H14.5 M10.5 2.8V9L5.2 17.6C4.2 19.4 5.4 21.2 7.4 21.2H16.6C18.6 21.2 19.8 19.4 18.8 17.6L13.5 9V2.8 ; F M7.6 15H16.4L18.8 18.4C19.4 19.8 18.4 21.2 16.6 21.2H7.4C5.6 21.2 4.6 19.8 5.2 18.4Z ; F O10.5 11.8 1.1 O13.4 9.4 0.8"),
            // Radiation
            Map.entry("effect.irradiated", "F M7.2 3.7L9.5 2.7L12 2.4L14.5 2.7L16.8 3.7L13.6 9.2L10.4 9.2Z ; F M21.6 12L21.3 14.5L20.3 16.8L18.8 18.8L16.8 20.3L13.6 14.8L15.2 12Z ; F M7.2 20.3L5.2 18.8L3.7 16.8L2.7 14.5L2.4 12L8.8 12L10.4 14.8Z ; F O12 12 1.9"),
            // Scorch
            Map.entry("effect.scorched", "S M6.5 21C4.5 17.5 8.5 15.5 6.5 12C5.5 10.2 6 8 7.5 6.5 M12 21C10 17.5 14 15 12 11C11 9 11.5 6 13 3.5 M17.5 21C15.5 17.5 19.5 15.5 17.5 12C16.5 10.2 17 8 18.5 6.5"),
            // Sicken
            Map.entry("effect.sickened", "F O8 16.5 4.5 ; F O15.5 9.5 3.2 ; F O18.3 17.6 2.1 ; F O10.4 5.2 1.5 ; K O6.6 15 1.2 ; K O14.6 8.6 0.8"),
            // Sunder
            Map.entry("effect.sundered", "F M10.6 2.9L3.8 5.6V11C3.8 15.6 6.6 19.3 10.6 21L9.2 15.4L11.2 11.4L9.6 7.3Z ; F M13.4 3.6L20.2 6.3V11.7C20.2 16.3 17.4 20 13.4 21.7L12.4 15.9L14.4 11.9L12.8 7.8Z"),
            // Expose
            Map.entry("effect.exposed", "S O10.4 13.6 7.2 ; K M17 0L19.2 4.8L24 7L19.2 9.2L17 14L14.8 9.2L10 7L14.8 4.8Z ; F M17 1.6L18.5 5.5L22.4 7L18.5 8.5L17 12.4L15.5 8.5L11.6 7L15.5 5.5Z"),
            // Priority
            Map.entry("effect.priority", "S O12 12 6.8 ; S M12 2.2V6.6 M12 17.4V21.8 M2.2 12H6.6 M17.4 12H21.8 ; F O12 12 2"),
            // Daze
            Map.entry("effect.dazed", "T M3 13A9 4.2 0 1 0 21 13A9 4.2 0 1 0 3 13Z ; F M6 8.3L6.9 10.6L9.2 11.5L6.9 12.4L6 14.7L5.1 12.4L2.8 11.5L5.1 10.6Z ; F M13 3.6L14.1 6.4L16.9 7.5L14.1 8.6L13 11.4L11.9 8.6L9.1 7.5L11.9 6.4Z ; F M18.6 14L19.4 15.9L21.3 16.7L19.4 17.5L18.6 19.4L17.8 17.5L15.9 16.7L17.8 15.9Z"),
            // Doom
            Map.entry("effect.doom", "F M12 2.6C7.2 2.6 4 6.2 4 10.4C4 13.2 5.4 15.2 7.4 16.2V19.6C7.4 20.4 8 21.2 9 21.2H15C16 21.2 16.6 20.4 16.6 19.6V16.2C18.6 15.2 20 13.2 20 10.4C20 6.2 16.8 2.6 12 2.6Z ; K O8.9 11 2.1 ; K O15.1 11 2.1 ; K M12 13.6L13.3 16H10.7Z ; X M10.6 18.4V21.2 M13.4 18.4V21.2"),
            // Blight
            Map.entry("effect.blight", "F M4.5 19.5C4.5 10 10 4 20 3.5C20 13.5 14 19.5 4.5 19.5Z ; X M4.5 19.5L15.2 8.8 ; K O15.2 13.4 1.5 ; K O10.4 16.2 1.1 ; K O16.6 7.2 0.9"),
            // Backlash
            Map.entry("effect.backlash", "S M18.6 9.4A7.2 7.2 0 0 0 5.6 8.2 M5.4 14.6A7.2 7.2 0 0 0 18.4 15.8 ; F M3.4 5.4L5.2 11L9.6 7.4Z M20.6 18.6L18.8 13L14.4 16.6Z"),
            // Effigy
            Map.entry("effect.effigy", "F O12 5.2 3.2 ; F M3.8 9.2H20.2V12.6H15V15.4L16 21.2H13.2L12 17L10.8 21.2H8L9 15.4V12.6H3.8Z ; X M10.6 13L13.4 15.8 M13.4 13L10.6 15.8"),
            // Silence
            Map.entry("effect.silenced", "S M4.5 4.5H19.5A1.5 1.5 0 0 1 21 6V14.5A1.5 1.5 0 0 1 19.5 16H11.5L7 20V16H4.5A1.5 1.5 0 0 1 3 14.5V6A1.5 1.5 0 0 1 4.5 4.5Z ; F M7 9H17V11.6H7Z"),
            // Anchor
            Map.entry("effect.anchored", "S O12 4.4 2 ; S M12 6.4V20.6 M8.4 9.6H15.6 M4.8 14C5.6 18.2 8.8 20.6 12 20.6C15.2 20.6 18.4 18.2 19.2 14 ; F M2.6 15.6L4.6 12L7 15.2Z M21.4 15.6L19.4 12L17 15.2Z"),
            // Unravel
            Map.entry("effect.unraveled", "S O12 10 7 ; T M5.6 7C8.8 9.4 14.6 9.6 18.6 7.2 M5.2 12.4C9 14.2 14.8 14 18.8 11.8 M8.8 3.8C10.6 7.6 11 12.6 9.6 16.6 ; S M7.6 15.4C5.8 18.4 8.6 20.8 12 20.2C15.2 19.6 17.4 21.4 21.2 20.6"),
            // Toll
            Map.entry("effect.toll", "F M12 3.2C8.4 3.2 6.2 6.2 6.2 9.6V14L4 16.8V17.6H20V16.8L17.8 14V9.6C17.8 6.2 15.6 3.2 12 3.2Z ; F O12 19.6 2.2 ; S M12 3.2V1.8"),
            // Drag
            Map.entry("effect.dragged", "S M8.6 9.6V7.6A3.4 3.4 0 0 1 15.4 7.6V9.6 ; F M12 9C16.4 9 19.4 12.4 19.4 16.2C19.4 18.4 18.2 20.6 16.2 20.6H7.8C5.8 20.6 4.6 18.4 4.6 16.2C4.6 12.4 7.6 9 12 9Z"),
            // Dead Zone
            // Wither: a drooping leaf
            Map.entry("effect.withered", "F M12 3.6C16.8 6.4 18.4 11.6 15.2 16C13.6 18.2 11.8 19 10 19.2C8.6 14.6 9 8.4 12 3.6Z ; S M10 19.2C9.4 20.6 8.4 21.4 7 21.8"),
            // Ages: rings within rings, as a tree's years
            Map.entry("effect.ages", "S O12 12 9 ; S O12 12 5.4 ; F O12 12 2"),
            // Ambered: feet stuck in a puddle that draws threads up after them
            Map.entry("effect.ambered", "F M8.4 2.8H15.6V11.4L19.6 13.2V16H8.4Z ; F M2.4 18.4C2.4 16.4 5 16 6 14C6.6 12.8 8 12.8 8.2 14.2L8.6 17H14.4L15 17.2L20 17C21.4 16.8 21.8 17.6 21.8 18.6C21.8 20.6 17.4 21.6 12 21.6C6.6 21.6 2.4 20.6 2.4 18.4Z"),
            // Wet: a head with water running down it, a drop off it
            Map.entry("effect.wet", "S O12 13.4 7 ; F M4.2 13C4.2 7.4 7.6 4.6 12 4.6C16.4 4.6 19.8 7.4 19.8 13V16.2C19.8 17.8 17.4 17.8 17.4 16.2V13C17.4 11.8 15.6 11.8 15.6 13V13.6C15.6 14.8 13.4 14.8 13.4 13.6V12.4C13.4 11.2 11 11.2 11 12.4V17C11 18.8 8.4 18.8 8.4 17V13C8.4 11.8 6.6 11.8 6.6 13V14.4C6.6 15.8 4.2 15.8 4.2 14.4Z ; F M20.6 17.6C20.6 17.6 22.4 20 22.4 21.2A1.8 1.8 0 0 1 18.8 21.2C18.8 20 20.6 17.6 20.6 17.6Z"),
            Map.entry("effect.dead_zone", "S O12 12 9.2 ; S M3.6 12.6H7.4L9 8.6L11 16L12.6 12.6H20.4"),
            // Crack
            Map.entry("effect.cracked", "F M5 4H19A1.5 1.5 0 0 1 20.5 5.5V18.5A1.5 1.5 0 0 1 19 20H5A1.5 1.5 0 0 1 3.5 18.5V5.5A1.5 1.5 0 0 1 5 4Z ; K O6.6 7.1 1 O17.4 7.1 1 O6.6 16.9 1 O17.4 16.9 1 ; X M12.4 4L10.4 9L13.8 12.2L11 16.6L12.2 20"),
            Map.entry("effect.singed", "S M5 4H19A1.5 1.5 0 0 1 20.5 5.5V18.5A1.5 1.5 0 0 1 19 20H5A1.5 1.5 0 0 1 3.5 18.5V5.5A1.5 1.5 0 0 1 5 4Z ; F M12 6.8C12 6.8 16.65 10.52 16.65 14.36A4.65 4.65 0 0 1 7.35 14.36C7.35 12.26 8.65 10.89 9.64 10.02C9.89 11.51 10.64 12.38 11.38 12.63C11.01 10.64 11.32 8.54 12 6.8Z"),
            // Tar
            Map.entry("effect.tarred", "F M12 5.4C14 5.4 14.6 7.6 16.4 7.4C18.6 7.2 20.4 8.8 19.4 11C18.8 12.4 20.6 13.4 20 15.4C19.4 17.4 17.2 17 16 18.2C14.6 19.8 13 20.4 11.6 19.4C10.2 18.4 8.4 19.8 6.8 18.4C5.2 17 6.6 15.2 5.4 14C4 12.6 4.4 10.4 6.4 9.8C8 9.4 7.8 7.4 9.4 6.4C10.2 5.8 11 5.4 12 5.4Z ; F O4 5 1.6 O20.6 4.6 1.2 O21.2 19.8 1.4 ; K O13.6 11.4 1.4"),
            // Bleed
            Map.entry("effect.bleeding", "F M9.6 2.6C9.6 2.6 15.8 9.8 15.8 14.2A6.2 6.2 0 0 1 3.4 14.2C3.4 9.8 9.6 2.6 9.6 2.6Z ; F M18.2 11.4C18.2 11.4 21.4 15 21.4 17.2A3.2 3.2 0 0 1 15 17.2C15 15 18.2 11.4 18.2 11.4Z"),
            // Soulfire
            Map.entry("effect.soulfire", "S M12 2.6C12 2.6 19 8.4 19 14.4A7 7 0 0 1 5 14.4C5 11 7 8.9 8.5 7.6C9 9.8 10 11 11.2 11.4C10.6 8.4 11 5 12 2.6Z ; F O12 15.6 2.6"),
            // Sprint
            Map.entry("effect.sprinting", "F M8.4 5.6L14.8 12L8.4 18.4H4.6L11 12L4.6 5.6Z M15 5.6L21.4 12L15 18.4H11.2L17.6 12L11.2 5.6Z"),
            // Spellproof
            Map.entry("effect.spellproof", "S M12 3.2L19 5.9V11C19 15.6 16 19 12 20.6C8 19 5 15.6 5 11V5.9Z ; F M12 6.8L13.1 10.6L16.8 11.6L13.1 12.6L12 16.4L10.9 12.6L7.2 11.6L10.9 10.6Z"),
            // Unyielding
            Map.entry("effect.unyielding", "F M12 2.5L20 6V12C20 16.8 16.6 20.2 12 21.8C7.4 20.2 4 16.8 4 12V6Z ; K M12 6.2L16.4 11.2H13.6V17.4H10.4V11.2H7.6Z"),
            // Resolve
            Map.entry("effect.resolve", "S M6 2.5V21.5 ; F M6.8 3.5H19.5L16.4 8L19.5 12.5H6.8Z"),
            // Kneel: a figure on one knee, its sword planted before it
            Map.entry("effect.kneeling", "F O9.6 5 2.6 ; F M7.4 8.6H12.4L13.4 15.4H17V18.2H10.8L10 15L8.6 21H4.4L6.4 15Z ; S M19.6 6.6V21.4 M17.2 9.6H22"),
            // Seal: a cell of comb, something curled inside it
            Map.entry("effect.sealed", "F M12 2.4L20.4 7.2V16.8L12 21.6L3.6 16.8V7.2Z ; K M12 7.4C14.6 7.4 15.8 9.6 15.2 12.2C14.6 14.8 12.4 16.8 10.2 16.4C8.4 16 8.2 14 9.6 13C11 12 12.8 12.6 12.6 10.6C12.4 9.4 11.2 9 10.4 9.4C10.6 8.2 11.2 7.4 12 7.4Z"),
            // En Garde: a rapier
            Map.entry("effect.en_garde", "S M6.2 17.8L20.5 3.5 M3.6 15.2L8.8 20.4 M6.2 17.8L3.8 20.2 ; F O3.2 20.8 1.4"),
            // Haste
            Map.entry("effect.hastened", "F M4 5.6L9.4 12L4 18.4H6.6L12 12L6.6 5.6Z M10 5.6L15.4 12L10 18.4H12.6L18 12L12.6 5.6Z M16 5.6L21.4 12L16 18.4H18.6L24 12L18.6 5.6Z"));

    private EffectPictograms() {
    }
}
