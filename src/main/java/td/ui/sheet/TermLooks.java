package td.ui.sheet;

import td.economy.StatusTerm;
import td.effect.EffectCategory;
import td.effect.EffectKind;
import td.enemy.AbilityTerm;
import td.enemy.Affix;
import td.enemy.Rank;
import td.enemy.TraitTerm;
import td.spell.LevelSpell;
import td.term.Side;
import td.term.Term;
import td.tower.TowerFactory;
import td.tower.TowerTerm;
import td.tower.burst.BurstUpgrades;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.ui.enemy.EffectMarkerLooks;
import td.ui.paint.PictogramCatalogue;
import td.ui.render.EffectLook;
import td.ui.render.IconFace;
import td.ui.render.MarkerLook;
import td.ui.render.Palette;
import td.ui.render.ZoneLook;
import td.ui.tower.TowerBodyLooks;
import td.wave.ShapeKeyword;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * The face of every term and perk line with no live state. A term's art is keyed by its key; its look comes
 * from one exhaustive switch per term family, built into one map so no caller branches on a type.
 */
public final class TermLooks {

    private static final Map<String, TermLook> BY_KEY = build();
    private static final String[] NUMERALS = {"", "I", "II", "III", "IV"};

    private TermLooks() {
    }

    public static IconFace faceOf(Term term) {
        TermLook look = Objects.requireNonNull(BY_KEY.get(term.key()), () -> "No look for " + term.key());
        return IconFace.of(term.key(), monogram(term.title()), look.tone(), look.frame());
    }

    /** The face of a perk line of {@code type} whose art is {@code artNode}'s, at {@code level}; 0 shows no numeral. */
    public static IconFace faceOfLine(TowerFactory.Type type, UpgradeNode artNode, int level) {
        String art = hasOwnTierArt(type, artNode) ? ownTierArt(type, artNode) : artNode.id();
        IconFace face = IconFace.of(art, monogram(artNode.displayName()), perkTone(type, artNode),
                TowerBodyLooks.tierPaletteFor(artNode.tier()));
        return level > 0 ? face.withNumeral(NUMERALS[level]) : face;
    }

    /**
     * Whether {@code node} is a tier's own node with art of its own on {@code type}'s tree ({@code sniper.tier.0}),
     * in place of the art every tree's tier shares.
     */
    public static boolean hasOwnTierArt(TowerFactory.Type type, UpgradeNode node) {
        return node.id().equals(UpgradeTree.tierNodeId(node.tier()))
                && PictogramCatalogue.of(ownTierArt(type, node)).isPresent();
    }

    private static String ownTierArt(TowerFactory.Type type, UpgradeNode node) {
        return type.name().toLowerCase(Locale.ROOT) + "." + node.id();
    }

    /** The frame a label naming {@code category} is written in, so every kind of it reads as one group. */
    public static Palette frameOf(EffectCategory category) {
        return switch (category) {
            case HARD_CC, SOFT_CC -> Palette.TERM_FRAME_CONTROL;
            case DAMAGE_OVER_TIME -> Palette.TERM_FRAME_AFFLICTION;
            case DEBUFF -> Palette.TERM_FRAME_WEAKNESS;
            case HEX -> Palette.TERM_FRAME_HEX;
            case SPOTTED, STEALTH -> Palette.TERM_FRAME_MARK;
            case RESTORATIVE, BUFF -> Palette.TERM_FRAME_BOON;
        };
    }

    public static String monogram(String title) {
        return title.length() <= 2 ? title : title.substring(0, 2);
    }

    private static Map<String, TermLook> build() {
        Map<String, TermLook> looks = new HashMap<>();
        Arrays.stream(EffectKind.values()).forEach(kind -> looks.put(kind.key(), effect(kind)));
        Arrays.stream(TowerTerm.values()).forEach(term -> looks.put(term.key(), tower(term)));
        Arrays.stream(TraitTerm.values()).forEach(term -> looks.put(term.key(), trait(term)));
        Arrays.stream(AbilityTerm.values()).forEach(term -> looks.put(term.key(), ability(term)));
        Arrays.stream(StatusTerm.values()).forEach(term -> looks.put(term.key(), status(term)));
        Affix.all().forEach(affix -> looks.put(affix.key(), affix()));
        Arrays.stream(ShapeKeyword.values()).forEach(shape -> looks.put(shape.key(), shape()));
        Arrays.stream(Rank.values()).forEach(rank -> looks.put(rank.key(), rank(rank)));
        Arrays.stream(LevelSpell.values()).forEach(spell -> looks.put(spell.key(), levelSpell()));
        return Map.copyOf(looks);
    }

    /** A level's own spells share the tone their tiles and their works on the board are drawn in. */
    private static TermLook levelSpell() {
        return new TermLook(Palette.TERM_LEVEL_SPELL, Palette.TERM_FRAME_MECHANIC);
    }

    /** A kind that helps its carrier reads as a boon, whatever its category. */
    private static TermLook effect(EffectKind kind) {
        return new TermLook(EffectMarkerLooks.of(kind),
                kind.side() == Side.BUFF ? Palette.TERM_FRAME_BOON : frameOf(kind.category()));
    }

    private static TermLook tower(TowerTerm term) {
        return switch (term) {
            case STEADY_AIM -> new TermLook(Palette.TOWER_SNIPER_LASER, Palette.TERM_FRAME_TOWER_BUFF);
            case FRENZY -> new TermLook(Palette.TERM_FRENZY, Palette.TERM_FRAME_TOWER_BUFF);
            case HASTE -> new TermLook(Palette.TERM_HASTE, Palette.TERM_FRAME_TOWER_BUFF);
            case FOURTH_SHOT -> new TermLook(Palette.TERM_FOURTH_SHOT, Palette.TERM_FRAME_TOWER_BUFF);
            case SILVER_ROUND -> new TermLook(Palette.TOWER_SNIPER_SILVER, Palette.TERM_FRAME_TOWER_BUFF);
            case HOLLOW_POINT -> new TermLook(Palette.DAMAGE_PHYSICAL, Palette.TERM_FRAME_TOWER_BUFF);
            case GRUDGE -> new TermLook(Palette.TOWER_SNIPER_LASER, Palette.TERM_FRAME_TOWER_BUFF);
            case PATIENCE, SNAP_SHOT, LONG_SHOT, PURSUIT, RICOCHET, EXECUTIONER ->
                    new TermLook(Palette.TOWER_SNIPER_LASER, Palette.TERM_FRAME_MECHANIC);
            case HEAVY_SHELL -> new TermLook(EffectLook.HEAVY, Palette.TERM_FRAME_TOWER_BUFF);
            case PAYLOAD -> new TermLook(EffectLook.NAPALM, Palette.TERM_FRAME_TOWER_BUFF);
            case FLARE -> new TermLook(ZoneLook.FLARE, Palette.TERM_FRAME_TOWER_BUFF);
            case AIR_STRIKE, RANGING -> new TermLook(Palette.TERM_NUKE_SHELL, Palette.TERM_FRAME_MECHANIC);
            case NAPALM_SHELL -> new TermLook(EffectLook.NAPALM, Palette.TERM_FRAME_TOWER_BUFF);
            case TAR_SHELL -> new TermLook(Palette.TERM_TAR_SHELL, Palette.TERM_FRAME_TOWER_BUFF);
            case CRYO_SHELL -> new TermLook(EffectLook.FROST, Palette.TERM_FRAME_TOWER_BUFF);
            case NUKE_SHELL -> new TermLook(Palette.TERM_NUKE_SHELL, Palette.TERM_FRAME_TOWER_BUFF);
            case FROST_MISSILE -> new TermLook(EffectLook.MISSILE, Palette.TERM_FRAME_TOWER_BUFF);
            case RUBY -> new TermLook(EffectLook.RUBY, Palette.TERM_FRAME_TOWER_BUFF);
            case SHADE -> new TermLook(EffectLook.SHADE, Palette.TERM_FRAME_TOWER_BUFF);
            case MOONSTONE -> new TermLook(EffectLook.PEARL, Palette.TERM_FRAME_TOWER_BUFF);
            case RELEASE -> new TermLook(Palette.TOWER_AERIE_BODY, Palette.TERM_FRAME_TOWER_BUFF);
            case ALARM -> new TermLook(Palette.TOWER_AERIE_BODY, Palette.TERM_FRAME_TOWER_BUFF);
            case ICE_WAKE -> new TermLook(Palette.FREEZE_CRYSTAL, Palette.TERM_FRAME_MECHANIC);
            case EAGLES -> new TermLook(EffectLook.PEARL, Palette.TERM_FRAME_MECHANIC);
            case ICE_SHOCKWAVE -> new TermLook(EffectLook.RUBY, Palette.TERM_FRAME_MECHANIC);
            case LIT -> new TermLook(Palette.TERM_BEACON, Palette.TERM_FRAME_TOWER_BUFF);
            case LIGHT, AFTERGLOW, SANCTUARY, SPOTLIGHT, DAYLIGHT, PRISM, WATCHMAN, LIGHTFALL, RADIANCE ->
                    new TermLook(Palette.TERM_BEACON, Palette.TERM_FRAME_MECHANIC);
            case NEST -> new TermLook(Palette.TOWER_AERIE_BODY, Palette.TERM_FRAME_TOWER_BUFF);
            case JAMMED -> new TermLook(MarkerLook.DISRUPTION, Palette.TERM_FRAME_TOWER_DEBUFF);
            case FLAME, OIL, CORE, DAEMONS_BLOOD, DRAGONS_BREATH, YETIS_BREATH, TORMENT, TERROR, COLD_SNAP, STRAIN,
                 SCORCHED_EARTH, UNCHAINED, SOUL_HUNT, DRAGON_FLIGHT, WHITEOUT ->
                    new TermLook(Palette.TOWER_STREAM_MIDDLE, Palette.TERM_FRAME_MECHANIC);
            case SUNDIAL, MOON_SHADOW, KNELL, YESTERDAY, FRAILTY, SHADOW, MENHIR, TITHE ->
                    new TermLook(Palette.TOWER_OBELISK_BODY, Palette.TERM_FRAME_MECHANIC);
            case KINSHIP, MENTOR, BREAKTHROUGH -> new TermLook(Palette.TERM_BEACON, Palette.TERM_FRAME_MECHANIC);
            case SHATTER -> new TermLook(Palette.FREEZE_CRYSTAL, Palette.TERM_FRAME_MECHANIC);
            case SPLASH, AFTERSHOCK -> new TermLook(Palette.TOWER_BURST_BODY, Palette.TERM_FRAME_MECHANIC);
            case ARC -> new TermLook(EffectLook.ARC, Palette.TERM_FRAME_MECHANIC);
            case HEX -> new TermLook(Palette.HEX_RUNE, Palette.TERM_FRAME_MECHANIC);
            case STATIC, SPARK, SHOCKWAVE, THUNDERSTRIKE, STORM_CLOUD -> new TermLook(EffectLook.ARC, Palette.TERM_FRAME_MECHANIC);
            case SOULBRAND, SOUL, TRUE_DAMAGE -> new TermLook(Palette.HEX_RUNE, Palette.TERM_FRAME_MECHANIC);
            case MAGAZINE, BARRAGE, CARPET_BOMBING -> new TermLook(Palette.TERM_MAGAZINE, Palette.TERM_FRAME_MECHANIC);
        };
    }

    private static TermLook status(StatusTerm term) {
        return new TermLook(switch (term) {
            case WAVE -> Palette.TERM_STATUS_WAVE;
            case LIVES -> Palette.TERM_STATUS_LIVES;
            case SCORE -> Palette.TERM_STATUS_SCORE;
            case CASH -> Palette.TERM_STATUS_CASH;
        }, Palette.TERM_FRAME_STATUS);
    }

    private static TermLook trait(TraitTerm term) {
        return new TermLook(switch (term) {
            case REGENERATION -> Palette.TRAIT_ICON_REGENERATION;
            case STEPPED_BACK -> Palette.TERM_SPAWN;
            case ADRENALINE -> Palette.TRAIT_ICON_HURT_SPEED;
            case FOOTWORK -> MarkerLook.EN_GARDE;
            case QUICKSTEP, BEATEN_TRACK, BLOODLUST -> MarkerLook.SPRINTING;
            case SKITTISH -> Palette.TRAIT_ICON_HURT_AGILITY;
            case ADAPTATION -> Palette.TRAIT_ICON_PERCENT_RESIST;
            case JAM -> MarkerLook.DISRUPTION;
            case HIVEMIND -> Palette.TRAIT_ICON_HIVEMIND;
            case CRUMBLE -> Palette.TRAIT_ICON_CRUMBLE;
            case AIRBORNE -> Palette.TRAIT_ICON_AIRBORNE;
            case SURE_FOOTED, PROCESSION -> Palette.TRAIT_ICON_SURE_FOOTED;
            case UNSTOPPABLE -> MarkerLook.UNYIELDING;
            case RAMPARTS, SHARED_FAITH, OXHIDE, PAVISE -> MarkerLook.SHIELD;
            case TEMPERED -> Palette.TRAIT_ICON_TEMPERED;
            case CANDLES, CONSECRATED, MARTYR -> MarkerLook.KNEELING;
            case CRUST -> MarkerLook.SCORCHED;
            case FRENZY -> MarkerLook.SPRINTING;
            case STASIS -> MarkerLook.SHIELD;
            case AMBER_SHELL -> MarkerLook.SEALED;
            case IN_STEP -> Palette.TERM_SPAWN;
        }, Palette.TERM_FRAME_TRAIT);
    }

    /** One tone for every affix: the pips on the board say an enemy has one, and their shapes say which. */
    private static TermLook affix() {
        return new TermLook(MarkerLook.AFFIXED, Palette.TERM_FRAME_TRAIT);
    }

    /** A shape says how a wave sends a slot, so it wears the round's colours. */
    private static TermLook shape() {
        return new TermLook(Palette.TERM_STATUS_WAVE, Palette.TERM_FRAME_STATUS);
    }

    /** A rank wears the skull its round wears in the Waves panel, in that skull's colour. */
    private static TermLook rank(Rank rank) {
        return new TermLook(switch (rank) {
            case GRUNT, SOLDIER -> Palette.ROUND_SKULL;
            case VETERAN -> Palette.ROUND_SKULL_VETERAN;
            case ELITE -> Palette.ROUND_SKULL_ELITE;
            case CHAMPION -> Palette.ROUND_SKULL_CHAMPION;
            case BOSS -> Palette.ROUND_SKULL_BOSS;
        }, Palette.TERM_FRAME_STATUS);
    }

    private static TermLook ability(AbilityTerm term) {
        return new TermLook(switch (term) {
            case BRONZE_SHELL, BRACE, SHIELD_WALL, GUARD, PARRY, PANIC, ECTOPLASM, STONE_SKIN, WARD, LAST_WARD, WARD_MINE,
                 STONE_WARD, KINSTONE, BEDROCK, MARTYR, SHATTER, RIME, OPEN_FURNACE -> MarkerLook.SHIELD;
            case BULWARK -> Palette.STATUS_MARKER_CHARGED;
            case MEND, RECOVER, REWIND, TURN_BACK_TIME, TURN_BACK_THE_HOUR, LAST_RITES, SHED_SKIN, LIFELINE, HUNKER, HEALING_POOL, CLEANSE, ABLUTION, DISPEL, MOLT, HARDENING_POOL, DOWNPOUR, REAP, OVERGROWTH, OWN_SHADOW, MIST -> MarkerLook.HEAL;
            case BOLT, SIDESTEP, SECOND_WIND, HASTE_FIELD, CHARGE, TOPPLE, TURN_THE_GLASS, GUST, VENGEANCE, TRAILBLAZER, DROPPED_PARCEL, ALARM_PHEROMONE,
                 UPDRAFT, LAST_MILE, ROCKSLIDE -> MarkerLook.SPRINTING;
            case BLINDING_BURST, THUNDERCLAP, WAIL, DEATH_STING, BLACKOUT -> MarkerLook.DISRUPTION;
            case STAGGER, BEREFT -> MarkerLook.DAZED;
            case SPELL_WARD -> MarkerLook.SPELLPROOF;
            case LAST_STAND, COMMAND, STAND -> MarkerLook.UNYIELDING;
            case ERUPTION -> MarkerLook.BURN;
            case ABSOLUTION, DIVINE_SHIELD, LAST_PRAYER -> MarkerLook.KNEELING;
            case AMBER_SEAL -> MarkerLook.SEALED;
            case EN_GARDE, CROSSED_BLADES, THE_CUT -> MarkerLook.EN_GARDE;
            case BRITTLE, TORPOR, FROZEN_BREATH, WHITEOUT -> Palette.FREEZE_CRYSTAL;
            case FADE, SHROUD, PHASE, VANISH, TOTALITY, VEIL -> MarkerLook.INVISIBLE;
            case REINFORCE, BROOD, BLEED, SPLIT, HATCH, PUPATE, SHED_TAIL, ONE_FLESH, ALL_TO_SAND, HORDE, BOND, REFORGE, MIRROR_IMAGE, SIGNAL_AHEAD,
                 FROZEN_SIGNAL, FORMATION, THE_ORDER, MARCH, RETINUE, HAUNTING, SIGNALS -> Palette.TERM_SPAWN;
        }, Palette.TERM_FRAME_ABILITY);
    }

    private static Palette perkTone(TowerFactory.Type type, UpgradeNode node) {
        String id = node.id();
        if (id.startsWith("base.")) {
            return Palette.TERM_BASE_PERK;
        }
        if (type == TowerFactory.Type.BURST) {
            return switch (BurstUpgrades.forkOf(node)) {
                case NONE -> Palette.TOWER_BURST_BODY;
                case STORMCALLER -> Palette.TOWER_STORMCALLER_BODY;
                case HEXER -> Palette.TOWER_HEXER_BODY;
            };
        }
        return TowerBodyLooks.bodyPaletteFor(type);
    }
}
