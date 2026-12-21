package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.LegalMoveGenerator;
import io.github.kmarvingit.engine.MoveScorer;
import io.github.kmarvingit.engine.RuleEngine;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Evaluates all legal moves using a deterministic, greedy strategy.
 * Each move is simulated independently to determine its immediate
 * score gain without modifying the original game state.
 */
public final class MoveEvaluator {

  private final RuleEngine ruleEngine;

  public MoveEvaluator(RuleEngine ruleEngine) {
    this.ruleEngine = Objects.requireNonNull(ruleEngine);
  }

  /**
   * Evaluates and ranks all legal moves for the active player.
   * Moves are ranked by descending score gain, with ties resolved
   * by ascending row and column coordinates.
   *
   * @param state the current game state
   * @return an unmodifiable list of evaluated moves, best move first,
   *         or an empty list if no legal moves are available
   * @throws NullPointerException if the game state is null
   */
  public List<EvaluatedMove> evaluate(GameState state) {
    Objects.requireNonNull(state, "Game State must not be null");

    List<EvaluatedMove> evaluatedMoves = new ArrayList<>();
    for (Move move : LegalMoveGenerator.generate(state)) {
      GameState newGameState = ruleEngine.apply(state, move);

      int scoreGain = newGameState.playerState(move.player()).score()
          - state.playerState(move.player()).score();


      evaluatedMoves.add(new EvaluatedMove(move, MoveScorer.score(state.board(), move), scoreGain));
    }
    evaluatedMoves.sort(
        Comparator.comparingInt(EvaluatedMove::scoreGain)
            .reversed()
            .thenComparingInt(e -> e.move().position().row())
            .thenComparingInt(e -> e.move().position().col())
    );

    return List.copyOf(evaluatedMoves);
  }
}
