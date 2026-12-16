package td.enemy;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.Locale;

/**
 * The ordered difficulty ladder every enemy, wave and kill is expressed in. Declaration order is
 * ladder order. A rank's rules are a term: how long a freeze can hold it, and for a Boss what it plays by.
 */
public enum Rank implements Term {

    GRUNT(1.0f, 3f),
    SOLDIER(1.3f, 2f),
    VETERAN(1.7f, 1.25f),
    ELITE(2.2f, 0.8f),
    CHAMPION(3.0f, 0.5f),
    BOSS(3.0f, 1f / 3f);

    private final float scoreMultiplier;
    private final float freezeDrain;

    Rank(float scoreMultiplier, float freezeDrain) {
        this.scoreMultiplier = scoreMultiplier;
        this.freezeDrain = freezeDrain;
    }

    /** How fast walking wins back time frozen: seconds of it for every second walked. */
    public float freezeDrain() {
        return this.freezeDrain;
    }

    /** What a kill paying {@code bounty} at this rank scores, unless it is a Boss with a score of its own. */
    public int scoreFor(int bounty) {
        return Math.round(bounty * this.scoreMultiplier);
    }

    /**
     * Whether what another enemy does moves it or turns back its steps or its health: a shove, a rewind, a turn of time,
     * a lane turned over. Nothing does to a Boss.
     */
    public boolean swayedByOthers() {
        return this != BOSS;
    }

    @Override
    public String key() {
        return "rank." + this.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String title() {
        return this.name().charAt(0) + this.name().substring(1).toLowerCase(Locale.ROOT);
    }

    @Override
    public TermText describe() {
        // Walking drains the meter that time under a freeze fills, so the two balance at this share of the time.
        TermText held = TermText.format("each second a {} holds it makes the next one shorter (a second held halves it,"
                + " two leave a third), and every second it walks wins back " + TermNumbers.seconds(this.freezeDrain)
                + " of that, so however many towers keep at it, a {} holds it at most "
                + TermNumbers.percent(this.freezeDrain / (1f + this.freezeDrain)) + " of the time", EffectKind.FREEZE,
                EffectKind.FREEZE);
        return this.paysAndScores().plus("; ").plus(held);
    }

    private TermText paysAndScores() {
        if (this == BOSS) {
            return TermText.of("it takes every life if it gets through, unless its sheet gives a number, and takes no affix,"
                    + " and its kill pays its bounty but scores a score of its own: twice that score where it enters, once"
                    + " at the exit");
        }
        return TermText.of(this.scoreMultiplier == 1f ? "a kill scores its bounty"
                : "a kill scores " + TermNumbers.number(this.scoreMultiplier) + " times its bounty");
    }
}
