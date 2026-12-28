package td.ui.paint;

import java.util.List;
import java.util.Map;

/**
 * Enemy affixes, keyed by {@code Affix.key()}. Each spec is {@link Pictogram#parse} input. Bold and few-layered: a pip
 * over an enemy is the smallest place a pictogram is drawn.
 */
final class AffixPictograms {

    static final List<Map.Entry<String, String>> SPECS = List.of(
            // Huge: a body beside a small one
            Map.entry("affix.huge", "F O14.6 11.4 7.6 ; F O4.6 18.8 2.4"),
            // Exalted: a crown
            Map.entry("affix.exalted", "F M2.6 19L3.8 6.6L8.6 11.6L12 4L15.4 11.6L20.2 6.6L21.4 19Z"),
            // Armored: a breastplate
            Map.entry("affix.armored", "F M4 4.4L8.2 3C9.6 5.2 14.4 5.2 15.8 3L20 4.4L19 10.4C19 15.8 16.2 19.6 12 21.2C7.8 19.6 5 15.8 5 10.4Z ; X M12 7.4V17.8"),
            // Agile: a shot through where it stood
            Map.entry("affix.agile", "=trait.skittish"),
            // Resistant: a breastplate with a star cut into it
            Map.entry("affix.resistant", "F M4 4.4L8.2 3C9.6 5.2 14.4 5.2 15.8 3L20 4.4L19 10.4C19 15.8 16.2 19.6 12 21.2C7.8 19.6 5 15.8 5 10.4Z ; X M12 8L13.2 11.2L16.4 11.4L13.9 13.4L14.8 16.6L12 14.8L9.2 16.6L10.1 13.4L7.6 11.4L10.8 11.2Z"),
            // Insulated: a plate with a wave across it
            Map.entry("affix.insulated", "F M12 2.5L20 5.5V11C20 16 16.5 19.8 12 21.5C7.5 19.8 4 16 4 11V5.5Z ; X M5.4 12C7.4 9.6 9.2 9.6 12 12C14.8 14.4 16.6 14.4 18.6 12"),
            // Resilient: a ring that a blow glances off
            Map.entry("affix.resilient", "S O12 12 7.6 ; F M12 7.2L13.6 10.4L16.8 12L13.6 13.6L12 16.8L10.4 13.6L7.2 12L10.4 10.4Z"),
            // Stubborn: a heavy block set on the ground
            Map.entry("affix.stubborn", "F M4.4 9.2H19.6V19.6H4.4Z ; F M2 20.6H22V22.4H2Z ; X M8.4 9.2V5.2H15.6V9.2"),
            // Blessed: a halo over a body
            Map.entry("affix.blessed", "S O12 4.8 3.4 ; F M5.6 21.4C5.6 14.4 8.4 11 12 11C15.6 11 18.4 14.4 18.4 21.4Z"),
            // Fast: two chevrons forward
            Map.entry("affix.fast", "F M3 4H8.6L16.6 12L8.6 20H3L11 12Z ; D M11 4H16.6L24 12L16.6 20H11L18.4 12Z"),
            // Tough: a heart
            Map.entry("affix.tough", "F M12 21L3.6 12.6C1.2 10.2 1.6 6 4.8 4.6C7.4 3.4 10 4.6 12 7C14 4.6 16.6 3.4 19.2 4.6C22.4 6 22.8 10.2 20.4 12.6Z"),
            // Invisible: never seen
            Map.entry("affix.invisible", "=effect.invisible"),
            // Enraged: faster the more it is hurt
            Map.entry("affix.enraged", "=trait.adrenaline"),
            // Blinding: what it leaves as it dies
            Map.entry("affix.blinding", "=ability.blinding_burst"),
            // United: tougher in a pack
            Map.entry("affix.united", "=trait.hivemind"),
            // Following: keeps its place behind another
            Map.entry("affix.following", "=trait.in_step"),
            // Adapting: settles on whatever hits it most
            Map.entry("affix.adapting", "=trait.adaptation"),
            // Iron: an ingot
            Map.entry("affix.iron", "F M2.4 17.6L6.4 8.4H17.6L21.6 17.6Z ; X M6.6 14.2H17.4"),
            // Holy: a sun's rays
            Map.entry("affix.holy", "F O12 12 4.2 ; F M11 1.6H13V5.4H11Z M11 18.6H13V22.4H11Z M1.6 11H5.4V13H1.6Z M18.6 11H22.4V13H18.6Z M4 5.4L5.4 4L8.2 6.8L6.8 8.2Z M15.8 17.2L17.2 15.8L20 18.6L18.6 20Z M4 18.6L6.8 15.8L8.2 17.2L5.4 20Z M15.8 6.8L18.6 4L20 5.4L17.2 8.2Z"),
            // Stone: a rock
            Map.entry("affix.stone", "F M3 17.4L6.2 8.2L12.4 4.6L19.4 7.8L21.4 16.2L15.6 20.6H7.4Z ; X M8.6 10.8L12.6 13.4L16.4 11"),
            // Hardy: a gnarled trunk
            Map.entry("affix.hardy", "F M9.4 21.6V13.6C7.2 12.6 5 10.4 4.6 6.6L7 6.2C7.4 8.6 8.6 10.2 10 10.8V2.4H14V10.8C15.4 10.2 16.6 8.6 17 6.2L19.4 6.6C19 10.4 16.8 12.6 14.6 13.6V21.6Z"),
            // Slippery: a drop
            Map.entry("affix.slippery", "F M12 2.4C12 2.4 19 10.6 19 15A7 7 0 0 1 5 15C5 10.6 12 2.4 12 2.4Z ; X M9 15.6A3 3 0 0 0 12 18.6"),
            // Dark: a crescent moon
            Map.entry("affix.dark", "F M15.4 2.8A9.4 9.4 0 1 0 21.2 16.4A7.6 7.6 0 1 1 15.4 2.8Z"),
            // Wild: a claw's three scratches
            Map.entry("affix.wild", "F M5.2 3.4L8 3L10.6 20.6L7.8 21Z M10.6 2.6H13.4L13.4 21.4H10.6Z M16 3L18.8 3.4L16.2 21L13.4 20.6Z"),
            // Regenerating: health coming back
            Map.entry("affix.regenerating", "=trait.regeneration"),
            // Shielded: a shield's outline
            Map.entry("affix.shielded", "S M12 3.2L19 5.9V11C19 15.6 16 19 12 20.6C8 19 5 15.6 5 11V5.9Z"),
            // Rotting: a block crumbling away
            Map.entry("affix.rotting", "=trait.crumble"),
            // Commanding: a banner
            Map.entry("affix.commanding", "F M4.6 2.4H7.2V21.6H4.6Z M7.2 3.4H20.6L17 8.2L20.6 13H7.2Z"),
            // Screaming: allies hurried on
            Map.entry("affix.screaming", "F M1.6 4H6.4L14.4 12L6.4 20H1.6L9.6 12Z M9.6 4H14.4L22.4 12L14.4 20H9.6L17.6 12Z"),
            // Warding: shields raised for the allies around it
            Map.entry("affix.warding", "=ability.shield_wall"),
            // Healing: a cross
            Map.entry("affix.healing", "=ability.mend"),
            // Jamming: a broadcast that jams the towers around it
            Map.entry("affix.jamming", "=trait.jam"),
            // Taunting: a target
            Map.entry("affix.taunting", "S O12 12 8.4 ; F O12 12 3.6"),
            // Frostproof: an ice cube struck through
            Map.entry("affix.frostproof", "D M12 2.8L20.2 7.4L12 12L3.8 7.4Z ; S M12 2.8L20.2 7.4V16.6L12 21.2L3.8 16.6V7.4Z M3.8 7.4L12 12L20.2 7.4 M12 12V21.2 ; X M3.4 20.6L20.6 3.4 ; S M3.4 20.6L20.6 3.4"),
            // Dazeproof: the daze's stars struck through
            Map.entry("affix.dazeproof", "T M3 13A9 4.2 0 1 0 21 13A9 4.2 0 1 0 3 13Z ; F M6 8.3L6.9 10.6L9.2 11.5L6.9 12.4L6 14.7L5.1 12.4L2.8 11.5L5.1 10.6Z ; F M13 3.6L14.1 6.4L16.9 7.5L14.1 8.6L13 11.4L11.9 8.6L9.1 7.5L11.9 6.4Z ; F M18.6 14L19.4 15.9L21.3 16.7L19.4 17.5L18.6 19.4L17.8 17.5L15.9 16.7L17.8 15.9Z ; X M3.4 20.6L20.6 3.4 ; S M3.4 20.6L20.6 3.4"),
            // Poisonproof: a flask struck through
            Map.entry("affix.poisonproof", "S M9.5 2.8H14.5 M10.5 2.8V9L5.2 17.6C4.2 19.4 5.4 21.2 7.4 21.2H16.6C18.6 21.2 19.8 19.4 18.8 17.6L13.5 9V2.8 ; F M7.6 15H16.4L18.8 18.4C19.4 19.8 18.4 21.2 16.6 21.2H7.4C5.6 21.2 4.6 19.8 5.2 18.4Z ; F O10.5 11.8 1.1 O13.4 9.4 0.8 ; X M3.4 20.6L20.6 3.4 ; S M3.4 20.6L20.6 3.4"),
            // Bleedproof: drops struck through
            Map.entry("affix.bleedproof", "F M9.6 2.6C9.6 2.6 15.8 9.8 15.8 14.2A6.2 6.2 0 0 1 3.4 14.2C3.4 9.8 9.6 2.6 9.6 2.6Z ; F M18.2 11.4C18.2 11.4 21.4 15 21.4 17.2A3.2 3.2 0 0 1 15 17.2C15 15 18.2 11.4 18.2 11.4Z ; X M3.4 20.6L20.6 3.4 ; S M3.4 20.6L20.6 3.4"),
            // Hexproof: a skull struck through
            Map.entry("affix.hexproof", "F M12 2.6C7.2 2.6 4 6.2 4 10.4C4 13.2 5.4 15.2 7.4 16.2V19.6C7.4 20.4 8 21.2 9 21.2H15C16 21.2 16.6 20.4 16.6 19.6V16.2C18.6 15.2 20 13.2 20 10.4C20 6.2 16.8 2.6 12 2.6Z ; K O8.9 11 2.1 ; K O15.1 11 2.1 ; K M12 13.6L13.3 16H10.7Z ; X M10.6 18.4V21.2 M13.4 18.4V21.2 ; X M3.4 20.6L20.6 3.4 ; S M3.4 20.6L20.6 3.4"),
            // Unbreakable: a split plate struck through
            Map.entry("affix.unbreakable", "F M10.6 2.9L3.8 5.6V11C3.8 15.6 6.6 19.3 10.6 21L9.2 15.4L11.2 11.4L9.6 7.3Z ; F M13.4 3.6L20.2 6.3V11.7C20.2 16.3 17.4 20 13.4 21.7L12.4 15.9L14.4 11.9L12.8 7.8Z ; X M3.4 20.6L20.6 3.4 ; S M3.4 20.6L20.6 3.4"),
            // Plated: a shield in plates
            Map.entry("affix.plated", "F M12 2.5L20 5.5V11C20 16 16.5 19.8 12 21.5C7.5 19.8 4 16 4 11V5.5Z ; X M4.8 9.2H19.2 M5.6 14.6H18.4"),
            // Fireproof: a flame struck through
            Map.entry("affix.fireproof", "E M12 2C12 2 19.5 8 19.5 14.2A7.5 7.5 0 0 1 4.5 14.2C4.5 10.8 6.6 8.6 8.2 7.2C8.6 9.6 9.8 11 11 11.4C10.4 8.2 10.9 4.8 12 2Z M12 12.6C13.6 14.2 14.6 15.6 14.6 17.1A2.6 2.6 0 0 1 9.4 17.1C9.4 15.6 10.4 14.2 12 12.6Z ; X M3.4 20.6L20.6 3.4 ; S M3.4 20.6L20.6 3.4"),
            // Unstoppable: a ram's charge
            Map.entry("affix.unstoppable", "F M2.4 8.4H12.6V4L21.6 12L12.6 20V15.6H2.4Z"),
            // Poor: half a coin
            Map.entry("affix.poor", "F M11 2.2A9.8 9.8 0 0 0 11 21.8Z ; D M13 2.2A9.8 9.8 0 0 1 13 21.8Z"),
            // Rich: a pile of coins
            Map.entry("affix.rich", "F O7 16.4 5.2 ; X O7 16.4 3.2 ; F O17 16.4 5.2 ; X O17 16.4 3.2 ; F O12 7.6 5.2 ; X O12 7.6 3.2"));

    private AffixPictograms() {
    }
}
