# Territory Arena

Take a diamond for points now, or claim a square beside the castle to secure a bonus later? Territory Arena is a two-player Java strategy game built around decisions like this.

**Status:** Project setup. This README describes the planned rules and the first development goal: a deterministic evaluator that ranks legal moves and explains each score.

## How to play

Blue and Orange each have 12 stones. Blue goes first. On each turn, place one stone on any empty square except the castle. Stones stay where they are. After 24 turns, all playable squares are occupied. Add the castle bonus to the scores. The higher score wins; equal scores mean a draw.

### Starting Board

Coordinates are written as **(row, column)**, starting at zero in the top-left corner.

|   | 0 | 1 | 2 | 3 | 4 |
|---|---|---|---|---|---|
| **0** | ⬜ | ⬜ | ⭐ | ⬜ | ⬜ |
| **1** | ⬜ | 💎 | ⬜ | 💎 | ⬜ |
| **2** | ⭐ | ⬜ | 🏰 | ⬜ | ⭐ |
| **3** | ⬜ | 💎 | ⬜ | 💎 | ⬜ |
| **4** | ⬜ | ⬜ | ⭐ | ⬜ | ⬜ |

### Field Types

| Icon | Type | Bonus | Playable |
|:----:|------|-------|:--------:|
| ⬜ | `NORMAL` | 0 | Yes |
| ⭐ | `STAR` | +1 | Yes |
| 💎 | `DIAMOND` | +2 | Yes |
| 🏰 | `CASTLE` | +3 at game end | No |
| 🔵 | `BLUE` | — | Occupied |
| 🟠 | `ORANGE` | — | Occupied |

### Scoring a move

Every placement earns **1 point**, plus the square's bonus and **1 point for each adjacent stone of your own color**. Only the four directions up, down, left, and right count. Each pair scores once, when the second stone is placed.

For example, placing a stone on a diamond next to two of your own stones earns **5 points**: 1 for the stone, 2 for the diamond, and 2 for the new pairs.

### Castle control

At the end of the game, count the stones directly above, below, left, and right of the castle. The player with more stones on these four squares earns **3 extra points**. A 2–2 split awards nothing. The four diamonds are diagonal to the castle, so they never count toward control.

## A Decision on Blue's Turn

After four turns, Blue (🔵) and Orange (🟠) each have two stones
on the board. It is now Blue's turn.

|   | 0 | 1 | 2 | 3 | 4 |
|---|---|---|---|---|---|
| **0** | ⬜ | ⬜ | ⭐ | ⬜ | 🟠 |
| **1** | ⬜ | 💎 | 🔵 | 💎 | ⬜ |
| **2** | ⭐ | 🔵 | 🏰 | 🟠 | ⭐ |
| **3** | ⬜ | 💎 | ⬜ | 💎 | ⬜ |
| **4** | ⬜ | ⬜ | ⭐ | ⬜ | ⬜ |

### Current Game State

- 🔵 Blue controls two squares adjacent to the castle.
- 🟠 Orange controls one square adjacent to the castle.
- 🏰 One adjacent square remains available at (3, 2).

### Possible Moves

| Move | Base Points | Field Bonus | Adjacency Bonus | Total |
|------|:-----------:|:-----------:|:---------------:|:-----:|
| 💎 Diamond (1, 1) | +1 | +2 | +2 | **5** |
| ⭐ Star (0, 2) | +1 | +1 | +1 | **3** |
| ⬜ Normal (3, 2) | +1 | +0 | +0 | **1** |

### Greedy vs. Strategic Decision

**Greedy evaluation**

A greedy evaluator selects the diamond at (1, 1),
as it provides the highest immediate score of 5 points.

**Strategic evaluation**

Placing a stone at (3, 2) provides only 1 immediate point
but guarantees Blue a 3–1 majority around the castle
and secures the 3-point endgame bonus.

If Blue chooses the diamond instead, Orange can occupy
(3, 2) and force a 2–2 split, preventing Blue from
receiving the castle bonus.

This example illustrates the difference between maximizing
immediate rewards and considering long-term strategic advantages.

A **greedy evaluator** ranks (1, 1) first. But (3, 2) is the last free square next to the castle. Taking it guarantees Blue a 3–1 majority and the endgame bonus. If Blue takes the diamond instead, Orange can play (3, 2) to force a 2–2 split.

## Move evaluator

The rule engine determines which moves are legal and what each move changes. The evaluator uses those results to answer a different question: **Which moves score the most right now?**

1. Ask the rule engine for every legal move.
2. Simulate each move from the same starting position without changing the original board.
3. Calculate the moving player's score gain and record its breakdown.
4. Sort by score gain, highest first. Break ties by lower row, then lower column.

The result is a ranked list, not an automatic move. A future hint feature could explain the top choice to a player, while a bot could choose a move from the same list.

## Build and test

Install JDK 27 and Apache Maven. From the directory containing `pom.xml`, run:

```bash
mvn clean verify
```

The project uses JUnit 5 for unit tests.

## Roadmap

- [ ] Model the board, square types, players, and moves.
- [ ] Generate legal moves and reject occupied squares and the castle.
- [ ] Score placements and simulate moves without changing the original state.
- [ ] Rank all legal moves and explain the score of each one.
- [ ] Test the example above, deterministic tie-breaking, and state preservation.
- [ ] Implement turn order, castle scoring, and win or draw detection.

Later experiments may include a heuristic that considers castle control, matches between bots, and Monte Carlo simulations.
