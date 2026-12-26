# jtd-run gotchas

Read when a Driver or preview step misbehaves. Each item cost a past session a rerun.

- **Drive the window in-process only.** Launching `target/jTD.jar` and screenshotting it from
  another process fails: `SetForegroundWindow` silently no-ops for a background process, so the
  capture shows whatever window is on top (possibly something sensitive), and a non-DPI-aware
  process can capture the wrong region. `Driver` owns the `JFrame`, raises it itself and takes
  its bounds from the live frame.
- **Robot keys go to the window the OS focuses.** `toFront` doesn't take the keyboard focus from the
  terminal or IDE that launched the run, so shop keys used to type into that window while the board
  stayed empty, and runs lost rounds before anyone noticed. `key` now clicks the title bar when the
  window lacks the focus and refuses otherwise; if `ERROR: the jTD window has no keyboard focus` shows,
  click into the game window once and run again; `click` and `gates` need no focus.
- **The first key of a run may go to another window.** Java can say the window has the focus before Windows gave it the
  keyboard: `place` then fails with no focus error, on any cell, and the key lands elsewhere. Start with a `boardclick` on
  an empty cell; after one real click every key arrives.
- **Don't wait for the level's waves.** A tower placed by hand on an open cell waited a minute of game
  time for the first enemy. `place <type>` builds by the entrance and `script <n> <enemy>` spawns there,
  so a fight starts within seconds. A moment that needs many hits (a 14th freeze, a spell ready) needs
  a crowd: `script 40 knight`.
- **A moment lasts a few ticks.** To catch one, take a burst of `ss` a few ticks apart and stitch crops
  of them into one contact sheet with PIL, rather than reading full shots one by one.
- **Level-select cards ignore Robot clicks.** They are `JPanel`s with a mouse listener, not
  buttons; a Robot click at their centre did not register. Use `level <n>`.
- **`list`'s `visible=` is `Component.isVisible()`, not "on screen".** The content pane is a
  `CardLayout`; the hidden card's components still report `visible=true`.
- **`list` indices shift.** Selecting a tower makes its upgrade buttons visible and a second
  wave-preview row appears once a wave has started. Filter (`list panelenemy`) right before use.
- **Leaks end the game.** Starting lives are small (The Amber Hive: 5). A script that starts real
  waves without towers, or lets spawned mobs walk, hits game over and then sits there. Run
  `setlives 1000` first, and reach late content with `spawn <id>` or, with Dev on, the wave panel's "Jump here" (`key ctrl+shift+w`).
- **`spawn` places a mob at the raw path start**, which some levels put one cell off the board so
  a moving mob walks in. A zero-speed mob (a Warden egg) spawned that way stays off screen; reach
  it with `spawn warden`, `waitfor ticks 40`, `kill`, which drops the egg where the Warden died.
- **A frozen mob cannot cast.** Aeries next to a Warden egg keep it frozen, so it never hatches.
  Test abilities with no freezing tower in range.
- **The inspector keeps a hatched egg's last stats** with no status line, so the panel looking
  unchanged after a hatch does not mean the hatch failed - check `enemies` or a screenshot.
- **Selecting picks the nearest valid enemy.** Clicking an invisible mob with another a few pixels
  away selects the other one; confirm with `text`.
- **The Info pane scrolls.** A long stat block opens scrolled, hiding the header and the
  `Killed`/`Leaked` line in a screenshot. Assert with `text <n>`.
- **Wave-preview slots are 32 px wide**, narrower when a wave's types don't fit, and `hover` picks
  by x only; hover at 16, 48, 80 for the first three slots of an uncrowded row.
- **The pointer stays where the last run left it.** A run that starts over a preview slot opens its
  tooltip at once, and a later `hover` that ends inside that tooltip keeps it open. Start with
  `pointer 300 300` before hovering.
- **An IDE call that reports a timeout may still be running.** A debug launch or `build_project` came back
  "timed out" after about a minute, whatever `timeout` it was given, and the session started anyway. A launch
  can also be waiting on the IDE's run confirmation, which the user has to click. Check
  `xdebug_get_debugger_status` before trying again; a second launch starts a second JVM.
- **An IDE build writes into `target/classes` and `target/test-classes`,** the folders Maven and the Driver's
  classpath use. A debug launch from the IDE compiles first, so those classes can change under a Driver run.
- **`key 1` types what the keyboard layout puts on that key.** On a Czech layout the top-row digits type
  `+ ě š č`..., so a key read as a typed digit gets none; press `key numpad1` to `numpad6` instead.
