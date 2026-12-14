# Jamacan Dominoes

A browser-based, single-player Jamaican-style dominoes game. Play a cut-throat
match against three computer players using a full double-six set.

## Play

```sh
npm start
```

Open [http://localhost:3000](http://localhost:3000). No dependencies are needed.
Choose a glowing tile to play it; if it fits both ends, select the tile and click
the left or right side of the board. The player holding double-six poses it.
Domino (empty your hand) for a point, or have the lowest pip count when everyone
knocks. First to six points wins the match.

## Test

```sh
npm test
```

The rules engine is in `game.js`, independent of the browser interface, and uses
Node's built-in test runner.