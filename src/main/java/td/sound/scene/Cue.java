package td.sound.scene;

/**
 * Every sound the game can ask for, by what it stands for and not by how it sounds. A value needs its files: they carry
 * its {@link #id()} as their name. What is hashed of a cue is its {@code id()}, since an enum's own hash differs from one
 * run of the program to the next.
 */
public enum Cue {
    AMB_RAIN("amb.rain", CueKind.LOOP),
    AMB_THUNDER_FAR("amb.thunder.far", CueKind.SCATTERED),
    AMB_WIND("amb.wind", CueKind.LOOP),

    SIG_BONUS("sig.bonus", CueKind.ONCE),
    SIG_DEFEAT("sig.defeat", CueKind.ONCE),
    SIG_LIFE_LAST("sig.life.last", CueKind.ONCE),
    SIG_LIFE_LOST("sig.life.lost", CueKind.ONCE),
    SIG_VICTORY("sig.victory", CueKind.ONCE),
    SIG_WAVE_CLEAR("sig.wave.clear", CueKind.ONCE),
    SIG_WAVE_START("sig.wave.start", CueKind.ONCE),

    BOSS_ARRIVE("boss.arrive", CueKind.ONCE),
    BOSS_BOND_COUNT("boss.bond.count", CueKind.ONCE),
    BOSS_DOWN("boss.down", CueKind.ONCE),
    BOSS_END("boss.end", CueKind.ONCE),
    BOSS_LIGHTNING_SPRINT("boss.lightning.sprint", CueKind.ONCE),
    BOSS_PHASE("boss.phase", CueKind.ONCE),
    BOSS_REBORN("boss.reborn", CueKind.ONCE),
    BOSS_THUNDER_CLAP("boss.thunder.clap", CueKind.ONCE),
    BOSS_THUNDER_RUMBLE("boss.thunder.rumble", CueKind.LOOP),
    BOSS_TWIN_FALLS("boss.twin.falls", CueKind.ONCE),

    TW_AERIE_HIT("tw.aerie.hit", CueKind.ONCE),
    TW_AERIE_LAUNCH("tw.aerie.launch", CueKind.ONCE),
    TW_AERIE_RELEASE("tw.aerie.release", CueKind.ONCE),
    TW_BURST_ARC("tw.burst.arc", CueKind.ONCE),
    TW_BURST_DOOMBITE("tw.burst.doombite", CueKind.ONCE),
    TW_BURST_SOUL("tw.burst.soul", CueKind.ONCE),
    TW_BURST_SPLASH("tw.burst.splash", CueKind.ONCE),
    TW_BURST_THROW("tw.burst.throw", CueKind.ONCE),
    TW_BURST_THROW_HEXER("tw.burst.throw.hexer", CueKind.ONCE),
    TW_BURST_THROW_STORMCALLER("tw.burst.throw.stormcaller", CueKind.ONCE),
    TW_MORTAR_BLAST("tw.mortar.blast", CueKind.ONCE),
    TW_MORTAR_LAUNCH("tw.mortar.launch", CueKind.ONCE),
    TW_MORTAR_NUKE("tw.mortar.nuke", CueKind.ONCE),
    TW_OBELISK_FIELD("tw.obelisk.field", CueKind.LOOP),
    TW_OBELISK_KNELL("tw.obelisk.knell", CueKind.ONCE),
    TW_OBELISK_RUNE("tw.obelisk.rune", CueKind.ONCE),
    TW_OBELISK_YESTERDAY("tw.obelisk.yesterday", CueKind.ONCE),
    TW_RESUMED("tw.resumed", CueKind.ONCE),
    TW_SCORCHER_FLAME("tw.scorcher.flame", CueKind.LOOP),
    TW_SCORCHER_LEAP("tw.scorcher.leap", CueKind.ONCE),
    TW_SHATTER("tw.shatter", CueKind.ONCE),
    TW_SNIPER_EXECUTE("tw.sniper.execute", CueKind.ONCE),
    TW_SNIPER_HIT("tw.sniper.hit", CueKind.ONCE),
    TW_SNIPER_RICOCHET("tw.sniper.ricochet", CueKind.ONCE),
    TW_SNIPER_SHOT("tw.sniper.shot", CueKind.ONCE),
    TW_SNIPER_SNAP("tw.sniper.snap", CueKind.ONCE),
    TW_STOPPED("tw.stopped", CueKind.ONCE),

    LOOP_BACKLASH("loop.backlash", CueKind.LOOP),
    LOOP_BLIND("loop.blind", CueKind.LOOP),
    LOOP_ENEMY_AURA("loop.enemy.aura", CueKind.LOOP),
    LOOP_ICESHOCKWAVE("loop.iceshockwave", CueKind.LOOP),
    LOOP_JAM("loop.jam", CueKind.LOOP),
    LOOP_SCORCHER_FROST("loop.scorcher.frost", CueKind.LOOP),
    LOOP_STORMCLOUD("loop.stormcloud", CueKind.LOOP),
    LOOP_ZONE_FALLOUT("loop.zone.fallout", CueKind.LOOP),
    LOOP_ZONE_FIRE("loop.zone.fire", CueKind.LOOP),
    LOOP_ZONE_FLARE("loop.zone.flare", CueKind.LOOP),
    LOOP_ZONE_FROST("loop.zone.frost", CueKind.LOOP),
    LOOP_ZONE_HASTE("loop.zone.haste", CueKind.LOOP),
    LOOP_ZONE_HEAL("loop.zone.heal", CueKind.LOOP),
    LOOP_ZONE_TAR("loop.zone.tar", CueKind.LOOP),

    SP_AIRSTRIKE("sp.airstrike", CueKind.ONCE),
    SP_BREACH("sp.breach", CueKind.ONCE),
    SP_BREACH_RETURN("sp.breach.return", CueKind.ONCE),
    SP_DRAGONFLIGHT("sp.dragonflight", CueKind.ONCE),
    SP_EAGLES("sp.eagles", CueKind.ONCE),
    SP_EFFIGY("sp.effigy", CueKind.ONCE),
    SP_HEX("sp.hex", CueKind.ONCE),
    SP_LIGHTFALL("sp.lightfall", CueKind.ONCE),
    SP_LONGSHOT_AIM("sp.longshot.aim", CueKind.LOOP),
    SP_LONGSHOT_SHOT("sp.longshot.shot", CueKind.ONCE),
    SP_MENHIR("sp.menhir", CueKind.ONCE),
    SP_MENHIR_END("sp.menhir.end", CueKind.ONCE),
    SP_MORALE("sp.morale", CueKind.ONCE),
    SP_SHOCKWAVE("sp.shockwave", CueKind.ONCE),
    SP_SOULHUNT("sp.soulhunt", CueKind.ONCE),
    SP_STORMCLOUD("sp.stormcloud", CueKind.ONCE),
    SP_THUNDERSTRIKE("sp.thunderstrike", CueKind.ONCE),
    SP_WHITEOUT("sp.whiteout", CueKind.ONCE),
    SP_WHITEOUT_ROAR("sp.whiteout.roar", CueKind.ONCE),

    EN_CALL("en.call", CueKind.ONCE),
    EN_CAST("en.cast", CueKind.ONCE),
    EN_DEATH_BIG("en.death.big", CueKind.ONCE),
    EN_DEATH_SMALL("en.death.small", CueKind.ONCE),
    EN_DODGE("en.dodge", CueKind.ONCE),
    EN_GALE_GUST("en.gale.gust", CueKind.ONCE),
    EN_RAINCLOUD_BURST("en.raincloud.burst", CueKind.ONCE),
    EN_RAINDROP_DEATH("en.raindrop.death", CueKind.ONCE),
    EN_SHIELD_BREAK("en.shield.break", CueKind.ONCE),
    EN_SPLIT("en.split", CueKind.ONCE),

    UI_BUILD("ui.build", CueKind.ONCE),
    UI_REFUSE("ui.refuse", CueKind.ONCE),
    UI_SELL("ui.sell", CueKind.ONCE),
    UI_SPELL_READY_AIRSTRIKE("ui.spell.ready.airstrike", CueKind.ONCE),
    UI_SPELL_READY_BREACH("ui.spell.ready.breach", CueKind.ONCE),
    UI_SPELL_READY_DRAGONFLIGHT("ui.spell.ready.dragonflight", CueKind.ONCE),
    UI_SPELL_READY_EAGLES("ui.spell.ready.eagles", CueKind.ONCE),
    UI_SPELL_READY_EFFIGY("ui.spell.ready.effigy", CueKind.ONCE),
    UI_SPELL_READY_ICESHOCKWAVE("ui.spell.ready.iceshockwave", CueKind.ONCE),
    UI_SPELL_READY_LIGHTFALL("ui.spell.ready.lightfall", CueKind.ONCE),
    UI_SPELL_READY_LONGSHOT("ui.spell.ready.longshot", CueKind.ONCE),
    UI_SPELL_READY_MENHIR("ui.spell.ready.menhir", CueKind.ONCE),
    UI_SPELL_READY_SOULHUNT("ui.spell.ready.soulhunt", CueKind.ONCE),
    UI_SPELL_READY_STORMCLOUD("ui.spell.ready.stormcloud", CueKind.ONCE),
    UI_SPELL_READY_WHITEOUT("ui.spell.ready.whiteout", CueKind.ONCE),
    UI_TIER("ui.tier", CueKind.ONCE),
    UI_UPGRADE("ui.upgrade", CueKind.ONCE);

    private final String id;
    private final String startId;
    private final String endId;
    private final CueKind kind;

    Cue(String id, CueKind kind) {
        this.id = id;
        this.startId = id + ".start";
        this.endId = id + ".end";
        this.kind = kind;
    }

    /** The name of its files, without the take. */
    public String id() {
        return this.id;
    }

    /** The name of the files it begins with, without the take. Only a loop can have them. */
    public String startId() {
        return this.startId;
    }

    /** The name of the files it ends with, without the take. Only a loop can have them. */
    public String endId() {
        return this.endId;
    }

    public CueKind kind() {
        return this.kind;
    }
}
