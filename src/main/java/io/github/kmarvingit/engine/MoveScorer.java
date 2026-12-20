package io.github.kmarvingit.engine;

import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.FieldType;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.ScoreBreakdown;

import java.util.Objects;
import java.util.Optional;

public final class MoveScorer {

  private MoveScorer() {
  }

  public static ScoreBreakdown score(Board board, Move move) {
    Objects.requireNonNull(board, "Board must not be null");
    Objects.requireNonNull(move, "Move must not be null");

    Optional<MoveError> error = MoveValidator.validate(board, move);

    if (error.isPresent()) {
      throw new IllegalArgumentException("Invalid move: " + error.get());
    }

    int placementPoints = 1;

    int fieldBonus = board.fieldAt(move.position()).getBonusPoints();

    int adjacentFields = (int) board.neighbours(move.position()).stream().filter(position -> board.playerAt(position).orElse(null) == move.player()).count();

    return new ScoreBreakdown(placementPoints, fieldBonus, adjacentFields);
  }
}
