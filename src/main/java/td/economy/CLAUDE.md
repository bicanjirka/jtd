# `td.economy`

- `EconomyLedger` computes inside `synchronized (this)` and fires its listeners outside it.
- A new kind of event is a new `EconomyDelta` factory applied through `apply`, never a new mutating method on the
  ledger. Free build and refunds in full are modes, not events, so their switches are methods here.
- Game and UI code asks `canPay`, `shortOf` and `refundOf`, which answer for free build, and never compares a price
  to `credits()`. The balance tools' players never turn it on, nor refunds in full, which `TowerPurchases` alone reads.
- The level's outcome closes the ledger (ADR 0052), and only `startEconomy` reopens it: a load, a retry and a restore call
  it before they rebuild or pay anything. Closed, it refuses in silence.
