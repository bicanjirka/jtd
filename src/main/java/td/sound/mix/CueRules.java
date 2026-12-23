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
                row(Cue.AMB_RAIN, loop().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_THUNDER_FAR, few().on(SoundBus.AMBIENCE)),
                row(Cue.AMB_WIND, loop().on(SoundBus.AMBIENCE)),

                row(Cue.SIG_BONUS, announced()),
                row(Cue.SIG_DEFEAT, always()),
                row(Cue.SIG_LIFE_LAST, always()),
                row(Cue.SIG_LIFE_LOST, always().withVoices(2)),
                row(Cue.SIG_VICTORY, always()),
                row(Cue.SIG_WAVE_CLEAR, announced()),
                row(Cue.SIG_WAVE_START, announced().withNeverRestored()),

                row(Cue.BOSS_ARRIVE, always()),
                row(Cue.BOSS_BOND_COUNT, always().withOwnGap(Sample.framesIn(0.15)).withTakeByNumber()),
                row(Cue.BOSS_END, always()),
                row(Cue.BOSS_LIGHTNING_SPRINT, few()),
                row(Cue.BOSS_REBORN, always()),
                row(Cue.BOSS_THUNDER_CLAP, always()),
                row(Cue.BOSS_THUNDER_RUMBLE, loop()),
                row(Cue.BOSS_TWIN_FALLS, always()),

                row(Cue.TW_AERIE_HIT, many()),
                row(Cue.TW_AERIE_LAUNCH, many()),
                row(Cue.TW_BURST_ARC, many()),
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
                row(Cue.TW_SCORCHER_FLAME, loop().withDecibels(-2)),
                row(Cue.TW_SNIPER_HIT, few()),
                row(Cue.TW_SNIPER_SHOT, few().withDecibels(-4)),

                row(Cue.SP_LIGHTFALL, ownAct()),
                row(Cue.SP_THUNDERSTRIKE, announced()),

                row(Cue.EN_DEATH_BIG, few()),
                row(Cue.EN_DEATH_SMALL, many()),
                row(Cue.EN_GALE_GUST, few()),
                row(Cue.EN_RAINCLOUD_BURST, few()),
                row(Cue.EN_RAINDROP_DEATH, many()),

                row(Cue.UI_BUILD, ownAct()),
                row(Cue.UI_REFUSE, ownAct()),
                row(Cue.UI_SELL, ownAct()),
                row(Cue.UI_SPELL_READY_AIRSTRIKE, announced()),
                row(Cue.UI_SPELL_READY_DRAGONFLIGHT, announced()),
                row(Cue.UI_SPELL_READY_EAGLES, announced()),
                row(Cue.UI_SPELL_READY_EFFIGY, announced()),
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
