export const TARGET_SCORE = 6;
export const PLAYER_NAMES = ["You", "Macka", "Sister P", "Ras I"];

export function createDeck() {
  const tiles = [];
  for (let left = 0; left <= 6; left += 1) {
    for (let right = left; right <= 6; right += 1) tiles.push([left, right]);
  }
  return tiles;
}

export function shuffle(tiles, random = Math.random) {
  const shuffled = tiles.map((tile) => [...tile]);
  for (let index = shuffled.length - 1; index > 0; index -= 1) {
    const target = Math.floor(random() * (index + 1));
    [shuffled[index], shuffled[target]] = [shuffled[target], shuffled[index]];
  }
  return shuffled;
}

export function tileKey(tile) {
  return `${tile[0]}-${tile[1]}`;
}

export function pipCount(hand) {
  return hand.reduce((sum, [left, right]) => sum + left + right, 0);
}

export function legalSides(tile, leftEnd, rightEnd) {
  const sides = [];
  if (tile.includes(leftEnd)) sides.push("left");
  if (tile.includes(rightEnd)) sides.push("right");
  return [...new Set(sides)];
}

export function legalMoves(hand, leftEnd, rightEnd) {
  return hand.flatMap((tile) =>
    legalSides(tile, leftEnd, rightEnd).map((side) => ({ tile, side }))
  );
}

export class DominoGame {
  constructor(random = Math.random) {
    this.random = random;
    this.players = PLAYER_NAMES.map((name) => ({ name, hand: [], score: 0 }));
    this.round = 0;
    this.message = "";
    this.matchWinner = null;
    this.roundWinner = null;
    this.startRound();
  }

  startRound() {
    if (this.matchWinner !== null) return;
    const deck = shuffle(createDeck(), this.random);
    this.players.forEach((player, index) => {
      player.hand = deck.slice(index * 7, index * 7 + 7);
    });
    const opener = this.players.findIndex((player) =>
      player.hand.some((tile) => tile[0] === 6 && tile[1] === 6)
    );
    const doubleSix = [6, 6];
    this.players[opener].hand = this.players[opener].hand.filter(
      (tile) => tile[0] !== 6 || tile[1] !== 6
    );
    this.board = [{ tile: doubleSix, side: "open" }];
    this.leftEnd = 6;
    this.rightEnd = 6;
    this.currentPlayer = (opener + 1) % this.players.length;
    this.consecutivePasses = 0;
    this.roundWinner = null;
    this.round += 1;
    this.message = `${this.players[opener].name} posed the double-six.`;
  }

  getMoves(playerIndex = this.currentPlayer) {
    return legalMoves(this.players[playerIndex].hand, this.leftEnd, this.rightEnd);
  }

  play(playerIndex, tile, side) {
    if (this.roundWinner !== null) throw new Error("Round is complete.");
    if (playerIndex !== this.currentPlayer) throw new Error("It is not that player's turn.");
    const hand = this.players[playerIndex].hand;
    const tileIndex = hand.findIndex((held) => tileKey(held) === tileKey(tile));
    if (tileIndex === -1) throw new Error("That tile is not in the player's hand.");
    const sides = legalSides(tile, this.leftEnd, this.rightEnd);
    if (!sides.includes(side)) throw new Error("That tile cannot be played on that end.");

    const [left, right] = hand.splice(tileIndex, 1)[0];
    const matched = side === "left" ? this.leftEnd : this.rightEnd;
    const outward = left === matched ? right : left;
    const placed = side === "left" ? [outward, matched] : [matched, outward];
    this.board[side === "left" ? "unshift" : "push"]({ tile: placed, side });
    if (side === "left") this.leftEnd = outward;
    else this.rightEnd = outward;

    this.consecutivePasses = 0;
    const player = this.players[playerIndex];
    this.message = `${player.name} played ${placed.join("–")}.`;
    if (hand.length === 0) this.finishRound(playerIndex, `${player.name} dominoed!`);
    else this.currentPlayer = (playerIndex + 1) % this.players.length;
  }

  pass(playerIndex) {
    if (this.roundWinner !== null) throw new Error("Round is complete.");
    if (playerIndex !== this.currentPlayer) throw new Error("It is not that player's turn.");
    if (this.getMoves(playerIndex).length) throw new Error("A player may only pass with no legal move.");
    this.consecutivePasses += 1;
    this.message = `${this.players[playerIndex].name} knocked.`;
    if (this.consecutivePasses === this.players.length) this.finishBlockedRound();
    else this.currentPlayer = (playerIndex + 1) % this.players.length;
  }

  finishBlockedRound() {
    const counts = this.players.map((player) => pipCount(player.hand));
    const fewest = Math.min(...counts);
    const tied = counts.reduce((all, count, index) => {
      if (count === fewest) all.push(index);
      return all;
    }, []);
    if (tied.length > 1) {
      this.roundWinner = tied;
      this.message = `Blocked! ${tied.map((index) => this.players[index].name).join(" and ")} share the low hand on ${fewest}.`;
      return;
    }
    this.finishRound(tied[0], `Blocked game — ${this.players[tied[0]].name} has the low hand on ${fewest}.`);
  }

  finishRound(winner, message) {
    this.roundWinner = winner;
    this.players[winner].score += 1;
    this.message = message;
    if (this.players[winner].score >= TARGET_SCORE) this.matchWinner = winner;
  }
}
