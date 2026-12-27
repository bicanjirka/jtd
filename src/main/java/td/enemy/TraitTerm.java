package td.enemy;

import td.term.Term;
import td.term.TermText;

import java.util.Locale;

/** A trait an enemy carries, named for the player. */
public enum TraitTerm implements Term {
    REGENERATION("Regeneration", "heals itself over time"),
    ADRENALINE("Adrenaline", "moves faster the more it is hurt"),
    FOOTWORK("Footwork", "the further it walks the harder it is to hit, and crits throw it off"),
    QUICKSTEP("Quickstep", "walks faster the harder it is to hit"),
    SKITTISH("Skittish", "dodges more the more it is hurt"),
    ADAPTATION("Adaptation", "resists whichever damage type has hit its kind most this level"),
    JAM("Jam", "weakens the towers near it"),
    HIVEMIND("Hivemind", "grows tougher for every ally near it"),
    CRUMBLE("Crumble", "comes apart on its own, so what holds it back wears it down"),
    AIRBORNE("Airborne", "floats over the ground: fire, tar, frost and fallout on it don't reach it"),
    SURE_FOOTED("Sure-footed", "tar and frost on the ground hurt it but can't hold it"),
    UNSTOPPABLE("Unstoppable", "can't be slowed or stopped while a shield holds on it"),
    RAMPARTS("Ramparts", "its plating and insulation are thicker while nothing stops it"),
    TEMPERED("Tempered", "each crit it survives toughens it against the next"),
    STEPPED_BACK("Stepped Back", "leaves the board while others fight in its place"),
    RESTLESS("Restless", "walks every lane of the level in stretches, and is gone for a moment between two"),
    CANDLES("Candles", "each different debuff or hex on it lights a candle, and once the last one lights its faith answers"),
    CONSECRATED("Consecrated", "no debuff and no hex takes hold on it while a shield does"),
    MARTYR("Martyr", "throws off what protects it and runs, as the last phase of its fight begins"),
    SHARED_FAITH("Shared Faith", "its armor and magic resist are the faith of those who walk with it, and each of them killed takes some away"),
    PROCESSION("Procession", "slows to the pace of a procession once its pilgrims walk with it"),
    BLOODLUST("Bloodlust", "charges faster the longer it runs, and no slow takes hold meanwhile"),
    OXHIDE("Oxhide", "starts every charge behind a hide, and nothing stops it while that holds"),
    BEATEN_TRACK("Beaten Track", "runs faster where it ran free on the lap before"),
    CRUST("Crust", "a crust of rock that cold opens"),
    FRENZY("Frenzy", "runs out of its last seal faster and barer than it went in"),
    STASIS("Stasis", "held out of time while it stands: takes less damage, from hits, over time and true damage alike, and its armor and"
            + " magic resist rise"),
    AMBER_SHELL("Amber Shell", "while its seal's shell is whole, only part of each hit gets through"),
    IN_STEP("In Step", "those it calls catch up with it, then walk with it at its pace"),
    PAVISE("Pavise", "carries a great shield through the first phase of its fight, which lets less of every hit through, and"
            + " less still for each of its guards that lives");

    private final String title;
    private final String sentence;

    TraitTerm(String title, String sentence) {
        this.title = title;
        this.sentence = sentence;
    }

    @Override
    public String key() {
        return "trait." + this.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public TermText describe() {
        return TermText.of(this.sentence);
    }
}
