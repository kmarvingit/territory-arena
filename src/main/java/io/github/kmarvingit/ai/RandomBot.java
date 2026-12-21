package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.LegalMoveGenerator;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Selects a legal move uniformly at random without evaluating
 * its potential score or strategic value.
 */
public final class RandomBot implements Bot {

  private final RandomGenerator random;

  /**
   * Creates a random bot using the given random number generator.
   *
   * @param random the random number generator used for move selection
   * @throws NullPointerException if the random generator is null
   */
  public RandomBot(RandomGenerator random) {
    this.random = Objects.requireNonNull(
        random, "Random generator must not be null"
    );
  }

  /**
   * Selects a random legal move for the active player.
   *
   * @param state the current game state
   * @return a randomly selected legal move or an empty Optional
   *         if no legal moves are available
   * @throws NullPointerException if the game state is null
   */
  @Override
  public Optional<Move> chooseMove(GameState state) {
    Objects.requireNonNull(state, "Game state must not be null");

    List<Move> legalMoves = LegalMoveGenerator.generate(state);

    if (legalMoves.isEmpty()) {
      return Optional.empty();
    }

    int randomIndex = random.nextInt(legalMoves.size());

    return Optional.of(legalMoves.get(randomIndex));
  }
}
