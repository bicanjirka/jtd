# `td.ui.number`

- The density rule acts only when a number is born: nothing merges and nothing leaves early.
- Nothing here takes from the game's random or writes to the engine; where a number goes is a function of what is in
  the air.
- `DamageNumbers` is the frame build's (game loop); the EDT only sets its two volatiles, the mode and the tuning.
- A parameter that tuning may want to change is a row in `DamageNumberKnob`, never a constant beside its use: `-Djtd.numbers`
  and `PreviewBoard`'s `numbers` turn it without a build (`docs/TOOLING.md`).
- The hit feed has one consumer: a renderer that is not the game's leaves its numbers Off.
