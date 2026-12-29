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

    private static final String STOCK_TERMS = "the level starts with " + CastStock.AT_START + " cast and each round won "
            + "adds one, at most " + CastStock.MOST + " held";
    private static final String ROUND_TERMS = "once a round, once the level has opened it";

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
            case MORALE -> TermText.of("cast on an enemy, hidden or not: ").plus(EffectKind.DAZED).plus(", ")
                    .plus(EffectKind.PRIORITY).plus(" and ").plus(EffectKind.REVEALED).plus(" for "
                            + TermNumbers.seconds(MoraleSpell.HOLD_TICKS / TickRate.TICKS_PER_SECOND)
                            + ", the last two even on an enemy that nothing stops; cast on a tower that attacks: ").plus(TowerTerm.HASTE)
                    .plus(" for " + TermNumbers.seconds(MoraleSpell.HASTE_TICKS / TickRate.TICKS_PER_SECOND)
                            + "; " + STOCK_TERMS);
            case BREACH -> TermText.of("the floor opens under every enemy within "
                    + TermNumbers.cells(BreachSpell.RADIUS_CELLS) + " that walks on its feet, hidden or not, but a Boss;"
                    + " after " + TermNumbers.seconds(BreachSpell.AWAY_TICKS / TickRate.TICKS_PER_SECOND)
                    + " each walks in again from the start of its lane, with the health and effects it left with; "
                    + ROUND_TERMS);
        };
    }
}
