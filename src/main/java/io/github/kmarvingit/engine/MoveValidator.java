package io.github.kmarvingit.engine;

import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Position;

import java.util.Optional;

/**
 * Validates stone placements according to the game rules.
 */
public final class MoveValidator {

  private MoveValidator() {
  }

  /**
   * Validates a move without modifying the board.
   *
   * @param board the current board
   * @param move the intended move
   * @return the first validation error or an empty Optional
   *         if the move is valid
   */
  public static Optional<MoveError> validate(Board board, Move move) {
    Position position = move.position();

    if (!board.contains(position)) {
      return Optional.of(MoveError.OUTSIDE_BOARD);
    }

    if (!board.fieldAt(position).isPlayable()) {
      return Optional.of(MoveError.FIELD_NOT_PLAYABLE);
    }

    if (board.playerAt(position).isPresent()) {
      return Optional.of(MoveError.FIELD_OCCUPIED);
    }

    return Optional.empty();
  }
}
