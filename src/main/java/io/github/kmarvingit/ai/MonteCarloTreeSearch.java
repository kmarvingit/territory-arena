package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.LegalMoveGenerator;
import io.github.kmarvingit.engine.RuleEngine;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

public final class MonteCarloTreeSearch {

  private final RuleEngine ruleEngine;
  private final RandomGenerator random;

  public MonteCarloTreeSearch(
      RuleEngine ruleEngine,
      RandomGenerator random
  ) {
    this.ruleEngine = Objects.requireNonNull(ruleEngine);
    this.random = Objects.requireNonNull(random);
  }

  /**
   * Traverses the search tree until a terminal or
   * not fully expanded node is reached.
   */
  MonteCarloNode select(MonteCarloNode root) {
    MonteCarloNode current = root;

    while (!current.isTerminal() && current.isFullyExpanded()) {
      current = current.selectBestChild();
    }

    return current;
  }

  /**
   * Simulates random legal moves until the game is finished.
   *
   * @param gameState the starting state of the simulation
   * @return the final game state
   */
  GameState simulate(GameState gameState) {
    GameState current = Objects.requireNonNull(gameState);

    while (!current.isFinished()) {

      // Generate all legal moves for the current state.
      List<Move> moves = LegalMoveGenerator.generate(current);

      if (moves.isEmpty()) {
        throw new IllegalStateException(
            "Non-terminal game state has no legal moves"
        );
      }

      // Select a random legal move.
      int randomIndex = random.nextInt(moves.size());
      Move move = moves.get(randomIndex);

      // Apply the move and update the current state.
      current = ruleEngine.apply(current, move);
    }

    return current;
  }
}
