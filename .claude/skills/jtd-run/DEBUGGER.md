# Debugging a live game

Build first, and set `CP`: `SKILL.md`, "Build".

For a runtime fact that a trace doesn't record, with the IDE open. Follow the `ij-debugger` skill when the session
lists it; its rules hold without it too (logpoint first, side-effect-free expressions, `execute_tool` when the IDE
exposes it). What follows is what jTD adds.

Give the Driver a debug port and enough ticks to attach before it quits. A long `waitfor` needs its own
`ms`, or it gives up at the default. Start it in the background:

```bash
cat <<'EOF' | java -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=127.0.0.1:5055 -cp "$CP" Driver
level 0
setlives 1000
spawn knight
waitfor ticks 500 40000
enemies
quit
EOF
```

1. Set the logpoint first: `suspendPolicy: NONE`, a `logExpression`, and a `condition` such as
   `gameTime % 40 == 0` on anything that runs every tick.
2. Find the JVM's PID by the port in its command line (`Get-CimInstance Win32_Process -Filter "Name='java.exe'"`),
   then `xdebug_attach_to_process`.
3. Read with `xdebug_control_session` `DRAIN_EVENTS`. It still works after the game has quit.
4. Remove your breakpoints: `xdebug_remove_breakpoints` with `owner: agent`. They outlive the session.

A logpoint keeps the game at its normal tick rate. A breakpoint with `suspendPolicy: ALL` stops the game clock
and the EDT together, so the window freezes and timing-dependent behaviour changes: use it only for a state
no logpoint can show, and prefer a test, where nothing runs against the clock. Measure performance with
`td.PerformanceHarness` or JFR, never under a debugger.
