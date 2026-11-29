# `td.economy`

- A new kind of event is a new `EconomyDelta` factory applied through `apply`, never a new mutating method on the
  ledger. Free build is a mode, not an event, so its switch is a method here.
- Game and UI code asks `canPay`, `shortOf` and `refundOf`, which answer for free build, and never compares a price
  to `credits()`. The balance tools' players never turn it on.
