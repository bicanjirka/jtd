package td.spell;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.spell.AimShape;
import td.util.TickRate;

/**
 * A spell a level gives the player, apart from any tower: what it is called and does, how it is aimed, and whether it
 * is the level's basic spell or its advanced one.
 */
public enum LevelSpell implements Term {

    MORALE("spell.morale", "Morale", AimShape.UNIT, false),
    BREACH("spell.breach", "Breach", AimShape.CIRCLE, true);

    private final String key;
    private final String title;
    private final AimShape shape;
    private final boolean advanced;

    LevelSpell(String key, String title, AimShape shape, boolean advanced) {
        this.key = key;
        this.title = title;
        this.shape = shape;
        this.advanced = advanced;
    }

    @Override
    public String key() {
        return this.key;
    }

    @Override
    public String title() {
        return this.title;
    }

    /** How the player aims it. */
    public AimShape shape() {
        return this.shape;
    }

    /** Whether it is a level's advanced spell, on the second key, rather than its basic one on the first. */
    public boolean advanced() {
        return this.advanced;
    }

    @Override
    public TermText describe() {
        return switch (this) {
            case MORALE -> TermText.of("it breaks the morale of an enemy, hidden or not, for "
                            + TermNumbers.seconds(MoraleSpell.HOLD_TICKS / TickRate.TICKS_PER_SECOND) + ": ")
                    .plus(EffectKind.DAZED).plus(", ").plus(EffectKind.PRIORITY).plus(" and ").plus(EffectKind.REVEALED)
                    .plus(", the last two whatever keeps others out")
                    .plus("; or it lifts the morale of a tower that attacks: ").plus(TowerTerm.HASTE).plus(" for "
                            + TermNumbers.seconds(MoraleSpell.HASTE_TICKS / TickRate.TICKS_PER_SECOND)
                            + "; a cast is kept in stock, " + MoraleSpell.STOCK_AT_START + " as the level starts and one more "
                            + "for each round won, at most " + MoraleSpell.MOST_STOCK);
            case BREACH -> TermText.of("the floor opens and takes every enemy within "
                    + TermNumbers.cells(BreachSpell.RADIUS_CELLS) + " that walks on its feet, hidden or not, but a Boss;"
                    + " each walks in again from the start of its lane after " + TermNumbers.seconds(
                    BreachSpell.AWAY_TICKS / TickRate.TICKS_PER_SECOND) + ", with the health and every effect it left"
                    + " with; once a round, from the round after the level opens it");
        };
    }
}
