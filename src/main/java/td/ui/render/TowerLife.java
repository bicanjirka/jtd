package td.ui.render;

import java.util.Optional;

/**
 * What every tower shows of its life. Progress values rest at 1 when nothing runs. {@link #awake()} is a tower at rest;
 * every other life is built from it with the {@code with} copies.
 *
 * @param wake         how far the tower has woken: 0 asleep, 1 awake
 * @param drained      how much of its strength something takes from it: 0 none
 * @param jammed       whether something slows its fire or shortens its reach
 * @param blinded      whether something has put out its sight
 * @param lit          whether a light stands on it
 * @param answer       how far its answer to what just happened has run
 * @param glint        how far the glint running over it has run
 * @param glintPart    the part the glint runs over
 * @param change       how far its change of look has run
 * @param changedFrom  the look it is changing from, while a change runs
 * @param nextTierNear whether its next tier is nearly within reach
 * @param wind         how hard the wind pulls at what hangs off it: 0 still
 * @param taught       whether a light that lights it teaches it as its apprentice
 * @param sanctuary    whether a light that lights it keeps every jam and blinding off it
 * @param tierWaiting  whether a tier it has opened waits with nothing bought in it
 */
public record TowerLife(float wake, float drained, boolean jammed, boolean blinded, boolean lit, float answer, float glint,
                        GlintPart glintPart, float change, Optional<TowerLook> changedFrom, boolean nextTierNear,
                        float wind, boolean taught, boolean sanctuary, boolean tierWaiting) {

    private static final TowerLife AWAKE = new TowerLife(1f, 0f, false, false, false, 1f, 1f, GlintPart.FOOTING, 1f,
            Optional.empty(), false, 0f, false, false, false);

    /** A tower awake and at rest: nothing runs. */
    public static TowerLife awake() {
        return AWAKE;
    }

    /** How a light that stands on it shows round its footing. */
    public FootingLight footingLight() {
        if (!this.lit) {
            return FootingLight.DARK;
        }
        return this.sanctuary ? FootingLight.CLOSED : FootingLight.EDGED;
    }

    public TowerLife withWake(float woken) {
        return woken == this.wake ? this : new TowerLife(woken, this.drained, this.jammed, this.blinded, this.lit, this.answer,
                this.glint, this.glintPart, this.change, this.changedFrom, this.nextTierNear, this.wind, this.taught,
                this.sanctuary, this.tierWaiting);
    }

    /** This life with {@code taken} of its strength drained, by a jam ({@code jam}), its sight put out ({@code blind}) or both. */
    public TowerLife withDisruption(float taken, boolean jam, boolean blind) {
        return taken == this.drained && jam == this.jammed && blind == this.blinded ? this : new TowerLife(this.wake, taken, jam, blind, this.lit,
                this.answer, this.glint, this.glintPart, this.change, this.changedFrom, this.nextTierNear, this.wind,
                this.taught, this.sanctuary, this.tierWaiting);
    }

    /** This life as the lights that stand on it show it: lit, answering, teaching or sheltering it. */
    public TowerLife withLight(boolean shone, float answered, boolean apprentice, boolean sheltered) {
        return shone == this.lit && answered == this.answer && apprentice == this.taught
                && sheltered == this.sanctuary ? this : new TowerLife(this.wake, this.drained, this.jammed, this.blinded, shone,
                answered, this.glint, this.glintPart, this.change, this.changedFrom, this.nextTierNear, this.wind,
                apprentice, sheltered, this.tierWaiting);
    }

    /** This life with a glint {@code run} of the way over {@code part}. */
    public TowerLife withGlint(float run, GlintPart part) {
        return new TowerLife(this.wake, this.drained, this.jammed, this.blinded, this.lit, this.answer, run, part, this.change,
                this.changedFrom, this.nextTierNear, this.wind, this.taught, this.sanctuary, this.tierWaiting);
    }

    /** This life with a change of look {@code run} of the way from {@code from}, while one runs. */
    public TowerLife withChange(float run, Optional<TowerLook> from) {
        return new TowerLife(this.wake, this.drained, this.jammed, this.blinded, this.lit, this.answer, this.glint, this.glintPart,
                run, from, this.nextTierNear, this.wind, this.taught, this.sanctuary, this.tierWaiting);
    }

    public TowerLife withNextTierNear(boolean near) {
        return near == this.nextTierNear ? this : new TowerLife(this.wake, this.drained, this.jammed, this.blinded, this.lit,
                this.answer, this.glint, this.glintPart, this.change, this.changedFrom, near, this.wind, this.taught,
                this.sanctuary, this.tierWaiting);
    }

    public TowerLife withWind(float pull) {
        return pull == this.wind ? this : new TowerLife(this.wake, this.drained, this.jammed, this.blinded, this.lit, this.answer,
                this.glint, this.glintPart, this.change, this.changedFrom, this.nextTierNear, pull, this.taught,
                this.sanctuary, this.tierWaiting);
    }

    public TowerLife withTierWaiting(boolean waiting) {
        return waiting == this.tierWaiting ? this : new TowerLife(this.wake, this.drained, this.jammed, this.blinded, this.lit,
                this.answer, this.glint, this.glintPart, this.change, this.changedFrom, this.nextTierNear, this.wind,
                this.taught, this.sanctuary, waiting);
    }

    /** Where on a tower a glint runs. */
    public enum GlintPart {
        FOOTING,
        BODY,
        HEAD,
        LAMP
    }
}
