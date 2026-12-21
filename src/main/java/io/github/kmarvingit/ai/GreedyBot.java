package io.github.kmarvingit.ai;

import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class GreedyBot implements Bot {

  private MoveEvaluator moveEvaluator;

  public GreedyBot(MoveEvaluator moveEvaluator) {
    this.moveEvaluator = Objects.requireNonNull(
        moveEvaluator, "Move evaluator must not be null"
    );
  }

  @Override
  public Optional<Move> chooseMove(GameState state) {
    Objects.requireNonNull(state, "Game state must not be null.");
    List<EvaluatedMove> evaluatedMoves = moveEvaluator.evaluate(state);

    return evaluatedMoves.isEmpty() ? Optional.empty() : Optional.of(evaluatedMoves.getFirst().move());
  }
}
