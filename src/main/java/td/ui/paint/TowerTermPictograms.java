package td.ui.paint;

import java.util.List;
import java.util.Map;

/** Tower buffs, debuffs and named mechanics, keyed by {@code TowerTerm.key()}. Each spec is {@link Pictogram#parse} input; "=key" reuses another pictogram. */
final class TowerTermPictograms {

    static final List<Map.Entry<String, String>> SPECS = List.of(
            // Steady Aim
            Map.entry("tower.steady_aim", "S O12 12 8.4 ; T M12 3.6V8.4 M12 15.6V20.4 M3.6 12H8.4 M15.6 12H20.4 ; F O12 12 1.7"),
            // Crit Streak
            // Frenzy
            Map.entry("tower.frenzy", "F M4 20.5V10.5C4 7.6 5.2 5.4 6 4C6.8 5.4 8 7.6 8 10.5V20.5Z M10 20.5V10.5C10 7.6 11.2 5.4 12 4C12.8 5.4 14 7.6 14 10.5V20.5Z M16 20.5V10.5C16 7.6 17.2 5.4 18 4C18.8 5.4 20 7.6 20 10.5V20.5Z ; X M4 12.8H8 M10 12.8H14 M16 12.8H20"),
            // Haste
            Map.entry("tower.haste", "S O12 13.6 7.6 ; S M12 13.6V9.4 M12 13.6L15 15.4 M18.4 6.4L20 4.8 ; F M9.8 2.4H14.2V4.8H9.8Z"),
            // Charged Shot
            // Patience
            // Fourth Shot
            Map.entry("tower.fourth_shot", "T O12 12 9.6 ; F M9.6 20.6V10C9.6 6.6 11 4.2 12 2.6C13 4.2 14.4 6.6 14.4 10V20.6Z ; X M9.6 13.4H14.4"),
            // Silver Round
            // Hollow Point
            Map.entry("tower.hollow_point", "F M8.6 21.2V10.2C8.6 6.6 10.2 4 12 2.6C13.8 4 15.4 6.6 15.4 10.2V21.2Z ; K O12 6.6 1.7 ; X M8.6 13.6H15.4"),
            // Grudge: a crown, marked
            Map.entry("tower.grudge", "F M4.4 17.6L3.4 7.6L8.4 11.6L12 4.8L15.6 11.6L20.6 7.6L19.6 17.6Z ; X M8.6 13.4L15.4 13.4 ; T M3.4 21H20.6"),
            // Patience: an hourglass, its sand nearly run
            Map.entry("tower.patience", "F M7 3H17V4.6H7Z M7 19.4H17V21H7Z ; S M8 4.6C8 9 11.2 10.6 11.2 12C11.2 13.4 8 15 8 19.4 M16 4.6C16 9 12.8 10.6 12.8 12C12.8 13.4 16 15 16 19.4 ; F M9.4 19.2C9.4 17.2 12 16.4 12 15.2C12 16.4 14.6 17.2 14.6 19.2Z"),
            // Snap Shot: a bullet through a broken ring
            Map.entry("tower.snap_shot", "S M9.2 4.2A8.2 8.2 0 0 0 4.6 16.6 M14.8 19.8A8.2 8.2 0 0 0 19.4 7.4 ; F M3 19.6L16.8 7.2L19.4 9.6L5.4 21.4Z"),
            // Long Shot: a long line to a reticle far off
            Map.entry("tower.long_shot", "T M3.4 20.6L14.6 9.4 ; S O17.4 6.6 4.2 ; F O17.4 6.6 1.3 ; F M1.8 22.2L3.2 17.4L6.6 20.8Z"),
            // Pursuit: a reticle on a target running off
            Map.entry("tower.pursuit", "S O14.4 12 6 ; T M14.4 3.6V7 M14.4 17V20.4 M20.4 12H22.6 ; F O14.4 12 1.6 ; T M1.4 9.2H5.8 M1.4 14.8H5.8 M3 12H7.4"),
            Map.entry("tower.silver_round", "F M5.8 21V10C5.8 6.6 7.3 4.2 8.3 2.6C9.3 4.2 10.8 6.6 10.8 10V21Z ; X M5.8 13.4H10.8 ; F M17 3.4L18.2 7.3L22.1 8.5L18.2 9.7L17 13.6L15.8 9.7L11.9 8.5L15.8 7.3Z ; F M18.2 15.6L18.8 17.4L20.6 18L18.8 18.6L18.2 20.4L17.6 18.6L15.8 18L17.6 17.4Z"),
            // Napalm Shell
            Map.entry("tower.napalm_shell", "F M8 20.4H16V11C16 7 14.2 4.2 12 2.6C9.8 4.2 8 7 8 11Z M8 20.4L5.4 22V17.4L8 15.4Z M16 20.4L18.6 22V17.4L16 15.4Z ; K M12 10.4C12 10.4 14.4 12.6 14.4 14.8A2.4 2.4 0 0 1 9.6 14.8C9.6 13.4 10.6 12.2 11.2 11.8C11.4 12.8 12 13.2 12 13.2C12 12.2 11.8 11.2 12 10.4Z"),
            // Tar Shell
            Map.entry("tower.tar_shell", "F M8 20.4H16V11C16 7 14.2 4.2 12 2.6C9.8 4.2 8 7 8 11Z M8 20.4L5.4 22V17.4L8 15.4Z M16 20.4L18.6 22V17.4L16 15.4Z ; K M12 10.4C12 10.4 14.4 13.2 14.4 15A2.4 2.4 0 0 1 9.6 15C9.6 13.2 12 10.4 12 10.4Z"),
            // Cryo Shell
            Map.entry("tower.cryo_shell", "F M8 20.4H16V11C16 7 14.2 4.2 12 2.6C9.8 4.2 8 7 8 11Z M8 20.4L5.4 22V17.4L8 15.4Z M16 20.4L18.6 22V17.4L16 15.4Z ; X M12 10.2V17.4 M9.2 12L14.8 15.6 M9.2 15.6L14.8 12"),
            // Heavy
            Map.entry("tower.heavy_shell", "F O12 13 7.6 ; K O9.2 10.2 2 ; F M10 3.4H14V5.8H10Z"),
            Map.entry("tower.payload", "=tower.napalm_shell"),
            Map.entry("tower.flare", "=effect.revealed"),
            // Nuke
            // Air Strike: a plane over three falling shells
            Map.entry("tower.air_strike", "F M12 2.4L14.2 8.2L21 10V11.6L14.2 11L13.4 14.4L15.6 15.6V16.8L12 16L8.4 16.8V15.6L10.6 14.4L9.8 11L3 11.6V10L9.8 8.2Z ; F O6 20.4 1.4 O12 21.2 1.4 O18 20.4 1.4"),
            // Menhir: a standing stone on a lane, the crowd's dots behind it
            Map.entry("tower.menhir", "F M9.4 19.6L10 6.4L12 3.6L14 6.4L14.6 19.6Z ; S M2.4 21H21.6 ; F O4.4 17.6 1.3 O6.4 14.8 1.1"),
            // Tithe: a stone's notch filling from a tally of strokes
            Map.entry("tower.tithe", "S M4 6V16 M7 6V16 M10 6V16 M13 6V16 M2.6 14.4L14.4 7.6 ; F M16.4 20.4L17 9.4L18.6 7.2L20.2 9.4L20.8 20.4Z"),
            // Ranging: a shell's arc onto a mark
            Map.entry("tower.ranging", "T M3.4 18C6 7 15 5 19.4 14.8 ; S O19.6 18.4 2.6 ; F O19.6 18.4 1"),
            Map.entry("tower.nuke_shell", "F M6 9.6C6 6 8.6 3.4 12 3.4C15.4 3.4 18 6 18 9.6C18 11.4 16.6 12.6 15 12.6H14V17.2C14 18.4 15.6 19.6 18 20.8H6C8.4 19.6 10 18.4 10 17.2V12.6H9C7.4 12.6 6 11.4 6 9.6Z ; X M8.6 10.4C10.4 11.2 13.6 11.2 15.4 10.4"),
            // Lit
            Map.entry("tower.lit", "F O12 12 3.4 ; S O12 12 6.8 ; T M12 1.6V3.6 M12 20.4V22.4 M1.6 12H3.6 M20.4 12H22.4 M4.6 4.6L6 6 M18 18L19.4 19.4 M4.6 19.4L6 18 M18 6L19.4 4.6"),
            // Light
            Map.entry("tower.light", "=tower.lit"),
            // Lightfall
            Map.entry("tower.lightfall", "S O12 15.4 6.2 ; F O12 15.4 2.6 ; T M12 1.6V6.6 M9.4 4.4L12 7L14.6 4.4"),
            // Radiance
            Map.entry("tower.radiance", "F O12 12 2.6 ; T M12 3V7 M12 17V21 M3 12H7 M17 12H21"),
            // Spotlight
            Map.entry("tower.spotlight", "=effect.priority"),
            // Mentor
            Map.entry("tower.mentor", "F M2.6 5.6C5.8 4.2 9.2 4.4 11.2 6.2V20C9.2 18.4 5.8 18.2 2.6 19.6Z M21.4 5.6C18.2 4.2 14.8 4.4 12.8 6.2V20C14.8 18.4 18.2 18.2 21.4 19.6Z"),
            // Breakthrough
            Map.entry("tower.breakthrough", "F M12 2.6L14.6 9L21.4 9.4L16.2 13.8L17.9 20.4L12 16.8L6.1 20.4L7.8 13.8L2.6 9.4L9.4 9Z"),
            // Daylight
            Map.entry("tower.daylight", "F M11 3.4L4.2 6V11.2C4.2 13.8 5.2 16 6.8 17.6L9.6 12.8L8.6 8.4Z ; F M13 3.4L19.8 6V11.2C19.8 13.8 18.8 16 17.2 17.6L14.4 12.8L15.4 8.4Z ; F M7.8 19.2L10.6 14.4H13.4L16.2 19.2C15 20.2 13.6 21 12 21.6C10.4 21 9 20.2 7.8 19.2Z"),
            // Jammed
            Map.entry("tower.jammed", "F M12 9.4L16.2 21.4H13.6L12 16L10.4 21.4H7.8Z ; S M3.4 6.4L6.4 3.4L9.2 7.8L12 3.4L14.8 7.8L17.6 3.4L20.6 6.4"),
            // Nest
            Map.entry("tower.nest", "F M2.6 13.2H21.4C21.4 18 17.2 21.6 12 21.6C6.8 21.6 2.6 18 2.6 13.2Z ; F M6.4 13.2V8C6.4 6.6 7.2 5.4 8 4.6C8.8 5.4 9.6 6.6 9.6 8V13.2Z M10.4 13.2V6C10.4 4.6 11.2 3.4 12 2.6C12.8 3.4 13.6 4.6 13.6 6V13.2Z M14.4 13.2V8C14.4 6.6 15.2 5.4 16 4.6C16.8 5.4 17.6 6.6 17.6 8V13.2Z ; X M3 13.4H21"),
            // Frost
            Map.entry("tower.frost_missile", "F@-40 M3 10.4H15L19.8 12L15 13.6H3Z M3.6 10.4L2 7.6H5.6L7.4 10.4Z M3.6 13.6L2 16.4H5.6L7.4 13.6Z ; T M17.6 13.6V21.4 M14.2 15.6L21 19.4 M14.2 19.4L21 15.6"),
            // Ruby
            Map.entry("tower.ruby", "F@-40 M3 10.4H15L19.8 12L15 13.6H3Z M3.6 10.4L2 7.6H5.6L7.4 10.4Z M3.6 13.6L2 16.4H5.6L7.4 13.6Z ; F M17.6 13.2L18.6 16.4L21.8 17.4L18.6 18.4L17.6 21.6L16.6 18.4L13.4 17.4L16.6 16.4Z"),
            // Shade
            Map.entry("tower.shade", "F@-40 M3 10.4H15L19.8 12L15 13.6H3Z M3.6 10.4L2 7.6H5.6L7.4 10.4Z M3.6 13.6L2 16.4H5.6L7.4 13.6Z ; F M18.6 13.4A4 4 0 1 0 21.6 20.4A3.2 3.2 0 1 1 18.6 13.4Z"),
            // Release
            Map.entry("tower.release", "F O6 16.4 2.2 O12 8.6 2.2 O18 16.4 2.2 ; T M6 16.4L12 8.6L18 16.4 ; S M12 21.4V18.2"),
            // Moonstone: a missile and a round pale stone
            Map.entry("tower.moonstone", "F@-40 M3 10.4H15L19.8 12L15 13.6H3Z M3.6 10.4L2 7.6H5.6L7.4 10.4Z M3.6 13.6L2 16.4H5.6L7.4 13.6Z ; S O17.8 17.4 3.6 ; F O17.8 17.4 1.4"),
            // Alarm: a bell ringing
            Map.entry("tower.alarm", "F M12 3.4C8.8 3.4 6.8 6 6.8 9.4V14L4.8 17.2H19.2L17.2 14V9.4C17.2 6 15.2 3.4 12 3.4Z ; F O12 19.4 1.9 ; T M2.6 5.4C2 7.6 2 9.8 2.6 12 M21.4 5.4C22 7.6 22 9.8 21.4 12"),
            // Ice Wake
            Map.entry("tower.ice_wake", "=effect.chill"),
            // Eagles: a bird on wide wings
            Map.entry("tower.eagles", "F M2 8.6C5.4 7 9 7.8 12 11.6C15 7.8 18.6 7 22 8.6C18.4 9.4 15.2 12 13.4 15.8L12 18.6L10.6 15.8C8.8 12 5.6 9.4 2 8.6Z"),
            // Ice Shockwave: a ring going out round a stone
            Map.entry("tower.ice_shockwave", "F O12 12 2.6 ; S O12 12 6.2 ; T O12 12 9.6"),
            // Flame
            Map.entry("tower.flame", "F M12 2C12 2 19.5 8 19.5 14.2A7.5 7.5 0 0 1 4.5 14.2C4.5 10.8 6.6 8.6 8.2 7.2C8.6 9.6 9.8 11 11 11.4C10.4 8.2 10.9 4.8 12 2Z ; K M12 9.6C12 9.6 16.2 13 16.2 16A4.2 4.2 0 0 1 7.8 16C7.8 13 12 9.6 12 9.6Z ; D M12 11.4C12 11.4 14.8 13.8 14.8 16A2.8 2.8 0 0 1 9.2 16C9.2 13.8 12 11.4 12 11.4Z"),
            // Oil
            Map.entry("tower.oil", "F M5.4 5.6H14.6L18.6 9.6V20.4A1.2 1.2 0 0 1 17.4 21.6H6.6A1.2 1.2 0 0 1 5.4 20.4Z ; K M7.8 7.4H11.8V9.4H7.8Z ; K M12 11.6C12 11.6 15 14.8 15 16.6A3 3 0 0 1 9 16.6C9 14.8 12 11.6 12 11.6Z ; S M16.4 5.6L18.4 3.2"),
            // Core
            Map.entry("tower.core", "F M9.6 5.6C9.6 5.6 15.4 10.2 15.4 15.2A5.8 5.8 0 0 1 3.8 15.2C3.8 12.4 5.4 10.4 6.8 9.4C7.2 11.4 8 12.4 9 12.8C8.6 10.2 8.8 7.6 9.6 5.6Z ; F M18.6 1.8L19.8 5.4L23.4 6.6L19.8 7.8L18.6 11.4L17.4 7.8L13.8 6.6L17.4 5.4Z"),
            // Dragon's Breath
            Map.entry("tower.dragons_breath", "F M1.8 12C5.6 7.8 12 6 22.4 3.6C18.6 8 18.6 16 22.4 20.4C12 18 5.6 16.2 1.8 12Z ; K M6 12C8.6 10.2 12.6 9.2 17.4 8.6C16 10.8 16 13.2 17.4 15.4C12.6 14.8 8.6 13.8 6 12Z ; D M8.8 12C10.6 11.2 13 10.8 15.2 10.8C14.6 11.6 14.6 12.4 15.2 13.2C13 13.2 10.6 12.8 8.8 12Z"),
            // Daemon's Blood
            Map.entry("tower.daemons_blood", "=effect.soulfire"),
            // Yeti's Breath
            Map.entry("tower.yetis_breath", "=effect.chill"),
            // Torment
            Map.entry("tower.torment", "F M12 1.6L14 7.2L19.4 4.6L16.8 10L22.4 12L16.8 14L19.4 19.4L14 16.8L12 22.4L10 16.8L4.6 19.4L7.2 14L1.6 12L7.2 10L4.6 4.6L10 7.2Z ; K M12 8.6C12 8.6 15 11.2 15 13.4A3 3 0 0 1 9 13.4C9 11.2 12 8.6 12 8.6Z"),
            // Cold Snap
            Map.entry("tower.cold_snap", "=effect.freeze"),
            // Strain: two links of a chain, pulled
            Map.entry("tower.strain", "S M4 9.6H10A2.4 2.4 0 0 1 10 14.4H4A2.4 2.4 0 0 1 4 9.6Z M14 9.6H20A2.4 2.4 0 0 1 20 14.4H14A2.4 2.4 0 0 1 14 9.6Z ; T M8.6 12H15.4"),
            // Unchained: a chain snapped, its ends flying apart
            // What the shop names of the nodes to buy, which their nodes reuse
            Map.entry("tower.ricochet", "T M2.6 20.6H21.4 ; S M3.4 4.6L10.4 18.4L16.6 8.2 ; F M19.2 4.2L14.6 6.6L18.6 10.2Z ; F O10.4 18.4 1.6"),
            Map.entry("tower.executioner", "S M3.6 20.6L14 8.2 ; F M10.8 2.8C15.6 3 19.8 6.6 20.8 11.4L13.8 12.6L10.6 9.6Z"),
            Map.entry("tower.aftershock", "F O12 17.4 2.4 ; S M5.6 17.4A6.4 6.4 0 0 1 18.4 17.4 ; T M2 17.4A10 10 0 0 1 22 17.4 ; S M1.6 21.4H22.4"),
            Map.entry("tower.scorched_earth", "T M1.6 20.6H22.4 ; F M6 19.6C4.4 18.6 4 16.4 6 13.6C8 16.4 7.6 18.6 6 19.6Z M12 19.6C10 18.4 9.6 15.6 12 12C14.4 15.6 14 18.4 12 19.6Z M18 19.6C16.4 18.6 16 16.4 18 13.6C20 16.4 19.6 18.6 18 19.6Z"),
            Map.entry("tower.moon_shadow", "F M14.2 2.6A9.6 9.6 0 1 0 21.4 14.6A7.6 7.6 0 1 1 14.2 2.6Z ; T M3 21.4L8.4 16"),
            Map.entry("tower.knell", "F M12 3.2C8.4 3.2 6.2 6.2 6.2 9.6V14L4 16.8V17.6H20V16.8L17.8 14V9.6C17.8 6.2 15.6 3.2 12 3.2Z ; F O12 19.6 2.2 ; S M12 3.2V1.8 ; S M2 6.4C2.8 4.6 3.8 3.4 5.2 2.6 M22 6.4C21.2 4.6 20.2 3.4 18.8 2.6"),
            Map.entry("tower.yesterday", "S M5.2 8.2A8 8 0 1 1 4 12.6 ; F M2 4.6L7.8 4.2L6.6 9.6Z ; F O12 12 2.4"),
            Map.entry("tower.afterglow", "F M12 20.4L2.8 9.4A13 13 0 0 1 21.2 9.4Z ; X M7.2 14.6A7 7 0 0 1 16.8 14.6 M4.6 11.6A10.6 10.6 0 0 1 19.4 11.6"),
            Map.entry("tower.sanctuary", "S M3.4 20.4A8.6 8.6 0 0 1 20.6 20.4 ; S M2 20.4H22 ; F M12 9.6C14.2 12 14.4 14.6 12 16.8C9.6 14.6 9.8 12 12 9.6Z ; T M12 2.6V5.4 M5.2 5.4L7 7.2 M18.8 5.4L17 7.2"),
            Map.entry("tower.unchained", "S M2.4 9.6H7.6A2.4 2.4 0 0 1 7.6 14.4H2.4 M21.6 9.6H16.4A2.4 2.4 0 0 0 16.4 14.4H21.6 ; T M12 3.6V7.6 M9 4.8L10.4 8.2 M15 4.8L13.6 8.2 M12 16.4V20.4 M9 19.2L10.4 15.8 M15 19.2L13.6 15.8"),
            Map.entry("tower.soul_hunt", "F " + SpellLooks.SOUL_HUNT),
            Map.entry("tower.dragon_flight", "F " + SpellLooks.DRAGON_FLIGHT),
            Map.entry("tower.whiteout", "F " + SpellLooks.WHITEOUT),
            // Terror
            Map.entry("tower.terror", "S O12 12 9.4 ; F M12 5.4C12 5.4 16.4 9.4 16.4 13A4.4 4.4 0 0 1 7.6 13C7.6 11 8.8 9.6 9.8 8.8C10 10.2 10.6 11 11.4 11.2C11 9.2 11.2 7 12 5.4Z"),
            // Sundial
            Map.entry("tower.sundial", "S O12 12 9 ; F M12 12L18.4 5.6A9 9 0 0 1 21 12Z ; F O12 12 1.6"),
            // Frailty
            Map.entry("tower.frailty", "S M5.6 3H18.4C18.4 8.6 15.6 12.2 12 12.2C8.4 12.2 5.6 8.6 5.6 3Z M12 12.2V19.6 M7.6 20.6H16.4 ; T M12.4 3.4L10.8 6L13 7.8L11.6 10.4"),
            // Shadow
            Map.entry("tower.shadow", "F O12 12 9.4 ; K M12 12L12 4.4A7.6 7.6 0 0 1 18.6 8.2Z ; K O12 12 1.8"),
            // Kinship
            Map.entry("tower.kinship", "T M12 5.6L5.6 17.6H18.4Z ; F O12 5.4 3 ; F M2.6 15.2H8.6V21.2H2.6Z ; F M18.4 14.4L21.6 20.6H15.2Z"),
            // Prism
            Map.entry("tower.prism", "F M12 4L19 17H5Z ; S M1.6 13.6L7.7 12 ; T M15.8 11L22.4 7.8 M16.9 13L22.6 12.8 M18 15L22.4 17.8"),
            // Watchman
            Map.entry("tower.watchman", "F O3.6 3.6 2.2 ; T M5.2 5.2L13 11.4 M5.2 5.2L10.6 13.6 ; F M12.4 13H19.6V21.6H12.4Z ; F M11.4 10.6H20.6V12.8H11.4Z"),
            // Shatter
            Map.entry("tower.shatter", "F O12 12 1.8 ; F M12 9L10.4 2.2L14.2 3.2Z M14.8 11L21.6 8.2L20.8 12.4Z M14.2 14.4L18 20.8L13.8 20.4Z M9.8 14.6L6.2 21.2L4.4 17.6Z M9.2 10.8L2.6 8.4L4.2 4.8Z"),
            // Splash
            Map.entry("tower.splash", "F O12 13 3.4 ; T O12 13 7.2 ; F O12 3 1.5 O4 8 1.3 O20 8 1.3 O5.4 19.6 1.3 O18.6 19.6 1.3"),
            // Arc
            Map.entry("tower.arc", "F O4.6 18.6 2.6 O19.4 5.4 2.6 ; S M6.6 16.8L10.2 15.4L9 11.6L14 10.8L12.8 7.2L17.4 6.8"),
            // Hex
            Map.entry("tower.hex", "S O12 12 9 ; S M12 19.6L5 7.4H19Z ; F O12 11.2 1.8"),
            // Static
            Map.entry("tower.static", "=tower.arc"),
            // Soulbrand
            Map.entry("tower.soulbrand", "=tower.hex"),
            // Spark
            Map.entry("tower.spark", "F M14 2L5 13.6H11.2L9.6 22L19 9.8H12.8Z"),
            // Soul
            Map.entry("tower.soul", "=effect.soulfire"),
            // Shockwave
            Map.entry("tower.shockwave", "F M13.4 3L8.4 12.4H11.6L10.4 21L15.8 10.8H12.6Z ; S M6.4 8A6 6 0 0 0 6.4 16 M17.6 8A6 6 0 0 1 17.6 16 ; T M3 5.4A9.6 9.6 0 0 0 3 18.6 M21 5.4A9.6 9.6 0 0 1 21 18.6"),
            // Thunderstrike
            Map.entry("tower.thunderstrike", "F M6.4 13C4.4 13 3 11.6 3 9.8C3 8 4.4 6.6 6.2 6.6C6.8 4.4 8.8 3 11.2 3C14 3 16.2 5 16.6 7.6C18.8 7.6 20.6 9.2 20.6 11.2C20.6 13 19.2 13 17.4 13Z ; F M12.8 13.8L9.4 18.6H12L10.8 22.4L15.6 16.6H12.8L14.6 13.8Z"),
            // Storm Cloud
            Map.entry("tower.storm_cloud", "F M6.4 11.4C4.4 11.4 3 10 3 8.2C3 6.4 4.4 5 6.2 5C6.8 2.8 8.8 1.4 11.2 1.4C14 1.4 16.2 3.4 16.6 6C18.8 6 20.6 7.6 20.6 9.6C20.6 11.4 19.2 11.4 17.4 11.4Z ; F M8.4 12.4L5.6 17H7.8L6.6 21.8L10.8 15.6H8.8L10.6 12.4Z M15.4 12.4L12.6 17H14.8L13.6 21.8L17.8 15.6H15.8L17.6 12.4Z"),
            // True Damage: a bolt straight through a ring it leaves whole
            Map.entry("tower.true_damage", "S O12 12 7.4 ; F M2 10.8H16.4V7.6L22 12L16.4 16.4V13.2H2Z"),
            // Carpet Bombing
            Map.entry("tower.magazine", "S M3.2 7.4H20.8V16.6H3.2Z ; F O7.6 12 2.5 O12 12 2.5 O16.4 12 2.5"),
            Map.entry("tower.barrage", "F O6 9 2.4 O12 13 2.4 O18 17 2.4 ; T M6 3.4V5.4 M12 7.4V9.4 M18 11.4V13.4"),
            Map.entry("tower.carpet_bombing", "F O7.4 16.4 3.8 O16.8 14.6 3.4 O11.2 6.8 2.8 ; T M9.8 13.4L10.6 11.6 M18.6 11.8L19.6 10.2 M12.6 4.4L13.6 2.8"));

    private TowerTermPictograms() {
    }
}
