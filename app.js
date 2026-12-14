import { DominoGame, legalSides, pipCount, tileKey } from "./game.js";

const $ = (selector) => document.querySelector(selector);
let game = new DominoGame();
let selected = null;
let aiTimer = null;
const pips = {
  0: [],
  1: [4],
  2: [1, 7],
  3: [1, 4, 7],
  4: [1, 2, 6, 7],
  5: [1, 2, 4, 6, 7],
  6: [1, 2, 3, 5, 6, 7]
};

function half(value) {
  const element = document.createElement("span");
  pips[value].forEach((position) => {
    const pip = document.createElement("i");
    pip.className = "pip";
    pip.dataset.pos = position;
    element.append(pip);
  });
  return element;
}

function makeTile(tile, options = {}) {
  const element = document.createElement(options.button ? "button" : "div");
  element.className = `domino${options.horizontal ? " horizontal" : ""}${options.board ? " board-tile" : ""}${options.playable ? " playable" : ""}`;
  element.title = `${tile[0]} – ${tile[1]}`;
  element.append(half(tile[0]));
  const divider = document.createElement("i");
  divider.className = "divider";
  element.append(divider, half(tile[1]));
  if (options.button) {
    element.setAttribute("aria-label", `Domino ${tile[0]} ${tile[1]}`);
    element.addEventListener("click", options.onClick);
  }
  return element;
}

function renderScores() {
  $("#scores").replaceChildren(...game.players.map((player, index) => {
    const score = document.createElement("div");
    score.className = `score${index === game.currentPlayer && game.roundWinner === null ? " active" : ""}`;
    score.innerHTML = `<span>${player.name}</span><b>${player.score}</b>`;
    return score;
  }));
}

function renderOpponents() {
  for (let index = 1; index < 4; index += 1) {
    const player = game.players[index];
    const opponent = $(`#player-${index}`);
    opponent.classList.toggle("active", index === game.currentPlayer && game.roundWinner === null);
    opponent.innerHTML = `<div class="avatar">${player.name[0]}</div><strong>${player.name}</strong>`;
    const backs = document.createElement("div");
    backs.className = "tile-backs";
    for (let count = 0; count < player.hand.length; count += 1) {
      const back = document.createElement("i");
      back.className = "tile-back";
      backs.append(back);
    }
    opponent.append(backs);
  }
}

function renderBoard() {
  const tiles = game.board.map((move, index) =>
    makeTile(move.tile, {
      board: true,
      horizontal: index !== 0 && move.tile[0] !== move.tile[1] && game.board.length > 3
    })
  );
  $("#board").replaceChildren(...tiles);
  requestAnimationFrame(() => {
    $("#board").scrollLeft = $("#board").scrollWidth / 2 - $("#board").clientWidth / 2;
  });
}

function chooseTile(tile) {
  selected = tileKey(tile);
  const sides = legalSides(tile, game.leftEnd, game.rightEnd);
  if (sides.length === 1) {
    playHuman(tile, sides[0]);
  } else {
    renderHand();
    $("#hint").textContent = `Double play: click either end to place ${tile.join("–")}.`;
    const board = $("#board");
    board.classList.add("choosing-end");
    setTimeout(() => board.classList.remove("choosing-end"), 300);
  }
}

function playHuman(tile, side) {
  game.play(0, tile, side);
  selected = null;
  render();
  scheduleAi();
}

function renderHand() {
  const moves = game.currentPlayer === 0 && game.roundWinner === null ? game.getMoves(0) : [];
  const playable = new Set(moves.map(({ tile }) => tileKey(tile)));
  const tiles = game.players[0].hand.map((tile) => {
    const element = makeTile(tile, {
      button: true,
      playable: playable.has(tileKey(tile)),
      onClick: () => chooseTile(tile)
    });
    if (tileKey(tile) === selected) element.classList.add("selected");
    element.disabled = !playable.has(tileKey(tile));
    return element;
  });
  $("#hand").replaceChildren(...tiles);
}

function render() {
  renderScores();
  renderOpponents();
  renderBoard();
  renderHand();
  $("#table-message").textContent = game.message;

  const yourTurn = game.currentPlayer === 0 && game.roundWinner === null;
  const noMoves = yourTurn && game.getMoves(0).length === 0;
  $("#knock-button").hidden = !noMoves;
  $("#round-actions").hidden = game.roundWinner === null;
  $("#round-actions").style.display = game.roundWinner === null ? "none" : "flex";
  $("#next-round").hidden = game.matchWinner !== null;
  $("#next-round").textContent = "Deal next round";
  $("#turn-label").textContent =
    game.matchWinner !== null ? `${game.players[game.matchWinner].name} win the match!` :
    game.roundWinner !== null ? "Round over" :
    yourTurn ? "Your turn" : `${game.players[game.currentPlayer].name} is playing`;
  $("#hint").textContent = game.roundWinner !== null
    ? "Count the tiles and deal again."
    : noMoves
      ? "No matching tile. Knock to pass your turn."
      : yourTurn
        ? "Choose a glowing tile to play it."
        : "Watch the open ends and plan your next play.";
}

function aiStep() {
  if (game.roundWinner !== null || game.currentPlayer === 0) return;
  const player = game.currentPlayer;
  const moves = game.getMoves(player);
  if (!moves.length) {
    game.pass(player);
  } else {
    moves.sort((first, second) =>
      second.tile[0] + second.tile[1] - (first.tile[0] + first.tile[1])
    );
    game.play(player, moves[0].tile, moves[0].side);
  }
  render();
  scheduleAi();
}

function scheduleAi() {
  clearTimeout(aiTimer);
  if (game.currentPlayer !== 0 && game.roundWinner === null) aiTimer = setTimeout(aiStep, 700);
}

$("#board").addEventListener("click", (event) => {
  if (!selected) return;
  const tile = game.players[0].hand.find((candidate) => tileKey(candidate) === selected);
  if (!tile) return;
  const sides = legalSides(tile, game.leftEnd, game.rightEnd);
  const bounds = $("#board").getBoundingClientRect();
  const side = event.clientX < bounds.left + bounds.width / 2 ? "left" : "right";
  if (sides.includes(side)) playHuman(tile, side);
});

$("#knock-button").addEventListener("click", () => {
  game.pass(0);
  render();
  scheduleAi();
});
$("#next-round").addEventListener("click", () => {
  game.startRound();
  selected = null;
  render();
  scheduleAi();
});
$("#new-match").addEventListener("click", () => {
  clearTimeout(aiTimer);
  game = new DominoGame();
  selected = null;
  render();
  scheduleAi();
});
$("#rules-button").addEventListener("click", () => $("#rules-dialog").showModal());
$(".close").addEventListener("click", () => $("#rules-dialog").close());

render();
scheduleAi();
