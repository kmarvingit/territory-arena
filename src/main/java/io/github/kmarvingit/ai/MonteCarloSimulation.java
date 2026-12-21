package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.RuleEngine;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;

import java.util.Objects;

/**
 * Simulates a complete game from a given game state using the
 * supplied bot strategy for both players.
 *
 * The original game state remains unchanged.
 */
public final class MonteCarloSimulation {

  private final Bot bot;
  private final RuleEngine ruleEngine;

  /**
   * Creates a Monte Carlo simulation with the given rollout strategy.
   *
   * @param bot the strategy used to select moves during the simulation
   * @param ruleEngine the rule engine used to execute moves
   * @throws NullPointerException if either argument is null
   */
  public MonteCarloSimulation(Bot bot, RuleEngine ruleEngine) {
    this.bot = Objects.requireNonNull(bot, "Bot must not be null");
    this.ruleEngine = Objects.requireNonNull(
        ruleEngine, "Rule engine must not be null"
    );
  }

  /**
   * Performs a single rollout from the given game state until
   * the game is finished.
   *
   * @param state the starting game state
   * @return the final game state after all remaining moves have been played
   * @throws NullPointerException if the game state is null
   * @throws IllegalStateException if no move is available in an unfinished game
   */
  public GameState simulate(GameState state) {
    Objects.requireNonNull(state, "Game state must not be null");

    while (!state.isFinished()) {
      Move move = bot.chooseMove(state)
          .orElseThrow(() -> new IllegalStateException(
              "No legal move available in unfinished game"
          ));

      // Continue the simulation from the newly created game state.
      state = ruleEngine.apply(state, move);
    }

    return state;
  }
}
