package td.sound.mix;

import td.sound.scene.Cue;
import td.sound.scene.CueKind;
import td.util.GameStartupException;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The table of how each {@link Cue} may be heard: a row a cue, checked complete when it is built. */
final class CueRules {

    private final Map<Cue, CueRule> rows;

    private CueRules(Map<Cue, CueRule> rows) {
        this.rows = rows;
    }

    /** One line of the table. */
    record Row(Cue cue, CueRule rule) {
    }

    /** The table of {@code rows}, which must name every cue once. */
    static CueRules of(Row... rows) {
        Map<Cue, CueRule> table = new EnumMap<>(Cue.class);
        for (Row row : rows) {
            if (table.put(row.cue(), row.rule()) != null) {
                throw new GameStartupException("Two rules for the sound " + row.cue().id());
            }
            if ((row.cue().kind() == CueKind.LOOP) != (row.rule().tier() == CueTier.LOOP)) {
                throw new GameStartupException("The sound " + row.cue().id() + " is of the kind " + row.cue().kind()
                        + " and its rule of the tier " + row.rule().tier() + ": both must loop, or neither");
            }
        }
        List<String> missing = Arrays.stream(Cue.values()).filter(cue -> !table.containsKey(cue)).map(Cue::id).toList();
        if (!missing.isEmpty()) {
            throw new GameStartupException("No rule for the sounds " + String.join(", ", missing));
        }
        return new CueRules(table);
    }

    /** What the game plays by. */
    static CueRules inGame() {
        return of(
                row(Cue.AMB_AMBER_OPENS, announced().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_BARRICADE_BREAKS, announced().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_DOOR, few().on(SoundBus.AMBIENCE).withOwnGap(Sample.framesIn(12))),
                row(Cue.AMB_FISH, few().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_GATE_SHUTS, announced().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_GUST, few().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_HIVE, loop().on(SoundBus.AMBIENCE).withDecibels(-6)),
                row(Cue.AMB_HOUR_BACK, few().on(SoundBus.AMBIENCE).withSteadyPitch()),
                row(Cue.AMB_MILL, few().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_RAIN, loop().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_RIFT_OPENS, few().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_ROAD_OPENS, few().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_SAND_WORM, loop()),
                row(Cue.AMB_SKEP_STIRS, few().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_STRAW_TEARS, few().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_THUNDER_FAR, few().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_THUNDER_NEAR, few().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_VILLAGE, loop().on(SoundBus.AMBIENCE).withDecibels(-6)),
                row(Cue.AMB_WAX_BREAKS, few().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_WIND, loop().on(SoundBus.AMBIENCE)),

                row(Cue.SIG_BONUS, announced()),
                row(Cue.SIG_DEFEAT, always()),
                row(Cue.SIG_LIFE_LAST, always()),
                row(Cue.SIG_LIFE_LOST, always().withVoices(2)),
                row(Cue.SIG_VICTORY, always()),
                row(Cue.SIG_WAVE_CLEAR, announced()),
                row(Cue.SIG_WAVE_START, announced().withNeverRestored()),

                row(Cue.BOSS_ARRIVE, always()),
                row(Cue.BOSS_BLACKOUT_ARRIVE, always()),
                row(Cue.BOSS_BLACKOUT_CUT, announced()),
                row(Cue.BOSS_BLACKOUT_FALL, always()),
                row(Cue.BOSS_BLACKOUT_LAMP, always().withTakeByNumber()),
                row(Cue.BOSS_BLACKOUT_LAST, always()),
                row(Cue.BOSS_BLACKOUT_SENT, few().withDecibels(-3).withTakeByNumber()),
                row(Cue.BOSS_BLACKOUT_SIGNAL, loop().withDecibels(-3)),
                row(Cue.BOSS_BOND_COUNT, always().withOwnGap(Sample.framesIn(0.15)).withNewestWaiting().withTakeByNumber()),
                row(Cue.BOSS_CALDERA_ARRIVE, always().withMusicGoingOn()),
                row(Cue.BOSS_CALDERA_ERUPTS, always().withMusicGoingOn()),
                row(Cue.BOSS_CALDERA_FALL, always().withMusicGoingOn()),
                row(Cue.BOSS_CALDERA_LAVA, loop().withDecibels(-4)),
                row(Cue.BOSS_CALDERA_OPENS, announced().withMusicGoingOn()),
                row(Cue.BOSS_CALDERA_SHUTS, announced().withMusicGoingOn()),
                row(Cue.BOSS_CITADEL_ARRIVE, always()),
                row(Cue.BOSS_CITADEL_BREACH, always()),
                row(Cue.BOSS_CITADEL_BULWARK, always().withTakeByNumber()),
                row(Cue.BOSS_CITADEL_FALL, always()),
                row(Cue.BOSS_CITADEL_LAST, always()),
                row(Cue.BOSS_CITADEL_REELS, loop()),
                row(Cue.BOSS_COLOSSUS_ARRIVE, always()),
                row(Cue.BOSS_COLOSSUS_EMPTIED, always()),
                row(Cue.BOSS_COLOSSUS_FURNACE, loop()),
                row(Cue.BOSS_COLOSSUS_OPENS, always()),
                row(Cue.BOSS_COLOSSUS_SLAMS, announced()),
                row(Cue.BOSS_CORE_ARRIVE, always()),
                row(Cue.BOSS_CORE_EMBERS, few()),
                row(Cue.BOSS_CORE_FALL, always()),
                row(Cue.BOSS_CORE_RUNS, loop().withDecibels(-4)),
                row(Cue.BOSS_DOWN, always()),
                row(Cue.BOSS_DUELLIST_ARRIVE, always()),
                row(Cue.BOSS_DUELLIST_BROKEN, announced()),
                row(Cue.BOSS_DUELLIST_CUT, always()),
                row(Cue.BOSS_DUELLIST_FALL, always()),
                row(Cue.BOSS_DUELLIST_GUARD, always()),
                row(Cue.BOSS_DUELLIST_READY, few()),
                row(Cue.BOSS_DUELLIST_STANCE, loop()),
                row(Cue.BOSS_END, always()),
                row(Cue.BOSS_HAUNTING_ARRIVE, always()),
                row(Cue.BOSS_HAUNTING_BACK, few()),
                row(Cue.BOSS_HAUNTING_EMPTY, loop().withDecibels(-4)),
                row(Cue.BOSS_HAUNTING_FALL, always()),
                row(Cue.BOSS_HAUNTING_HEALS, few()),
                row(Cue.BOSS_HAUNTING_HELD, few().withDecibels(3)),
                row(Cue.BOSS_HAUNTING_LAST, always()),
                row(Cue.BOSS_HAUNTING_MIST, announced()),
                row(Cue.BOSS_HAUNTING_OPENS, always()),
                row(Cue.BOSS_HAUNTING_PASSES, few()),
                row(Cue.BOSS_HAUNTING_SHADES, always().withTakeByNumber()),
                row(Cue.BOSS_HAUNTING_WAIL, announced()),
                row(Cue.BOSS_IMMACULATE_ARRIVE, always()),
                row(Cue.BOSS_IMMACULATE_DRAWS, loop()),
                row(Cue.BOSS_IMMACULATE_FALL, always()),
                row(Cue.BOSS_IMMACULATE_HEALS, announced()),
                row(Cue.BOSS_IMMACULATE_LAST, always()),
                row(Cue.BOSS_IMMACULATE_OPENS, always()),
                row(Cue.BOSS_IMMACULATE_WASH, few()),
                row(Cue.BOSS_KEEPER_ARRIVE, always()),
                row(Cue.BOSS_KEEPER_FALL, always()),
                row(Cue.BOSS_KEEPER_GLASS, always()),
                row(Cue.BOSS_KEEPER_HORDE, few()),
                row(Cue.BOSS_KEEPER_HOUR, always()),
                row(Cue.BOSS_KEEPER_TURNS, announced()),
                row(Cue.BOSS_KEEPER_WINDS, loop()),
                row(Cue.BOSS_KING_ARRIVE, always()),
                row(Cue.BOSS_KING_FALL, always()),
                row(Cue.BOSS_KING_LAST, always()),
                row(Cue.BOSS_KING_LEAVES, announced()),
                row(Cue.BOSS_KING_ORDER, announced()),
                row(Cue.BOSS_KING_RETURNS, announced()),
                row(Cue.BOSS_KING_SHIELD, always()),
                row(Cue.BOSS_KING_TAKEN, few()),
                row(Cue.BOSS_LANDSLIDE_ARRIVE, always()),
                row(Cue.BOSS_LANDSLIDE_BREAKS, always().withVoices(2)),
                row(Cue.BOSS_LANDSLIDE_CAIRN, few()),
                row(Cue.BOSS_LANDSLIDE_FALL, always()),
                row(Cue.BOSS_LANDSLIDE_SUNDER, always()),
                row(Cue.BOSS_LIGHTNING_SPRINT, few()),
                row(Cue.BOSS_MINOTAUR_ARRIVE, always()),
                row(Cue.BOSS_MINOTAUR_BELLOW, loop().withDecibels(-4)),
                row(Cue.BOSS_MINOTAUR_CHARGE, loop()),
                row(Cue.BOSS_MINOTAUR_FALL, always()),
                row(Cue.BOSS_MINOTAUR_GATHERS, loop()),
                row(Cue.BOSS_MINOTAUR_HIDE, announced()),
                row(Cue.BOSS_MINOTAUR_LAST, always()),
                row(Cue.BOSS_MINOTAUR_RAGE, always()),
                row(Cue.BOSS_MINOTAUR_STOPPED, announced()),
                row(Cue.BOSS_MINOTAUR_WALL, always()),
                row(Cue.BOSS_MONOLITH_ARRIVE, always()),
                row(Cue.BOSS_MONOLITH_BREAKS, always()),
                row(Cue.BOSS_MONOLITH_FALL, always()),
                row(Cue.BOSS_MONOLITH_OPENS, always()),
                row(Cue.BOSS_MONOLITH_SKIN, always()),
                row(Cue.BOSS_MONOLITH_TEAR, loop().withDecibels(-4)),
                row(Cue.BOSS_PHASE, always()),
                row(Cue.BOSS_PILGRIM_ARRIVE, always()),
                row(Cue.BOSS_PILGRIM_BARE, always()),
                row(Cue.BOSS_PILGRIM_ELITES, always()),
                row(Cue.BOSS_PILGRIM_FALL, always()),
                row(Cue.BOSS_PILGRIM_LAST, always()),
                row(Cue.BOSS_PILGRIM_MARCH, always()),
                row(Cue.BOSS_PILGRIM_RUNS, loop().withDecibels(-4)),
                row(Cue.BOSS_PILGRIM_TOLL, many().withSteadyPitch()),
                row(Cue.BOSS_REBORN, always()),
                row(Cue.BOSS_REGROWTH_ARRIVE, always()),
                row(Cue.BOSS_REGROWTH_FALL, always()),
                row(Cue.BOSS_REGROWTH_FEEDS, loop()),
                row(Cue.BOSS_REGROWTH_OUTBREAK, always()),
                row(Cue.BOSS_REGROWTH_SHEDS, always()),
                row(Cue.BOSS_REGROWTH_SNAPS, announced()),
                row(Cue.BOSS_RUNNER_ARRIVE, always()),
                row(Cue.BOSS_RUNNER_CATCH, announced()),
                row(Cue.BOSS_RUNNER_FALL, always()),
                row(Cue.BOSS_RUNNER_GAINS, loop()),
                row(Cue.BOSS_RUNNER_LAP, always()),
                row(Cue.BOSS_RUNNER_LAST, always()),
                row(Cue.BOSS_RUNNER_LOST, announced()),
                row(Cue.BOSS_TALOS_ARRIVE, always()),
                row(Cue.BOSS_TALOS_BARE, always()),
                row(Cue.BOSS_TALOS_BREAKS, announced()),
                row(Cue.BOSS_TALOS_FALL, always()),
                row(Cue.BOSS_TALOS_RAISES, loop()),
                row(Cue.BOSS_TALOS_SHELL, announced()),
                row(Cue.BOSS_TALOS_STEPS, loop()),
                row(Cue.BOSS_TALOS_WALL, always()),
                row(Cue.BOSS_THUNDER_CLAP, always()),
                row(Cue.BOSS_THUNDER_RUMBLE, loop()),
                row(Cue.BOSS_TWIN_FALLS, always()),
                row(Cue.BOSS_VIGIL_ABSOLVE, announced()),
                row(Cue.BOSS_VIGIL_ARRIVE, always()),
                row(Cue.BOSS_VIGIL_CANDLE, few().withTakeByNumber().withSteadyPitch()),
                row(Cue.BOSS_VIGIL_FALL, always()),
                row(Cue.BOSS_VIGIL_KNEEL, loop()),
                row(Cue.BOSS_VIGIL_MARTYR, always()),
                row(Cue.BOSS_VIGIL_PANES, announced()),
                row(Cue.BOSS_VIGIL_RISES, always()),
                row(Cue.BOSS_VIGIL_SECOND, always()),
                row(Cue.BOSS_VIGIL_SHIELD, announced()),
                row(Cue.BOSS_WARDEN_ARRIVE, always().withMusicGoingOn()),
                row(Cue.BOSS_WARDEN_FALL, always().withMusicGoingOn()),
                row(Cue.BOSS_WARDEN_FRENZY, always().withMusicGoingOn()),
                row(Cue.BOSS_WARDEN_HATCH, always().withMusicGoingOn()),
                row(Cue.BOSS_WARDEN_SEAL, always().withMusicGoingOn()),
                row(Cue.BOSS_WARDEN_SEALED, loop().withDecibels(-12)),
                row(Cue.BOSS_WARDEN_SHELL, always().withMusicGoingOn()),
                row(Cue.BOSS_WARDEN_WINGS, loop().withDecibels(-4)),
                row(Cue.BOSS_WINTER_ARRIVE, always()),
                row(Cue.BOSS_WINTER_BREATH, announced()),
                row(Cue.BOSS_WINTER_DEEPENS, always()),
                row(Cue.BOSS_WINTER_FALL, always()),
                row(Cue.BOSS_WINTER_INHALES, loop()),
                row(Cue.BOSS_WINTER_STANDS, loop().withDecibels(-4)),
                row(Cue.BOSS_WINTER_WHITEOUT, always()),

                row(Cue.TW_AERIE_HIT, many()),
                row(Cue.TW_AERIE_LAUNCH, many().withDecibels(-5)),
                row(Cue.TW_AERIE_RELEASE, few()),
                row(Cue.TW_BURST_DOOMBITE, few()),
                row(Cue.TW_BURST_SOUL, many()),
                row(Cue.TW_BURST_SPLASH, many()),
                row(Cue.TW_BURST_THROW, many()),
                row(Cue.TW_BURST_THROW_HEXER, many()),
                row(Cue.TW_BURST_THROW_STORMCALLER, many()),
                row(Cue.TW_MORTAR_BLAST, few()),
                row(Cue.TW_MORTAR_LAUNCH, few()),
                // As long as the silence its file begins with, so nothing of it is lost.
                row(Cue.TW_MORTAR_NUKE, announced().withHush(Sample.framesIn(0.2))),
                row(Cue.TW_OBELISK_FIELD, loop().withDecibels(-16)),
                row(Cue.TW_OBELISK_KNELL, few().withDecibels(-4)),
                row(Cue.TW_OBELISK_RUNE, few()),
                row(Cue.TW_OBELISK_YESTERDAY, few()),
                row(Cue.TW_RESUMED, announced()),
                row(Cue.TW_SCORCHER_FLAME, loop().withDecibels(-2)),
                row(Cue.TW_SCORCHER_LEAP, few()),
                row(Cue.TW_SHATTER, few()),
                row(Cue.TW_SNIPER_EXECUTE, few()),
                // A ricochet lands sooner after the hit it leapt from than others of its tier may follow each other.
                row(Cue.TW_SNIPER_HIT, few().withOwnGap(Sample.framesIn(0.08))),
                row(Cue.TW_SNIPER_RICOCHET, few().withDecibels(-4)),
                row(Cue.TW_SNIPER_SHOT, few().withDecibels(-4)),
                row(Cue.TW_SNIPER_SNAP, few().withDecibels(-4)),
                row(Cue.TW_STOPPED, announced()),

                row(Cue.LOOP_BACKLASH, loop()),
                row(Cue.LOOP_BLIND, loop().withDecibels(-10)),
                row(Cue.LOOP_ENEMY_AURA, loop().withDecibels(-10)),
                row(Cue.LOOP_ICESHOCKWAVE, loop()),
                row(Cue.LOOP_JAM, loop().withDecibels(-10)),
                row(Cue.LOOP_SCORCHER_FROST, loop().withDecibels(-2)),
                row(Cue.LOOP_STORMCLOUD, loop().withDecibels(-7)),
                row(Cue.LOOP_ZONE_FALLOUT, loop().withDecibels(-10)),
                row(Cue.LOOP_ZONE_FIRE, loop().withDecibels(-10)),
                row(Cue.LOOP_ZONE_FLARE, loop().withDecibels(-10)),
                row(Cue.LOOP_ZONE_FROST, loop().withDecibels(-10)),
                row(Cue.LOOP_ZONE_HASTE, loop().withDecibels(-10)),
                row(Cue.LOOP_ZONE_HEAL, loop().withDecibels(-10)),
                row(Cue.LOOP_ZONE_TAR, loop().withDecibels(-10)),

                row(Cue.SP_AIRSTRIKE, ownAct()),
                row(Cue.SP_AMBER, ownAct()),
                row(Cue.SP_AMBER_TAKEN, few()),
                row(Cue.SP_ARCHERS, ownAct()),
                row(Cue.SP_ARCHERS_SHOT, many()),
                row(Cue.SP_BREACH, ownAct()),
                row(Cue.SP_BREACH_RETURN, few()),
                row(Cue.SP_DRAGONFLIGHT, ownAct()),
                row(Cue.SP_EAGLES, ownAct()),
                row(Cue.SP_EFFIGY, ownAct()),
                row(Cue.SP_HEX, few()),
                row(Cue.SP_HONEY, ownAct()),
                row(Cue.SP_LIGHTFALL, ownAct()),
                row(Cue.SP_LONGSHOT_AIM, loop()),
                row(Cue.SP_LONGSHOT_SHOT, ownAct()),
                row(Cue.SP_MENHIR, ownAct()),
                row(Cue.SP_MENHIR_END, few()),
                row(Cue.SP_MORALE, ownAct()),
                row(Cue.SP_SHOCKWAVE, few()),
                row(Cue.SP_SOULHUNT, ownAct()),
                row(Cue.SP_SPLASH, ownAct()),
                row(Cue.SP_SPLASH_EBB, ownAct()),
                row(Cue.SP_SPLASH_HOME, ownAct()),
                row(Cue.SP_STORMCLOUD, ownAct()),
                row(Cue.SP_THUNDERSTRIKE, announced()),
                row(Cue.SP_WHITEOUT, ownAct()),
                row(Cue.SP_WHITEOUT_ROAR, few()),

                row(Cue.EN_CALL, few()),
                row(Cue.EN_CAST, few()),
                row(Cue.EN_COCOON, few()),
                row(Cue.EN_DEATH_BIG, few()),
                row(Cue.EN_DEATH_SMALL, many()),
                row(Cue.EN_DODGE, few()),
                row(Cue.EN_GALE_GUST, few()),
                row(Cue.EN_HATCH, few()),
                row(Cue.EN_RAINCLOUD_BURST, few()),
                row(Cue.EN_RAINDROP_DEATH, many()),
                row(Cue.EN_SHIELD_BREAK, few()),
                row(Cue.EN_SPLIT, few()),
                row(Cue.EN_UNVEIL, few()),

                row(Cue.UI_BUILD, ownAct()),
                row(Cue.UI_REFUSE, ownAct()),
                row(Cue.UI_SELL, ownAct()),
                row(Cue.UI_SPELL_READY_AIRSTRIKE, announced()),
                row(Cue.UI_SPELL_READY_BREACH, announced()),
                row(Cue.UI_SPELL_READY_DRAGONFLIGHT, announced()),
                row(Cue.UI_SPELL_READY_EAGLES, announced()),
                row(Cue.UI_SPELL_READY_EFFIGY, announced()),
                row(Cue.UI_SPELL_READY_HONEY, announced()),
                row(Cue.UI_SPELL_READY_ICESHOCKWAVE, announced()),
                row(Cue.UI_SPELL_READY_LIGHTFALL, announced()),
                row(Cue.UI_SPELL_READY_LONGSHOT, announced()),
                row(Cue.UI_SPELL_READY_MENHIR, announced()),
                row(Cue.UI_SPELL_READY_SOULHUNT, announced()),
                row(Cue.UI_SPELL_READY_STORMCLOUD, announced()),
                row(Cue.UI_SPELL_READY_WHITEOUT, announced()),
                row(Cue.UI_TIER, announced()),
                row(Cue.UI_UPGRADE, ownAct()));
    }

    CueRule ruleOf(Cue cue) {
        return this.rows.get(cue);
    }

    private static Row row(Cue cue, CueRule rule) {
        return new Row(cue, rule);
    }

    private static CueRule always() {
        return CueRule.of(CueTier.ALWAYS);
    }

    private static CueRule announced() {
        return CueRule.of(CueTier.ANNOUNCE);
    }

    private static CueRule ownAct() {
        return CueRule.of(CueTier.OWN_ACT);
    }

    private static CueRule few() {
        return CueRule.of(CueTier.CROWD_FEW);
    }

    private static CueRule many() {
        return CueRule.of(CueTier.CROWD_MANY);
    }

    private static CueRule loop() {
        return CueRule.of(CueTier.LOOP);
    }
}
