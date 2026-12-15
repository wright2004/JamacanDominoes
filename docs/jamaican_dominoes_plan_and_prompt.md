# Jamaican Dominoes Android App — Plan & Comprehensive LLM Prompt

---

## Part 1: App Plan & Design Overview

### 1. Core Identity & Jamaican Feel
Rather than a generic dominoes app, the game should capture the pace, strategy, and atmosphere of Jamaican dominoes:
- **Standard Double-Six set** (28 tiles / "cards").
- **Authentic terminology**: *Pose* (opening tile), *Pass / Knock* (unable to play), *Bank* (boneyard), *Locked / Blocked game*, *Domino!* (empty hand), and **Six-Love** (winning a match 6–0).
- **Tactile feedback**: Wooden veranda-table aesthetic, crisp domino clack audio, a **"Slam" gesture/button** (vigorous swipe-down or hold-and-release with haptic thump and screen micro-shake) for big plays and winning cards, and a table-knock sound on passes.
- **Offline-first Android experience**: Built natively with **Kotlin + Jetpack Compose**, optimized for comfortable one-handed portrait play (with an auto-wrapping "snake" domino chain so tiles stay large and legible on phone screens).

#### Domino Tile Visual Reference
![Reference Dominoes — Classic Thick Warm-Ivory Tournament Tiles](images/reference_dominoes.jpg)

Key visual details to replicate in the app's custom Compose tile renderer:
- **Chunky 3D tournament profile**: Thick, glossy warm-ivory / bone-cream tiles (`#F5EEDB`–`#EFE4C8`) with soft rounded corners, subtle beveled/domed edges, a visible lower 3D wall/extrusion, and soft drop shadows.
- **Clean recessed black center bar**: Solid jet-black divider bar running across the center, stopping slightly short of the outer bevel (~85–90% of tile width) with **no brass spinner pin**.
- **Deep recessed black pips**: Generously sized, bold jet-black (`#141414`) drilled dimple pips with subtle bottom-rim specular shading so they look carved into the ivory rather than flat.
- **Classic presentation**: Warm wooden veranda table as the primary play surface, with optional crimson-red case/tray styling inspired by the traditional red domino box.

### 2. Supported Game Modes
All four modes share one deterministic, unit-tested rules engine with mode-specific configuration:

| Mode | Players | Cards / Player | Bank / Removed | Sub-Modes & Notes |
| :--- | :---: | :---: | :---: | :--- |
| **Classic 4-Player** | 4 | 7 | 0 (all 28 dealt) | **Cut Throat** (free-for-all) or **Partners (2v2)** sitting opposite each other |
| **3-Player Cut Throat** | 3 | 9 | 1 card removed | Defaults to removing **Double-Blank `[0\|0]`** before dealing (optional setting: remove random hidden card or specific card) |
| **2-Player Full Hand** | 2 | 14 | 0 (all 28 dealt) | Pure head-to-head strategy & card-counting duel |
| **Bank / Draw Game** | 2–4 | 5 | Remaining tiles in Bank (18 / 13 / 8) | Draw from the Bank down to 0 cards (no untouchable cards); Cut Throat or 2v2 Partners (4P) |

### 3. Authentic Jamaican Rules (Confirmed Spec)
- **4-Player Modes**: First-class choice between **Cut Throat** (4-player free-for-all) and **Partners (2v2)** (teammates sitting opposite each other).
- **Opening Pose**:
  - Game 1 of a match: holder of `[6|6]` poses (in 5-card Bank mode, if `[6|6]` is in the Bank, highest double in hands poses; if none, highest pip card poses).
  - Subsequent games: winner of the previous game poses any card (toggleable to "Always `[6|6]`"); after a blocked-game tie, the **2-point carryover game starts with Double-Six `[6|6]`** (falling back to highest double/pip only if `[6|6]` is in the Bank or removed).
- **Locked / Blocked Game**:
  - Recognizes dead-locks **immediately** the moment a play exhausts all remaining matching tiles for both open ends (even if non-matching cards remain in the Bank), ending the round and counting pips without forcing pointless passes.
  - Remaining pips are counted; **lowest individual hand wins** (in both Cut Throat and 2v2 Partners — if one partner holds the single lowest pip count at the table, their team wins the round).
  - **Tie Rule (2 Points Next Game)**: If competing players (or opposing-team players in 2v2) tie for the lowest individual hand, the round is a **Tie (0 points awarded)** and the **next game is worth 2 points** (incrementing +1 on consecutive ties, shown prominently on the table as a **"2-POINT GAME!"** badge).
- **Match Scoring**:
  - Default **First to 6 points** (enabling authentic **Six-Love** victories when winning with opponent at 0, e.g., 6–0 or 7–0 via a 2-point game), configurable to Single Game, First to 3, 6, or 10.
- **Draw-from-Bank Rule**:
  - **No untouchable cards**: Players draw from the Bank one tile at a time until they draw a playable tile or the Bank reaches **0 cards**.

### 4. Multiplayer-Ready Offline Architecture (v1 Offline, Built for Future Multiplayer)
v1 includes **no multiplayer features**, focusing 100% on single-player AI and Training Mode, while designing the engine cleanly for future online/local multiplayer:
- **Fog-of-War State Projection**: Strict separation between the authoritative `AuthoritativeGameState` (full state) and `PlayerViewState` (only what a given seat is legally allowed to see). The UI and AI only consume `PlayerViewState`.
- **Serializable Command & Event Protocol**: All actions flow through `@Serializable` `GameCommand` and `GameEvent` models (`kotlinx.serialization`) so a future network layer can sync games without rewriting rules logic.
- **Pluggable `PlayerController` Abstraction**: Seats are driven by a common `PlayerController` interface (`LocalHumanController`, `AiController` in v1; ready for `RemotePlayerController` later), with the UI rotating the table relative to the local viewer seat.

### 5. Training Mode (Interactive Strategy Coach)
Training Mode teaches players how strong Jamaican domino players actually think — without spoiling hidden cards unless the user turns on "X-Ray Study Mode":
- **Real-Time Move Advisor**: Ranks every legal `(tile, boardEnd)` move and explains *why* the top move is strong using concrete heuristics:
  - **Win-Back Setups**: Recognizes going two-of-a-kind on your penultimate turn (e.g., making two `1`s while holding `[1|1]`) to guarantee a win back next turn.
  - **Hard End Protection**: Protects your private/dead end (an open end no opponent can play on) instead of killing it early to shed pips when you have a play on the other end.
  - **Suit Counting**: Tracks remaining unplayed cards for each number (`0`–`6`).
  - **Pass / Knock Tracking**: Automatically marks opponents' known missing suits ("Passed on 4s & 6s") so the player learns to attack weak suits.
  - **Double Protection**: Warns when a high double is at risk of being "killed" (trapped with no remaining matching ends).
  - **Suit Control & Forcing Passes**: Recommends keeping your dominant suit open or putting a number on the board that the next player has knocked on.
  - **Pip Management**: Advises shedding heavy tiles early if a lock looks likely.
  - **Block / Lock Evaluation**: Alerts the player when a move will immediately lock the board and estimates count-win odds.
  - **Partner Play (2v2)**: Explains when to feed your partner's pose/suit, protect their lead, or avoid cutting off their numbers.
- **Progressive Assist Controls** (individually toggleable):
  1. *Suit Counter Bar* (`0`–`6` remaining tiles)
  2. *Opponent Void Badges* (suits each player passed on)
  3. *Hint Button / Best-Move Glow* with plain-English explanation drawer
  4. *Live Mistake Check* (optional gentle warning before playing a blunder, e.g., killing your own double or giving an opponent their suit)
  5. *Post-Game Coaching Recap* (highlights 2–3 key turning points and lets you inspect alternative moves)
  6. *X-Ray Study Mode* (optional sandbox toggle to reveal AI hands and see exact card-counting math)

### 6. Recommended Architecture & Phased Build Plan
1. **Phase 1 — Pure Kotlin Game Engine (`:engine`)**: Tile model, board chain, rules for all 4 modes, lowest-individual-hand & 2-point carryover tie logic, fog-of-war `PlayerViewState`, serializable `GameCommand`/`GameEvent` protocol, `PlayerController` interface, deterministic RNG seed support, full JUnit test suite.
2. **Phase 2 — AI & Strategy Coach (`:coach`)**: Fair imperfect-information AI (belief tracker + tactical evaluator + Monte Carlo rollouts) that powers both AI opponents (3 skill levels) and Training Mode hints/explanations.
3. **Phase 3 — Android Compose UI (`:app`)**: Home & Mode Setup, interactive auto-wrapping Domino Board, Player Hand tray, Slam animation/haptics/audio, Training Mode HUD & Coach Sheet, Match Summary / Six-Love celebration.
4. **Phase 4 — Persistence, Stats & Polish**: Room/DataStore for match history, Six-Love count, Training Mode accuracy stats, customizable house rules, and sound/theme settings.

---

## Part 2: Comprehensive Prompt for an LLM

> [!TIP]
> Copy everything inside the code block below and paste it into your coding LLM (or reply here to have me start building it step by step). All confirmed Jamaican rules and multiplayer-ready architectural constraints are baked in.

```markdown
# Project Specification: Jamaican Dominoes Android App (Kotlin + Jetpack Compose)

## 1. Role & Objective
Act as a Senior Android Engineer and Game Systems Architect. Design and build a complete, offline-first, native Android game app for **Jamaican Dominoes** using **Kotlin**, **Jetpack Compose**, **Material 3**, and **Clean Architecture**.

The app must faithfully implement authentic Jamaican dominoes gameplay across four distinct game configurations, feature fair and challenging AI opponents, capture the tactile feel of playing dominoes in Jamaica, and include a rich **Training Mode** that teaches real dominoes strategy through live move hints, card-counting aids, and post-hand coaching.

---

## 2. Tech Stack & Architecture Requirements
- **Language**: Kotlin (latest stable, coroutines + StateFlow + `kotlinx.serialization`)
- **UI**: Jetpack Compose + Material 3 (portrait-first phone layout, responsive to different phone screen sizes)
- **Scope (v1 Offline-First, Architected for Future Multiplayer)**:
  - **Do NOT implement** networking, lobbies, matchmaking, authentication, pass-and-play, or Bluetooth/online multiplayer in v1.
  - **DO design the architecture** so multiplayer can be added cleanly in a future version without rewriting the rules engine or UI:
    1. **Authoritative State vs. Fog-of-War Projection**: Maintain an authoritative `AuthoritativeGameState` inside the engine and project a redacted `PlayerViewState(viewerSeatId)` containing only the viewer's own hand, opponent tile counts, board chain, bank count, public removed card, current round point stake, and pass/event history. Both the Compose UI and AI opponents must consume `PlayerViewState` only (never peeking at hidden hands; optional Training X-Ray Mode is strictly a local offline study projection).
    2. **Serializable Command & Event Protocol**: Model all player actions as `@Serializable` sealed interfaces (`GameCommand`: `PoseTile`, `PlayTile`, `DrawFromBank`, `PassTurn`, `SlamSignal`) and state transitions as `@Serializable` `GameEvent` items with monotonic sequence numbers and deterministic RNG seed support.
    3. **Seat & Controller Abstraction**: Drive every table seat through a `PlayerController` interface (`LocalHumanController` and `AiController` in v1; ready for `RemotePlayerController` later). Never hardcode seat `0` as the human player inside the engine — have the UI dynamically rotate seat positions relative to `localViewerSeatId` so the local player always sits at the bottom.
- **Architecture**: Multi-module (or strictly separated packages) with unidirectional data flow (MVI / MVVM):
  1. `engine` (pure Kotlin, zero Android dependencies): Core dominoes data models, `AuthoritativeGameState`, `PlayerViewState` projector, `GameCommand`/`GameEvent` protocol, `PlayerController` contract, rules validator, state reducer, scoring (including 2-point carryover stakes), deterministic seeded dealing.
  2. `ai` (pure Kotlin): `AiController`, imperfect-information belief tracker (consuming only `PlayerViewState`), tactical/strategic move evaluator, 3 AI difficulty tiers, and the **Training Mode Strategy Coach** (move ranking + natural-language reasoning + post-game turning-point analysis).
  3. `data` (Android): Proto/Preferences DataStore for preferences & settings, Room database for match statistics, Six-Love records, and saved active game state (serializing engine state/event log for seamless resume on process death).
  4. `ui` (Jetpack Compose): Screens, custom Canvas/Compose domino rendering, auto-wrapping snake board layout, animations, haptics, and SoundPool audio effects.
- **Testing**: Comprehensive JUnit 5 / Kotlin Test unit tests covering every game mode, dealing invariants, fog-of-war projection integrity, edge cases (blocks, lowest-individual-hand resolution, blocked-game ties awarding 2 points next game, consecutive ties, drawing the bank down to 0, removed double-blank), and Training Coach hint generation.

---

## 3. Core Game Rules & Supported Modes

Use a standard **Double-Six set** (28 tiles: `[0|0]` through `[6|6]`).

### 3.1 Four Required Game Modes
Implement a `GameConfig` supporting these exact presets plus configurable house rules:

1. **4 Players — 7 Cards per Player**
   - Total dealt: 28 cards (0 in bank).
   - Supports two sub-modes:
     - **Cut Throat** (4-player free-for-all).
     - **Partners (2v2)** (North+South vs. East+West; partners sit opposite each other).
2. **3 Players — 9 Cards per Player (1 Card Removed)**
   - Cut Throat (3-player free-for-all).
   - Exactly **1 tile is removed** before dealing the remaining 27 tiles (9 per player).
   - **Default**: Remove the **Double-Blank `[0|0]`** publicly (known to all players and factored into suit-counting math: blanks only have 6 tiles in play instead of 7).
   - **Optional House Rule**: Allow switching the removed card to "Random Hidden Card" (blind card — unknown to players until round end) or a user-selected specific tile.
3. **2 Players — 14 Cards per Player**
   - Cut Throat head-to-head.
   - Total dealt: 28 cards (0 in bank). Pure deduction and counting mode.
4. **2–4 Players — 5 Cards per Player (Draw from the Bank)**
   - Configurable player count: **2, 3, or 4 players** (Cut Throat; plus choice of **Partners (2v2)** when playing with 4 players).
   - Each player is dealt 5 cards; remaining cards form the face-down **Bank** (18 cards for 2P, 13 for 3P, 8 for 4P).
   - **No untouchable cards in the Bank**: When a player has no legal move on their turn, they must **draw from the Bank** one card at a time until either:
     - They draw a playable card (which can then be played), OR
     - The Bank is completely empty (**0 cards remaining**), at which point the player **Passes (Knocks)**.

### 3.2 Authentic Jamaican Gameplay Rules
- **Turn Order**: Counter-clockwise (traditional Jamaican table flow) or clockwise (configurable in settings, default counter-clockwise).
- **Opening Play ("Pose")**:
  - First game of a match: the player holding `[6|6]` automatically or manually poses `[6|6]`.
  - In 5-card Bank mode (or if `[6|6]` is not in any hand): highest double in any player's hand poses; if no doubles are held, highest pip-sum tile poses.
  - Subsequent games in a match: the **winner of the previous game** poses any tile they choose (configurable house rule: "Winner Poses Any" [default] vs. "Always `[6|6]`"). After a **blocked-game tie**, the 2-point carryover game **must start with Double-Six `[6|6]`** (or highest double/pip fallback if `[6|6]` is in the Bank or removed).
- **Legal Plays**:
  - A tile matches either the left or right open end of the chain (`leftEnd` or `rightEnd`).
  - If a tile can play on **both** open ends (and `leftEnd != rightEnd`), prompt the user to tap which end to place it on. If it only fits one end (or both ends have the same value), allow single-tap quick play.
  - Doubles are rendered crosswise (perpendicular to the chain) when space permits.
- **Passing ("Knocking")**:
  - If a player has no playable tiles (and cannot draw from the Bank), they knock/pass.
  - Record `(playerId, leftEnd, rightEnd)` in the match event log — this is critical for AI inference and Training Mode void tracking.
- **Winning a Round**:
  - **Domino! (Going Out)**: First player to play their last tile wins the round immediately and earns the current `roundStake` (normally **1 point**, or **2+ points** if carried over from a previous blocked-game tie) for themselves (Cut Throat) or their team (Partners 2v2).
  - **Locked / Blocked Game (Instant Dead-Lock Detection)**:
    - Ends and counts **immediately** the moment a play leaves zero unplayed matching tiles for either open end anywhere in the deck (accounting for any publicly removed card like `[0|0]`), even if non-matching tiles remain in the Bank — never forcing the blocker or other players to pass pointlessly.
    - Also ends immediately after the other players pass with an empty Bank if the blocker has no legal move (handling the 3P Random Blind Card case without forcing a self-knock).
    - Reveal all remaining hands and count total pips per individual player.
    - **Lowest individual hand wins** (in both Cut Throat and Partners 2v2 — whichever single player holds the lowest pip total wins the round for themselves or their team).
    - **Tie on a Blocked Game (2 Points Next Game)**:
      - In Cut Throat: if two or more players tie for the lowest individual pip count, the round is a **Tie**.
      - In Partners (2v2): if two players from *opposing teams* tie for the lowest individual pip count, the round is a **Tie** (if two partners tie each other for the sole lowest count at the table, their team wins).
      - On a Tie: **0 points** are awarded for the tied round, and the **next game is worth 2 points** (`nextRoundStake = currentRoundStake + 1`, so one tie makes the next game worth 2 points; consecutive ties increment by +1 and display a prominent **"2-POINT GAME"** / **"3-POINT GAME"** banner on the table). Once a round is won, `roundStake` resets to `1`.
- **Match Structure & "Six-Love"**:
  - Default match target: **First to 6 points** (configurable: Single Game, First to 3, 6, or 10).
  - Winning a 6-point match while the opponent(s) remain at **0 points** (e.g., 6–0, or 7–0 via a 2-point carryover round) triggers a special **"SIX LOVE!"** victory celebration, badge, and lifetime stat counter.

---

## 4. AI Opponents & Training Mode (Strategy Coach)

### 4.1 Fair Imperfect-Information Belief Engine
Both AI opponents and the Training Coach must operate strictly on **publicly observable information** (never peeking at opponent hands during normal play):
- Cards already played on the board.
- Cards in the active player's own hand.
- Publicly removed card (e.g., `[0|0]` in 3P 9-card mode).
- Every player's remaining hand count and Bank size.
- **Suit-Void Matrix**: If Player X passed when the open ends were `(A, B)`, Player X is marked as **guaranteed void** of both `A` and `B` (unless they later drew from the Bank, which clears their void certainty to "uncertain/partial").

### 4.2 AI Difficulty Levels
1. **Casual**: Plays valid moves with basic high-pip shedding and minimal counting.
2. **Yard Regular**: Tracks suit counts, protects doubles, targets opponent voids, and respects basic partner play in 2v2.
3. **Domino Master**: Combines belief-state tracking, suit control, double-kill prevention, partner signaling (2v2), endgame lock/count evaluation, and lightweight Monte Carlo / alpha-beta search when few cards remain.

### 4.3 Training Mode & Strategy Coach Features
Training Mode must be accessible both as a dedicated entry point on the Home Screen and as a toggleable "Coach Mode" in any game mode.

1. **Real-Time Move Evaluation & Hint Drawer**:
   - Evaluates every legal `(tile, targetEnd)` move and assigns a score + category (**Best Play**, **Good**, **Risky**, **Blunder**).
   - Displays a concise, human-readable **Strategy Reason** for the recommended move and compares it against the user's chosen move. Strategy tags must include:
     - *Win-Back Setup (2-Card Endgame)*: Detects going two-of-a-kind with 2 cards left while holding a matching final card (especially the double — e.g., *"Go two 1s to win back! Your opponent can cover at most one 1 end, guaranteeing you win next turn with `[1|1]` while cutting their playable options to 1s only."*). Also detects two-way coverage when the final card matches both distinct ends, ranking two-of-a-kind higher because it restricts opponent outs to a single suit.
     - *Protect Hard End (Private / Dead End)*: Identifies when an open end is your **Hard End** (`0` unseen tiles remain for opponents, or every opponent has knocked on it, while you still hold a match). Strongly rewards playing on the **other** end to keep your guaranteed unkillable tile in your pocket while squeezing opponents onto one live end, and flags killing your hard end to open a live suit (merely to shed heavier pips) as a **Blunder** (*"Don't kill your hard 1 end! Nobody else has any 1s — play on the other end to save `[1|6]` as a guaranteed unkillable play."*).
     - *Force a Pass*: "Opponent to your right knocked on 4s — playing `[3|4]` leaves a 4 open to make them pass."
     - *Protect Your Double*: "Play `[5|5]` now; 5 of the 7 five-tiles are already out, so holding it risks getting it killed." (Note: never override a guaranteed Win-Back setup or Hard End protection just to shed a double early.)
     - *Control Your Strong Suit*: "You hold four 2s — keep a 2 on the board to control the pace."
     - *Shed Heavy Pips*: "Dump `[6|5]` early to lower your count in case the game locks."
     - *Lock / Block Opportunity*: "Playing `[1|6]` locks the board immediately. Your hand count (7 pips) is strongly favored to win the count."
     - *Lock Warning*: "Careful — this move locks the board immediately while you hold 24 pips."
     - *Partner Synergy (2v2)*: "Keep your partner's opening suit (6s) alive instead of covering it." / "Avoid playing 3s — your partner passed on 3s."
     - *Double-End Control / Keep Options Open*: Rewards going two-of-a-kind when holding multiple cards of that suit **or** when holding that suit's double (protecting the double for next turn while squeezing opponents onto one suit); warns against making both ends the same number if you hold zero of that suit.
     - *3P Removed Card Awareness*: "Remember `[0|0]` was removed, so there are only 6 blank tiles in this game."
2. **Customizable Coaching Overlays** (toggleable individually):
   - **Suit Counter Strip**: Compact bar showing how many tiles of each suit (`0`–`6`) remain unplayed (automatically adjusted when `[0|0]` is removed).
   - **Opponent Pass Badges**: Subtle chips next to each AI avatar showing suits they knocked on (e.g., `✗4`, `✗6`).
   - **Hint Glow**: Highlights the recommended tile and target end on demand (or always-on for Beginner preset).
   - **Blunder Guard**: Optional confirmation toast/dialog when the user taps a significantly suboptimal move, asking "Are you sure? See why" with option to play anyway.
   - **X-Ray Study Mode** (optional learning toggle): Reveals all hands + Bank so learners can study exact endgame counting and blocking.
3. **Post-Round Strategy Recap**:
   - Summarizes the user's decision accuracy (e.g., "82% optimal plays").
   - Lists up to 3 **Key Turning Points** from the round showing the board state, what the user played, what the Coach recommended, and why.

---

## 5. UI / UX, Audio & Visual Polish
- **Exact Domino Tile Visual Specification** (custom Jetpack Compose `Canvas` renderer):
  - **Shape & 3D Depth**: Thick, chunky tournament-style rectangular tiles (`2:1` aspect ratio) with generously rounded corners, a subtle domed/glossy top face, visible lower 3D side-wall thickness/extrusion (darker warm cream `#D8CCA8`–`#CBBF9B`), a soft edge specular highlight, and a realistic soft ambient drop shadow on the table.
  - **Material & Color**: Warm glossy ivory / cream acrylic-urea finish (subtle vertical gradient from `#FAF5E6` at the top bevel to `#EDE2C6` toward the lower edge — never stark flat `#FFFFFF`).
  - **Center Divider**: Clean, solid recessed jet-black bar (`#181818`) centered cleanly across the tile, inset slightly from the outer edges (~86% of tile width) with slight inner-shadow depth and **NO brass spinner pin**.
  - **Pips**: Bold, generously sized, deeply recessed circular jet-black pips (`#141414`) with a tiny crisp inner-bottom highlight arc so each pip reads as a carved/drilled dimple. Classic pip spacing (1 centered; 2 & 3 diagonal; 4 corners; 5 corners + center; 6 two crisp rows of 3). Pure monochrome black pips are the signature default (optional color-coded pips toggle available in Settings for accessibility).
  - **Back of Tile (Bank / Opponent Hands)**: Smooth glossy warm ivory back matching the chunky 3D profile, cleanly stacked or fanned.
- **Theme & Table Aesthetic**:
  - Primary play surface: rich warm wooden veranda/domino table (mahogany/teak grain) that gives strong contrast against the warm ivory tiles, plus an optional **Classic Crimson Box** theme accent inspired by traditional red hinged domino cases.
  - Subtle Jamaican gold/green/black accent touches in HUD elements without visual clutter.
- **Smart Auto-Wrapping Domino Board**:
  - Dynamically lays out the tile chain in a clean snake/serpentine path inside the available table viewport, smoothly scaling and panning/centering so all played tiles remain readable even at 28 tiles played.
  - Clearly highlights the two active open ends (`leftEnd`, `rightEnd`) with subtle pulsing drop targets when the user selects a playable tile.
- **Tactile "Slam" Mechanic**:
  - Normal tap plays a tile with a crisp domino clack.
  - **Slam** (long-press-and-flick upward, or dedicated "SLAM!" toggle/button when playing a double, forcing a pass, or playing the final winning tile) triggers a dramatic drop animation, brief table shake, strong Android `VibrationEffect` haptic thump, and authentic loud wooden-table slam sound.
- **Screens to Implement**:
  1. **Home Screen**: Quick Play, Choose Game Mode (cards for all 4 modes), Training Mode, Stats & Six-Love Trophy Case, Settings.
  2. **Match Setup Sheet**: Mode picker, player count (for 5-card Bank mode), Cut Throat vs. Partners toggle (for 4P), Removed Card selector (for 3P, default `[0|0]`), AI difficulty, Match Length (1/3/6/10), Turn direction & Pose settings, Training Coach toggle.
  3. **Game Table Screen**: Opponent headers (name, tile count, pass badges, score), active **"2-POINT GAME!"** stake pill when playing after a blocked-game tie, Center Snake Board, Bank stack indicator (in Draw mode) with draw animation, Player Hand dock (playable tiles gently elevated/highlighted), Action bar (Hint, Undo in Training Mode, Slam toggle, Pause/Rules).
  4. **Round End & Training Recap Modal**: Hand reveal on lock, pip breakdown, score progression bar toward 6, Six-Love celebration overlay, and Strategy Recap tab.
  5. **Settings & How-to-Play Guide**: Jamaican Dominoes glossary & strategy primer, audio/haptics toggles, pip style, table theme.

---

## 6. Deliverables & Implementation Order
Build the project incrementally and cleanly. Do not skip tests or leave `TODO` stubs in core logic.

1. **Step 1 — Project Scaffold & Architecture Plan**: Show the Gradle setup, package/module structure, `PlayerController` seat abstraction, and core `@Serializable` immutable data classes (`Tile`, `BoardChain`, `GameConfig`, `GameMode`, `AuthoritativeGameState`, `PlayerViewState`, `GameCommand`, `GameEvent`, `PlayerState`, `RoundResult`).
2. **Step 2 — Pure Kotlin Rules Engine (`engine`) + Unit Tests**: Implement dealing for all 4 modes (including `[0|0]` removal in 3P 9-card mode and full-bank draws down to 0 in 5-card mode), legal move validation, posing rules, knock/pass recording, lock detection, lowest-individual-hand count resolution, blocked-game tie carryover (2 points next game + consecutive ties), fog-of-war `PlayerViewState` projection, and match scoring (including Six-Love detection). Write thorough unit tests verifying every rule and edge case.
3. **Step 3 — Belief Tracker, AI & Training Coach (`ai`) + Unit Tests**: Implement the imperfect-information tracker, heuristic + search evaluator, 3 AI difficulty levels, and structured `MoveAdvice` generator with clear Jamaican dominoes strategic explanations and post-round turning-point analysis.
4. **Step 4 — Persistence & Audio/Haptics (`data`)**: Implement Room/DataStore persistence for stats, active game auto-save, house rules, and lightweight synthesized or bundled SoundPool effects + Android haptics.
5. **Step 5 — Jetpack Compose UI (`ui`)**: Implement all screens, the custom auto-wrapping domino board, playable tile interactions, Slam animation, Training Mode HUD/Coach Drawer, and Round Recap.
6. **Step 6 — Verification**: Run all unit tests, check edge cases (e.g., 28-tile board layout fit on small phone screens, rapid taps, process death state restoration, all 4 modes end-to-end), and summarize any remaining assets (like custom sound files) needed for release.
```
