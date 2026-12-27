package td.sound.listen;

import td.enemy.AbilityCast;
import td.enemy.AbilityTerm;
import td.enemy.BodyArchetype;
import td.enemy.CastFamily;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.EnemyRegistry;
import td.enemy.MobKinCallBack;
import td.enemy.MobMoments.Moment;
import td.enemy.PhaseTurn;
import td.sound.scene.Cue;
import td.sound.scene.Fight;
import td.sound.scene.FightStage;
import td.sound.scene.FightTheme;
import td.sound.scene.FightVoice;
import td.sound.scene.SoundSource;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * The storm's twins: what they let be heard, and where their fight stands for the music. A twin is known by its body, so
 * one called back is one too.
 */
final class TwinsFightReader {

    /** How many it takes for all of them to be down: one that fell before the other came is no end. */
    private static final int BOTH = 2;
    /** How many pulses the count has, one as each of its equal parts begins. */
    private static final int COUNTED = 10;

    private final PhaseTurn turn;
    private final SoundingList heard;
    /** Those the board has shown, dead ones too. */
    private final List<DefinedEnemyMob> twins;
    /** The one that stands while its fallen kin can still be kept down. */
    private final Optional<DefinedEnemyMob> survivor;

    TwinsFightReader(EnemyRegistry enemies, PhaseTurn turn, SoundingList heard) {
        this.turn = turn;
        this.heard = heard;
        this.twins = twinsOf(enemies);
        this.survivor = survivorOf(this.twins);
    }

    private static List<DefinedEnemyMob> twinsOf(EnemyRegistry enemies) {
        List<DefinedEnemyMob> twins = new ArrayList<>();
        for (EnemyMob enemy : enemies.getEnemies()) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (isTwin(mob) && EnemySoundings.isShown(mob)) {
                twins.add(mob);
            }
        }
        return twins;
    }

    private static Optional<DefinedEnemyMob> survivorOf(List<DefinedEnemyMob> twins) {
        for (DefinedEnemyMob twin : twins) {
            Optional<MobKinCallBack> bond = twin.appearance().mechanic(MobKinCallBack.class);
            if (!twin.isDead() && bond.isPresent() && bond.get().rising().isPresent()) {
                return Optional.of(twin);
            }
        }
        return Optional.empty();
    }

    /** Adds what is heard of them. */
    void list() {
        for (DefinedEnemyMob twin : this.twins) {
            if (!twin.isDead()) {
                this.listLiving(twin);
            }
        }
        if (this.survivor.isPresent()) {
            this.listFall(this.survivor.get());
            this.listCount(this.survivor.get());
        }
        if (this.areAllDown()) {
            this.listEnd();
        }
    }

    private void listLiving(DefinedEnemyMob twin) {
        this.heard.addStanding(twin.caller().isPresent() ? Cue.BOSS_REBORN : Cue.BOSS_ARRIVE, sourceOf(twin), twin.getX());
        // It jams the towers near it just then.
        if (isThunder(twin) && twin.validTarget() && twin.definition().disruption().isPresent() && !twin.inDaylight()) {
            this.heard.addStanding(Cue.BOSS_THUNDER_RUMBLE, sourceOf(twin), twin.getX());
        }
        Optional<AbilityCast> cast = twin.moments().lastAbilityCast();
        if (cast.isEmpty()) {
            return;
        }
        if (isThunder(twin) && cast.get().family() == CastFamily.HEX) {
            this.heard.addKept(Cue.BOSS_THUNDER_CLAP, sourceOf(twin), cast.get().tick(), twin.getX());
        } else if (isLightning(twin) && cast.get().family() == CastFamily.BOON) {
            this.heard.addRecent(Cue.BOSS_LIGHTNING_SPRINT, sourceOf(twin), cast.get().tick(), twin.getX());
        }
    }

    private void listFall(DefinedEnemyMob standing) {
        OptionalInt since = standing.moments().ticksSince(Moment.KIN_FELL, this.heard.time());
        Optional<DefinedEnemyMob> fallen = this.lastFallen();
        if (since.isPresent() && fallen.isPresent()) {
            this.heard.addKept(Cue.BOSS_TWIN_FALLS, sourceOf(standing), this.heard.tickOf(since.getAsInt()), fallen.get().getX());
        }
    }

    private void listCount(DefinedEnemyMob standing) {
        if (!this.isHeldFor(standing)) {
            int counted = (int) (standing.appearance().waited(AbilityTerm.BOND) * COUNTED) + 1;
            this.heard.addKept(Cue.BOSS_BOND_COUNT, sourceOf(standing), counted, standing.getX());
        }
    }

    private void listEnd() {
        for (DefinedEnemyMob twin : this.twins) {
            if (twin.fate() == EnemyInspection.Fate.LEAKED) {
                return;
            }
        }
        Optional<DefinedEnemyMob> last = this.lastFallen();
        if (last.isPresent()) {
            OptionalInt since = last.get().moments().ticksSince(Moment.DEATH, this.heard.time());
            if (since.isPresent()) {
                this.heard.addKept(Cue.BOSS_END, sourceOf(last.get()), this.heard.tickOf(since.getAsInt()), last.get().getX());
            }
        }
    }

    /** Where the fight stands; empty while none of them has been seen. */
    Optional<Fight> fight() {
        if (this.twins.isEmpty()) {
            return Optional.empty();
        }
        if (this.survivor.isPresent()) {
            FightStage stage = this.isHeldFor(this.survivor.get()) ? FightStage.HELD : FightStage.COUNTS;
            return Optional.of(Fight.of(FightTheme.TWINS, stage, 0).withVoices(this.standing()));
        }
        FightStage stage = this.areAllDown() ? FightStage.OVER : FightStage.STANDS;
        return Optional.of(Fight.of(FightTheme.TWINS, stage, this.force()).withVoices(this.standing()));
    }

    /**
     * Whether the game stands still for the fall {@code standing} has seen, or is about to: that comes a tick after the fall,
     * later for one in ice, and until then nothing is counted aloud, or the count would begin twice.
     */
    private boolean isHeldFor(DefinedEnemyMob standing) {
        return this.turn.isOn() || standing.appearance().phase().shown() == 0;
    }

    private boolean areAllDown() {
        for (DefinedEnemyMob twin : this.twins) {
            if (!twin.isDead()) {
                return false;
            }
        }
        return this.twins.size() >= BOTH;
    }

    private int force() {
        for (DefinedEnemyMob twin : this.twins) {
            if (twin.caller().isPresent()) {
                return 1;
            }
        }
        return 0;
    }

    private Set<FightVoice> standing() {
        Set<FightVoice> standing = EnumSet.noneOf(FightVoice.class);
        for (DefinedEnemyMob twin : this.twins) {
            if (!twin.isDead()) {
                standing.add(isThunder(twin) ? FightVoice.FIRST : FightVoice.SECOND);
            }
        }
        return standing;
    }

    /** The one that died last, the first listed of two that died at once. One whose death has no tick yet has only just died. */
    private Optional<DefinedEnemyMob> lastFallen() {
        Optional<DefinedEnemyMob> last = Optional.empty();
        int least = Integer.MAX_VALUE;
        for (DefinedEnemyMob twin : this.twins) {
            int since = twin.moments().ticksSince(Moment.DEATH, this.heard.time()).orElse(-1);
            if (twin.isDead() && since < least) {
                last = Optional.of(twin);
                least = since;
            }
        }
        return last;
    }

    private static SoundSource sourceOf(DefinedEnemyMob twin) {
        return new SoundSource.Enemy(twin.id());
    }

    /** Whether {@code mob} is one of them, whose fight is told here alone. */
    static boolean isTwin(DefinedEnemyMob mob) {
        return isThunder(mob) || isLightning(mob);
    }

    private static boolean isThunder(DefinedEnemyMob mob) {
        return mob.definition().archetype() == BodyArchetype.THUNDER;
    }

    private static boolean isLightning(DefinedEnemyMob mob) {
        return mob.definition().archetype() == BodyArchetype.LIGHTNING;
    }
}
