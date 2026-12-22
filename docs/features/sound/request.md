# The owner's request, word for word

Every reviewer of this job reads this file first: it is the only authority on what was asked. The text is
the owner's own, typos included, and is never edited. Later messages are added below in order.

## 1. The opening request (2026-12-22, evening)

> first do full research, then follow with feature request, once the scope and approach is approved by me. You can use subagents according to repo rules.
> The task will be to add soundeffects and music to the game. First do deep research how game sound design works in general, what is required, how to handle it and how does it fit the game like this. What are you capabilities, if you can even understand the music in the similar way how you can understand pictures, see /jtd-visual-polish skill + tower and enemies fork, there is some approach to the final game theme/visual/graphical/aesthetics design that works well. You should research web pages that exist for this task, free opensource repos and sound effects banks, libraris and tools that can help, claude code mods and skills. Search for all the rules and approach to the game sound design and then toolik with which we can achieve the foundation for the game. Do not inspect game architecture in the first iteration, only sources outside + some technical and implementation details that you might need for choosing tools, formats, libraries etc. My idea is that you will create (or download) music, soundeffects and ambient sounds (and any other thing related) on your own and you will give me a tool (eg. artifact) with them all listed, player included, looping, layering etc. and I will give you feedback and iterate on it.
> Once the foundation and approach and general strategy is approved by me, you will follow by inspecting the codebase utilizing opus and sonnet subagents (if it fits the purpose) possibly verifying by you. Full picture of how to inject the system, how to do plumbing, how to minimize refactor but keep the architecture and design, how big the impact must be, while still keeping software design and decisions clean and maintainable. Find what all needs to be decided. Once that is researched, you will write the feature request and a plan proposal.
> My idea of music and sounds is that there will be background music, ambient sounds, sound effects, each level, each moment, each happening can make sound (based on the scope), some sounds should have multiple variants to not be boring, the game should gain depth and feedback to the player, but not be overwhelming. Sound layering, looping, music mixing, epic bossfight with epic music, each level lore-accurate music and ambient sounds. Boss phases and boss effects with music. Big game moments sound effects. And many more, based on your game design approach deep research done in the first step. This is just a direction, not a full list. The game design of this game should not be much different of a typical game, so lets gather and utilize know how and best practices from the field and from claude code involvement in this process.
> I have Eleven Labd account, I can do some music there. But I want to know other options as well.
> Idea: this repo had no bitmap pictures, all are rendered from vectors. I wonder if something similar can be done with music or sound effects.
> Changes to the repo are allowed, but work in a worktrees and in a separate branchs. Keep journal. Follow repo rules made for fable.
> There is another session working, syncwith it, it may need calm PC sometimes for measured runs.
> The game has already pretty good ecosystem of tools to support performance, balancing and visuals. Headless engine. Dev panel and dev tools. What will I need to adapt music and sounds? How to append such complex system to existing architecture? That is your task to answer. Use subagents for examination, research, trial and errors, verifying ideas, etc. Once you will have a full picture of the steps, tell me. And keep me updated. As a first, answer me what it your goal, to verify you understand me. Once you will have goal, steps and a plan for research, ask one fable subagent for verification. And each time you will have big increment or solution, ask fable subagent for review and verification.

## 2. Later messages

> are you deep researching by fable or by opus or sonnet?

(Sent while the plan was being written. Answered: Sonnet gathers, Opus writes the report and builds trials,
Fable orchestrates and judges.)

> ask another opus for comparison of the current steps and plan and my original request

(Sent after a note that the Fable verifier of the plan had seen only the journal's summary of the request,
not the request itself.)

> RE: and all reviewers will read that request file from now on - no it is not needed, as far as no important detail got lost, your transcription is surely better

(Sent after the Opus comparison. Reviewers work from the journal's section 1.)

> sound mechanics ideas, you tell me if doable:
> - music intensifying with boss health decreasing
> - during pause, music is calming, either slowing and becoming ambient, or like to dive underwater or to cover one's ears
> - sand time-related level have boss and enemies with time rewind abilities, music may go backwards (or sound like it is going backwards) (similar sound mechanic was in the game Braid where time reversal was the main mechanic of the game)
> - ...

(Sent on Dec 22 at about 23:35, while round 1 of the first set was being made. Answered: all three are
doable; each is in `sound-map.md` under "Mechanics" and can be tried in the catalogue.)

> Dej mi vědět, jestli bys náhodou nezvládl dodělat celý feature request a plán s pořádnou kontrolou a review a validací všech vzniklých toolů náhodou autonomně. Jestli u toho musím sedět, nebo jestli bych si mohl tu muziku a zvuky poslechnout, až se vrátím, až bude napsaný feature request a plán a pak na tom budeme dál iterovat.

(Sent on Dec 23 at about 00:27. In English: whether the whole feature request and plan, with proper
checking, review and validation of every tool made, could be finished autonomously, the owner listening to
the music and sounds on return and iterating from there. Answered yes; taken as moving the approval gate
from before the codebase study to after the documents.)

> Agree, continue autonomously and finish all as described.

(Sent on Dec 23 at about 00:35, in answer to the plan for the time the owner is away.)
