package td.spell;

import td.enemy.EnemyRegistry;
import td.tower.TowerRoster;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * The spells a level gives the player, whichever the act in play gives: who casts each, the casts there are of them, and
 * what they have on the board. {@link PlayerSpells} puts them on the bar beside the towers' and lands the casts.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class LevelSpells {

    private final Supplier<LevelSpellSet> given;
    private final BooleanSupplier endless;
    private final CastStock stock;
    private final RoundCast roundCast;
    private final Map<LevelSpell, LevelSpellCaster> casters = new EnumMap<>(LevelSpell.class);
    // The tick the last settle ran on: what a spell is cast on.
    private int now;
    // The rounds over before the next, or the one out: what opens the advanced spell.
    private int roundsDone;

    /**
     * The spells {@code given} names, cast on {@code enemies} and {@code towers} on {@code ground}, their arrows flying by
     * {@code arrows}; while {@code endless} says so they are always ready and spend nothing.
     */
    public LevelSpells(EnemyRegistry enemies, TowerRoster towers, Supplier<? extends SpellGround> ground, ArrowFlights arrows,
                       Supplier<LevelSpellSet> given, BooleanSupplier endless) {
        this.given = given;
        this.endless = endless;
        this.stock = new CastStock(endless);
        this.roundCast = new RoundCast(endless);
        for (LevelSpell spell : LevelSpell.values()) {
            this.casters.put(spell, switch (spell) {
                case MORALE -> new MoraleSpell(enemies, towers, () -> ground.get().board(), () -> this.now, this.stock);
                case BREACH -> new BreachSpell(enemies, () -> ground.get().board(), () -> this.now, this.roundCast);
                case AMBER -> new AmberSpell(enemies, ground, () -> this.now, this.stock);
                case HONEY -> new HoneySpell(enemies, ground, () -> this.now, this.roundCast);
                case ARCHERS -> new ArcherSpell(enemies, ground, arrows, () -> this.now, this.stock);
                case SPLASH -> new SplashSpell(enemies, ground, () -> this.now, this.roundCast);
            });
        }
    }

    /** The spells the act in play gives. */
    LevelSpellSet given() {
        return this.given.get();
    }

    /** What casts {@code spell}. */
    LevelSpellCaster casterOf(LevelSpell spell) {
        return this.casters.get(spell);
    }

    /** The casts of {@code spell} there are, were it ready. */
    int castsOf(LevelSpell spell) {
        return spell.advanced() ? 1 : this.stock.held();
    }

    /** Whether the level has not opened {@code spell} yet. */
    boolean locked(LevelSpell spell) {
        return spell.advanced() && this.roundCast.locked();
    }

    /** Whether its spells are always ready. */
    boolean castEndlessly() {
        return this.endless.getAsBoolean();
    }

    /** Each tick, before any cast lands: what each spell holds does its work, on enemies only while {@code enemiesOut}. */
    void settle(int gameTime, boolean enemiesOut) {
        this.now = gameTime;
        for (LevelSpellCaster caster : this.casters.values()) {
            caster.settle(gameTime, enemiesOut);
        }
    }

    /**
     * A round won: one more cast of the basic spell is held, what every spell holds ends, and the advanced one opens once
     * enough rounds are won.
     */
    public void roundWon() {
        this.stock.roundWon();
        this.casters.values().forEach(caster -> caster.roundOver(this.now));
        this.roundsDone++;
        this.roundCast.roundsDone(this.roundsDone, this.given().advancedAfterWave());
    }

    /** Debug: {@code rounds} rounds are passed over: the stock is as if each was won. */
    public void roundsSkipped(int rounds) {
        for (int round = 0; round < rounds; round++) {
            this.stock.roundWon();
        }
    }

    /** Round {@code round}, counted from 0, is sent: the advanced spell opens once enough rounds are won, and renews. */
    public void roundSent(int round) {
        this.roundsDone = round;
        this.roundCast.roundSent(round, this.given().advancedAfterWave());
        this.letGo();
    }

    /** The board is cleared: what every spell holds is let go. */
    public void letGo() {
        this.casters.values().forEach(LevelSpellCaster::letGo);
    }

    /** Whether the advanced spell opened with the round won last, however long ago that was. */
    public boolean lastRoundOpenedAdvanced() {
        return this.roundsDone == this.given().advancedAfterWave();
    }

    /** Any thread: the casts of the basic spell in stock, which a save keeps. */
    public int stock() {
        return this.stock.held();
    }

    /** What the spells have on the board now. */
    public List<LevelSpellMark> marks() {
        List<LevelSpellMark> marks = new ArrayList<>();
        for (LevelSpellCaster caster : this.casters.values()) {
            marks.addAll(caster.marks());
        }
        return marks;
    }

    /** Puts {@code stock} casts of the basic spell back, and the advanced one as {@code roundsDone} rounds over leave it. */
    void restore(int stock, int roundsDone) {
        this.letGo();
        this.stock.restore(stock);
        this.roundCast.clear();
        this.roundsDone = roundsDone;
        this.roundCast.roundsDone(roundsDone, this.given().advancedAfterWave());
    }

    /** A level unloaded: nothing held, the casts as a level starts with them. */
    void clear() {
        this.letGo();
        this.stock.restore(CastStock.AT_START);
        this.roundCast.clear();
        this.roundsDone = 0;
    }
}
