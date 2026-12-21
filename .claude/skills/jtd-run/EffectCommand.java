import td.dev.DevEffects;
import td.dev.DevField;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.IceKind;
import td.enemy.EnemyMob;
import td.util.TickRate;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * {@code effect <kind> [ticks] [<field>=<value> ...] [ice=<kind>] [on=<i>]} for the Driver and PreviewBoard: puts the
 * effect on every enemy, or on the alive enemy {@code i}, as the dev panel builds it. A field is named by the letters
 * of its dev panel label, any case ({@code slow=} for "Slow %"); one not given takes the panel's starting value, so a new effect kind needs nothing here.
 */
final class EffectCommand {

    private static final int DEFAULT_TICKS = 200;

    private EffectCommand() {
    }

    /** Applies the effect {@code args} names to {@code enemies}, or to the one {@code on=} picks; returns the line to print. */
    static String apply(String args, EnemyMob[] enemies) {
        String[] parts = args.split("\\s+");
        EffectKind kind = EffectKind.valueOf(parts[0].toUpperCase(Locale.ROOT));
        int ticks = DEFAULT_TICKS;
        Map<String, Float> given = new HashMap<>();
        IceKind ice = null;
        int on = -1;
        for (int i = 1; i < parts.length; i++) {
            String[] kv = parts[i].split("=", 2);
            if (kv.length == 1) {
                ticks = Integer.parseInt(kv[0]);
            } else if (kv[0].equalsIgnoreCase("ice")) {
                ice = IceKind.valueOf(kv[1].toUpperCase(Locale.ROOT));
            } else if (kv[0].equalsIgnoreCase("on")) {
                on = Integer.parseInt(kv[1]);
            } else {
                given.put(key(kv[0]), Float.parseFloat(kv[1]));
            }
        }
        var refusal = DevEffects.whyUnusable(kind);
        if (refusal.isPresent()) {
            return "ERROR effect " + kind + ": " + refusal.get();
        }
        List<DevField> fields = DevEffects.enemyFields(kind);
        for (String name : given.keySet()) {
            if (fields.stream().noneMatch(field -> key(field.label()).equals(name))) {
                return "ERROR effect " + kind + ": no field " + name + "; fields are "
                        + fields.stream().map(DevField::label).toList();
            }
        }
        if (ice != null && kind != EffectKind.FREEZE) {
            return "ERROR effect " + kind + ": ice= is for freeze";
        }
        int lasting = ticks;
        List<Float> values = fields.stream()
                .map(field -> given.getOrDefault(key(field.label()),
                        field.equals(DevField.seconds()) ? lasting / TickRate.TICKS_PER_SECOND : field.initial()))
                .toList();
        List<EnemyMob> targets = on < 0 ? List.of(enemies) : alive(enemies, on);
        for (EnemyMob mob : targets) {
            List<Effect> effects = ice != null
                    ? List.of(Effect.freeze(ticks, ice, DamageSink.none()))
                    : DevEffects.enemyEffects(kind, values, DamageSink.none());
            effects.forEach(mob::applyEffect);
        }
        return "OK effect " + kind + " on " + targets.size() + (fields.isEmpty() ? ""
                : " " + fields.stream().map(DevField::label).toList() + "=" + values);
    }

    private static String key(String label) {
        return label.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }

    private static List<EnemyMob> alive(EnemyMob[] enemies, int index) {
        List<EnemyMob> alive = java.util.Arrays.stream(enemies).filter(mob -> !mob.isDead()).toList();
        if (index >= alive.size()) {
            throw new IllegalArgumentException("on=" + index + ", but " + alive.size() + " enemies are alive");
        }
        return List.of(alive.get(index));
    }
}
