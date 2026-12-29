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

/** What the spells a level gives let be heard: Morale as it is cast, and the Breach as the level opens it, as it is cast and as those it took are back. */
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
                case AmberMark _, HoneyMark _, ArcherMark _, SplashMark _ -> {
                }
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

    /** Told once a level, as it is first the player's: that a round sent renews it is no news. Opened as a boss fell, it waits. */
    private void listOpened(SpellBar.Slot slot) {
        if (!this.holdsOpened && slot.state() != SpellBar.State.LOCKED && slot.offering().isPresent() && slot.offering().get().spell() == LevelSpell.BREACH) {
            this.heard.add(Sounding.stands(Cue.UI_SPELL_READY_BREACH, new SoundSource.Slot(slot.source().word())));
        }
    }
}
