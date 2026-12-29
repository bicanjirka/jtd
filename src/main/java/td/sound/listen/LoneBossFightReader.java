package td.sound.listen;

import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobErrand;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPhase;
import td.sound.scene.Fight;
import td.sound.scene.FightStage;
import td.sound.scene.FightTheme;
import td.sound.scene.FightVoice;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/** Where the fight with a boss that comes alone stands, for the music: it grows with what the boss does, or with its phases. */
final class LoneBossFightReader {

    private static final Set<FightVoice> SHUT = Set.of(FightVoice.SHUT);
    private static final Set<FightVoice> OPEN = Set.of(FightVoice.OPEN);
    private static final Set<FightVoice> AT_FIRST = Set.of(FightVoice.LEADER);
    private static final Set<FightVoice> CHANGED = Set.of(FightVoice.LEADER_CHANGED);

    /** Of each boss that has music of its own. */
    private static final Map<BodyArchetype, Reading> READINGS = Map.of(
            BodyArchetype.KEEPER, (mob, stage, time) -> Fight.of(FightTheme.KEEPER, stage, keepersForce(mob, time)),
            BodyArchetype.MONOLITH, (mob, stage, _) -> Fight.of(FightTheme.MONOLITH, stage, mob.appearance().phase().reached()),
            BodyArchetype.HAUNTING, (mob, stage, _) -> hauntingsFight(mob, stage),
            BodyArchetype.GRANDMASTER, (mob, stage, _) -> grandmastersFight(mob, stage),
            BodyArchetype.CALDERA, (mob, stage, _) -> Fight.of(FightTheme.CALDERA, stage, mob.appearance().phase().reached())
                    .withVoices(CalderaSoundings.isOpen(mob) ? OPEN : SHUT),
            BodyArchetype.WARDEN, (mob, stage, time) -> wardensFight(mob, stage, time));

    /** Whose voices the Grandmaster's Knights have: the first is the last to fall silent. */
    private static final List<FightVoice> KNIGHTS =
            List.of(FightVoice.FIRST, FightVoice.SECOND, FightVoice.THIRD, FightVoice.FOURTH, FightVoice.FIFTH);

    private LoneBossFightReader() {
    }

    /** What the music is to know of one boss's fight. */
    @FunctionalInterface
    private interface Reading {
        Fight of(DefinedEnemyMob mob, FightStage stage, int time);
    }

    /** Empty while the board has shown none that has music, and once it got through; one that fell only where none lives. */
    static Optional<Fight> fightIn(EnemyMob[] enemies, int time) {
        Optional<Fight> over = Optional.empty();
        for (EnemyMob enemy : enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            BodyArchetype body = mob.definition().archetype();
            if (READINGS.containsKey(body) && EnemySoundings.isShown(mob) && mob.fate() != EnemyInspection.Fate.LEAKED) {
                Fight fight = READINGS.get(body).of(mob, mob.isDead() ? FightStage.OVER : FightStage.STANDS, time);
                if (!mob.isDead()) {
                    return Optional.of(fight);
                }
                over = over.isPresent() ? over : Optional.of(fight);
            }
        }
        return over;
    }

    /** Its first two phases are one to the music. While others fight in its place it is no more unseen than gone: that is their phase. */
    private static Fight hauntingsFight(DefinedEnemyMob haunting, FightStage stage) {
        MobErrand errand = haunting.appearance().errand();
        boolean unseen = haunting.isHidden() || errand.isAway() && !errand.waitsForSent();
        return Fight.of(FightTheme.HAUNTING, stage, Math.max(0, haunting.appearance().phase().reached() - 1))
                .withUnseen(unseen && stage != FightStage.OVER);
    }

    /** As many voices as Knights of the last he brought still fight, and his own while he is on the board. */
    private static Fight grandmastersFight(DefinedEnemyMob king, FightStage stage) {
        int phase = king.appearance().phase().reached();
        Set<FightVoice> voices = EnumSet.noneOf(FightVoice.class);
        for (DefinedEnemyMob knight : GrandmasterSoundings.lastBroughtBy(king)) {
            if (!knight.isDead() && voices.size() < KNIGHTS.size()) {
                voices.add(KNIGHTS.get(voices.size()));
            }
        }
        if (!king.appearance().errand().isAway()) {
            boolean changed = phase > 1 || !king.appearance().errand().sent().isEmpty();
            voices.add(changed ? FightVoice.LEADER_CHANGED : FightVoice.LEADER);
        }
        return Fight.of(FightTheme.GRANDMASTER, stage, phase).withVoices(voices);
    }

    /** It grows harder only with her frenzy. Once out of a seal she walks to other music, and in one she has withdrawn. */
    private static Fight wardensFight(DefinedEnemyMob warden, FightStage stage, int time) {
        MobPhase phase = warden.appearance().phase();
        boolean frenzied = phase.reached() == phase.count() - 1;
        OptionalInt hatched = warden.moments().ticksSince(Moment.HATCHED, time);
        // Her next phase begins a tick after she hatched: until then nobody knows whether she walks or runs.
        boolean hatches = hatched.isPresent() && hatched.getAsInt() == 0;
        boolean sealed = stage == FightStage.STANDS && (hatches || WardenSoundings.isSealed(warden));
        return Fight.of(FightTheme.WARDEN, sealed ? FightStage.WITHDRAWN : stage, frenzied ? 1 : 0)
                .withVoices(hatched.isPresent() ? CHANGED : AT_FIRST);
    }

    /** By what he did and not by his phase, which may come before he does it: held, he does it later. */
    private static int keepersForce(DefinedEnemyMob keeper, int time) {
        if (keeper.moments().ticksSince(Moment.TURNED_ABOUT, time).isPresent()) {
            return 2;
        }
        return keeper.moments().ticksSince(Moment.STOOD, time).isPresent() ? 1 : 0;
    }
}
