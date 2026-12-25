package td.fixtures;

import td.term.TermText;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;
import td.tower.upgrade.Mechanic;

import java.util.Locale;
import java.util.Optional;

/** A mechanic that only gives its tower a spell the player casts, for testing how cooldowns run apart from content. */
public final class FakeSpellMechanic implements Mechanic {

    private final Optional<SpellCooldown> cooldown;

    private FakeSpellMechanic(Cooldown cooldown) {
        this.cooldown = Optional.of(new SpellCooldown(cooldown));
    }

    /** A spell named {@code title} whose cooldown lasts {@code ticks}. */
    public static FakeSpellMechanic lasting(String title, int ticks) {
        FakeTerm spell = new FakeTerm("fake." + title.toLowerCase(Locale.ROOT), title, TermText.of("a fake spell"));
        return new FakeSpellMechanic(new Cooldown(spell, ticks, TermText.of("nothing shortens it")));
    }

    @Override
    public Optional<SpellCooldown> cooldown() {
        return this.cooldown;
    }

    @Override
    public TermText describe() {
        return TermText.of("lets the player cast a spell");
    }
}
