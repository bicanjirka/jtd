package td.sound.listen;

import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.spell.AmberMark;
import td.spell.ArcherMark;
import td.spell.BreachMark;
import td.spell.HoneyMark;
import td.spell.LevelSpell;
import td.spell.LevelSpellMark;
import td.spell.LevelSpells;
import td.spell.MoraleMark;
import td.spell.SpellBar;
import td.spell.SplashMark;
import td.tower.Tower;
import td.wave.WaveClock;

import java.util.List;

/** What the spells a level gives let be heard: each as it is cast, what comes of it later, and an advanced one as the level opens it. */
final class LevelSpellSoundings {

    private final List<LevelSpellMark> marks;
    private final SpellBar bar;
    /** Whether what opened with the end of the last round waits. */
    private final boolean holdsOpened;
    private final SoundingList heard;

    LevelSpellSoundings(LevelSpells spells, SpellBar bar, WaveClock waves, FallWait falls, SoundingList heard) {
        this.marks = spells.marks();
        this.bar = bar;
        this.holdsOpened = spells.lastRoundOpenedAdvanced() && falls.holds(waves.endTick());
        this.heard = heard;
    }

    void list() {
        for (LevelSpellMark mark : this.marks) {
            switch (mark) {
                case MoraleMark morale -> this.listMorale(morale);
                case BreachMark breach -> this.listBreach(breach);
                case AmberMark amber -> this.listAmber(amber);
                case ArcherMark archers -> this.listArchers(archers);
                case SplashMark splash -> this.listSplash(splash);
                case HoneyMark honey -> this.heard.addRecent(Cue.SP_HONEY, SoundSource.game(), honey.from(), honey.edge() / 2);
            }
        }
        for (SpellBar.Slot slot : this.bar.slots()) {
            this.listOpened(slot);
        }
    }

    private void listMorale(MoraleMark mark) {
        if (mark.enemy().isPresent()) {
            EnemyMob enemy = mark.enemy().get();
            long id = enemy.accept(EnemyMobVisitor.AS_DEFINED).id();
            this.heard.addKept(Cue.SP_MORALE, new SoundSource.Enemy(id), mark.from(), enemy.getX());
        }
        if (mark.tower().isPresent()) {
            Tower tower = mark.tower().get();
            this.heard.addKept(Cue.SP_MORALE, this.heard.towerAt(tower), mark.from(), tower.getX());
        }
    }

    private void listBreach(BreachMark mark) {
        this.heard.addKept(Cue.SP_BREACH, SoundSource.game(), mark.from(), mark.at().x());
        if (this.heard.time() >= mark.until() && !mark.taken().isEmpty()) {
            this.heard.addKept(Cue.SP_BREACH_RETURN, SoundSource.game(), mark.until(), mark.taken().getFirst().back().position().x());
        }
    }

    /** One that slid off its carrier is not told until it is taken up; one cast right onto an enemy is told as the cast alone. */
    private void listAmber(AmberMark mark) {
        if (!mark.isShed()) {
            this.heard.addRecent(Cue.SP_AMBER, SoundSource.game(), mark.laid(), mark.at().x());
        }
        if (mark.carrier().isPresent() && (mark.isShed() || mark.from() > mark.laid())) {
            EnemyMob carrier = mark.carrier().get();
            long id = carrier.accept(EnemyMobVisitor.AS_DEFINED).id();
            this.heard.addRecent(Cue.SP_AMBER_TAKEN, new SoundSource.Enemy(id), mark.from(), carrier.getX());
        }
    }

    /** All posts as one source: volleys of two that fall together are one sound. */
    private void listArchers(ArcherMark mark) {
        this.heard.addRecent(Cue.SP_ARCHERS, SoundSource.game(), mark.from(), mark.at().x());
        if (!mark.aims().isEmpty()) {
            this.heard.addRecent(Cue.SP_ARCHERS_SHOT, SoundSource.game(), mark.shot(), mark.at().x());
        }
    }

    /** The leap, the water that runs back with whom it takes, and the pond closing over them. */
    private void listSplash(SplashMark mark) {
        this.heard.addRecent(Cue.SP_SPLASH, SoundSource.game(), mark.from(), mark.at().x());
        this.heard.addRecent(Cue.SP_SPLASH_EBB, SoundSource.game(), mark.ebbs(), mark.at().x());
        this.heard.addRecent(Cue.SP_SPLASH_HOME, SoundSource.game(), mark.home(), mark.at().x());
    }

    /** Told once a level, as it is first the player's: that a round sent renews it is no news. Opened as a boss fell, it waits. */
    private void listOpened(SpellBar.Slot slot) {
        if (this.holdsOpened || slot.state() == SpellBar.State.LOCKED || slot.offering().isEmpty()) {
            return;
        }
        if (slot.offering().get().spell() == LevelSpell.BREACH) {
            this.listOpened(Cue.UI_SPELL_READY_BREACH, slot);
        } else if (slot.offering().get().spell() == LevelSpell.HONEY) {
            this.listOpened(Cue.UI_SPELL_READY_HONEY, slot);
        }
    }

    private void listOpened(Cue cue, SpellBar.Slot slot) {
        this.heard.add(Sounding.stands(cue, new SoundSource.Slot(slot.source().word())));
    }
}
