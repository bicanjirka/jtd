package td.ui.hud;

/** The dev panel's help, for the info pane: every shortcut, and what the panel's controls do. */
final class DevHelpText {

    private DevHelpText() {
    }

    static String of(DevShortcuts shortcuts) {
        StringBuilder text = new StringBuilder("""
                Dev panel - ctrl+shift+d
                Alt+key presses a control;
                hold alt to see each key on
                its control. On a field it
                takes the focus; enter applies
                it, and enter or esc gives the
                keys back to the board.
                """);
        text.append(shortcuts.listing());
        text.append("""

                The script is a level's wave
                script, as in "3 elite swarm
                4 walker". Brackets repeat a
                group and give it a rank and
                affixes, as in "soldier armored50
                (2 shielded knight)"; a number
                after a stat affix is its
                strength in percent. The
                preview updates as you type;
                hover it to inspect.
                The script field suggests the
                next token: tab or right takes
                the grey completion, down or up
                opens the list, left and right
                move between its columns, enter
                takes the highlighted row, a
                click takes any row, hover a
                row with an icon for its card,
                esc closes it.
                A lit toggle is on in the
                game now, whoever set it.
                Health % shows what the game
                goes by and applies to enemies
                that walk in after it is set.
                Kill all pays bounty and XP,
                clear all pays nothing.

                Observe writes every hit,
                effect, heal and cast an
                enemy goes through to the
                log, one OBSERVE line each,
                until it ends. By the script
                it observes what Spawn
                makes; on a selected enemy,
                that one. What an observed
                enemy spawns is observed
                too. Snapshot writes each
                observed enemy's stats.

                Selected: click a tower or an
                enemy on the board. A tower
                takes XP, a buff or debuff
                and a reset (reset rebuilds
                it with no upgrades or XP).
                Jammed holds a jam on it, as
                a nearby enemy would. An
                enemy takes
                an effect, a clear, a kill (pays
                bounty and XP), a heal to full
                or a removal (pays nothing).
                The line at the foot then says
                whether the effect took hold.
                Each effect, buff and debuff
                shows its own fields, and keeps what was
                typed in them. A greyed-out
                one says why the panel can't
                apply it. Hover one in the
                list to see what it does.

                Damage numbers tunes the
                numbers over the enemies,
                whose mode is the header's
                Dmg button, for this run: type
                knobs as word=value, as in
                "enemy=2 region=5", and apply;
                a cap takes "off". Show lists
                every knob with its range and
                what it does; Defaults puts
                them all back.

                Sound plays any sound once,
                by the rules the game's own
                obey, so one too close to its
                last is held back. The list
                shows the last sounds, the
                newest first, and what came
                of each. A late block is a
                gap one could hear. Reload
                reads the sounds' files
                again. The section is hidden
                until Sound…, or any key of
                its own, shows it.""");
        return text.toString();
    }
}
