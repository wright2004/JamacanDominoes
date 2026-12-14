# Jamaican Dominoes (Android)

An offline-first native Android dominoes game built with **Kotlin**, **Jetpack Compose**, and **Material 3**, faithful to how dominoes is played in Jamaica — complete with an interactive **Training Mode Strategy Coach**.

## Game Modes
- **4 Players · 7 Cards Each**: Choose between **Cut Throat** (free-for-all) and **Partners (2v2)**.
- **3 Players · 9 Cards Each**: Cut Throat with 1 card removed before dealing — defaults to removing the **Double Blank `[0|0]`** (with an option for a Random Blind Card).
- **2 Players · 14 Cards Each**: Full 28-tile head-to-head strategy duel.
- **2–4 Players · 5 Cards + Bank**: Draw from the Bank all the way down to **0 cards** (no untouchable cards).

## Authentic Jamaican Rules
- **First to 6 (Six-Love)**: Default match target is 6 points with **Six-Love** (6–0 shutout) detection and trophy tracking.
- **Lowest Individual Hand Wins on a Lock**: When the game blocks, remaining pips are counted and the single lowest individual hand wins (in both Cut Throat and 2v2 Partners).
- **Blocked-Game Ties = 2 Points Next Game**: Ties on a blocked game award 0 points and increase the next round's stake to **2 points** (stacking +1 on consecutive ties).
- **Instant Dead-Lock Recognition**: The moment a play exhausts all remaining matches for both open ends, the round locks and counts immediately.

## Training Mode · Strategy Coach
- **Live Move Ranking & Explanations**: Real-time tactical hints covering **Win Back setups** (e.g. going two-of-a-number with the double in hand), **Hard End protection**, forcing passes, protecting doubles, suit control, lock count evaluation, and 2v2 partner synergy.
- **Suit Counter & Pass/Void Badges**: Tracks remaining unplayed tiles (`0`–`6`, adjusted when `[0|0]` is removed) and suits opponents have knocked on.
- **Blunder Guard, Undo, X-Ray Study Mode & Post-Round Recap**: Learn from turning points after every hand.

## Architecture (Multiplayer-Ready v1)
- `engine` (pure Kotlin, `@Serializable`): Authoritative rules state machine, fog-of-war `PlayerViewState` projection, command/event protocol (`GameCommand` / `GameEvent`), and `PlayerController` seat abstraction designed to support future multiplayer without rewriting core game logic.
- `ai` (pure Kotlin): Fair imperfect-information `BeliefTracker`, `StrategyCoach`, and 3 AI difficulty levels (`Casual`, `Yard Regular`, `Domino Master`).
- `data`: JSON persistence for active-match auto-resume, settings, and lifetime stats, plus procedural wooden-table audio (`clack`, `slam`, `knock`, `draw`, win chime) and Android haptics.
- `ui`: Custom Compose `Canvas` warm-ivory 3D tournament domino tiles, auto-wrapping snake board with crosswise doubles, and Navigation 3 screens.

## Building & Testing
```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

## Planning & Specification
See [docs/jamaican_dominoes_plan_and_prompt.md](docs/jamaican_dominoes_plan_and_prompt.md) for the full design plan, domino visual reference, and comprehensive LLM specification prompt.
