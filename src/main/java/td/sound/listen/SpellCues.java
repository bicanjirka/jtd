package td.sound.listen;

import td.effect.EffectKind;
import td.sound.scene.Cue;
import td.term.Term;
import td.tower.TowerTerm;

import java.util.Map;
import java.util.Optional;

import static java.util.Map.entry;

/** How each spell the player casts through a tower says that it is ready, and that it was cast. One without a row says neither. */
final class SpellCues {

    private final Map<Term, Row> rows;

    private SpellCues(Map<Term, Row> rows) {
        this.rows = rows;
    }

    static SpellCues builtIn() {
        return new SpellCues(Map.ofEntries(
                entry(TowerTerm.LONG_SHOT, new Row(Cue.UI_SPELL_READY_LONGSHOT, Cue.SP_LONGSHOT_SHOT)),
                entry(TowerTerm.STORM_CLOUD, new Row(Cue.UI_SPELL_READY_STORMCLOUD, Cue.SP_STORMCLOUD)),
                entry(EffectKind.EFFIGY, new Row(Cue.UI_SPELL_READY_EFFIGY, Cue.SP_EFFIGY)),
                entry(TowerTerm.AIR_STRIKE, new Row(Cue.UI_SPELL_READY_AIRSTRIKE, Cue.SP_AIRSTRIKE)),
                entry(TowerTerm.SOUL_HUNT, new Row(Cue.UI_SPELL_READY_SOULHUNT, Cue.SP_SOULHUNT)),
                entry(TowerTerm.DRAGON_FLIGHT, new Row(Cue.UI_SPELL_READY_DRAGONFLIGHT, Cue.SP_DRAGONFLIGHT)),
                entry(TowerTerm.WHITEOUT, new Row(Cue.UI_SPELL_READY_WHITEOUT, Cue.SP_WHITEOUT)),
                entry(TowerTerm.EAGLES, new Row(Cue.UI_SPELL_READY_EAGLES, Cue.SP_EAGLES)),
                entry(TowerTerm.ICE_SHOCKWAVE, new Row(Cue.UI_SPELL_READY_ICESHOCKWAVE, Cue.SP_ICESHOCKWAVE)),
                entry(TowerTerm.MENHIR, Row.silentAsCast(Cue.UI_SPELL_READY_MENHIR)),
                entry(TowerTerm.LIGHTFALL, new Row(Cue.UI_SPELL_READY_LIGHTFALL, Cue.SP_LIGHTFALL))));
    }

    /** What is heard of {@code spell}. */
    Optional<Row> of(Term spell) {
        return Optional.ofNullable(this.rows.get(spell));
    }

    /** What is heard as a spell becomes ready, and as it is cast. */
    record Row(Cue ready, Optional<Cue> cast) {

        Row(Cue ready, Cue cast) {
            this(ready, Optional.of(cast));
        }

        /** One that is heard only by what it makes, which its tower's own reader tells. */
        static Row silentAsCast(Cue ready) {
            return new Row(ready, Optional.empty());
        }
    }
}
