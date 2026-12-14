import test from "node:test";
import assert from "node:assert/strict";
import { createDeck, DominoGame, legalMoves, pipCount, shuffle } from "./game.js";

const sequence = (...values) => {
  let index = 0;
  return () => values[index++ % values.length];
};

test("a double-six set contains every unique tile once", () => {
  const deck = createDeck();
  assert.equal(deck.length, 28);
  assert.equal(new Set(deck.map((tile) => tile.join("-"))).size, 28);
});

test("shuffle preserves every tile and is deterministic with supplied randomness", () => {
  const deck = createDeck();
  assert.deepEqual(shuffle(deck, sequence(0)), shuffle(deck, sequence(0)));
  assert.deepEqual(new Set(shuffle(deck, sequence(0.5)).map(String)), new Set(deck.map(String)));
});

test("legal moves include each matching end", () => {
  assert.deepEqual(legalMoves([[6, 2], [6, 6], [1, 3]], 6, 6), [
    { tile: [6, 2], side: "left" },
    { tile: [6, 2], side: "right" },
    { tile: [6, 6], side: "left" },
    { tile: [6, 6], side: "right" }
  ]);
});

test("double-six is posed automatically and the next player starts", () => {
  const game = new DominoGame(() => 0);
  assert.equal(game.players.flatMap((player) => player.hand).length, 27);
  const opener = game.players.findIndex((player) => player.hand.length === 6);
  assert.equal(game.currentPlayer, (opener + 1) % 4);
  assert.deepEqual([game.leftEnd, game.rightEnd], [6, 6]);
});

test("playing updates the exposed end and advances the turn", () => {
  const game = new DominoGame(() => 0);
  game.currentPlayer = 0;
  game.players[0].hand = [[3, 6], [1, 1]];
  game.play(0, [3, 6], "left");
  assert.equal(game.leftEnd, 3);
  assert.equal(game.currentPlayer, 1);
  assert.deepEqual(game.players[0].hand, [[1, 1]]);
});

test("a player can pass only when no legal tile is available", () => {
  const game = new DominoGame(() => 0);
  game.currentPlayer = 0;
  game.players[0].hand = [[1, 6]];
  assert.throws(() => game.pass(0), /only pass/);
});

test("dominoing awards a point and a sixth point wins the match", () => {
  const game = new DominoGame(() => 0);
  game.players[0].score = 5;
  game.players[0].hand = [[6, 2]];
  game.currentPlayer = 0;
  game.play(0, [6, 2], "right");
  assert.equal(game.roundWinner, 0);
  assert.equal(game.matchWinner, 0);
  assert.equal(game.players[0].score, 6);
});

test("blocked rounds award the point to the lowest pip total", () => {
  const game = new DominoGame(() => 0);
  game.players.forEach((player, index) => {
    player.hand = index === 2 ? [[0, 0]] : [[1, 1]];
  });
  game.leftEnd = 6;
  game.rightEnd = 6;
  for (let index = 0; index < 4; index += 1) {
    game.currentPlayer = index;
    game.pass(index);
  }
  assert.equal(game.roundWinner, 2);
  assert.equal(pipCount(game.players[2].hand), 0);
});
