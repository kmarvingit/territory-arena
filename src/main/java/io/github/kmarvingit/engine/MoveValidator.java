package io.github.kmarvingit.engine;

import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Position;

import java.util.Objects;
import java.util.Optional;

/**
 * Validates stone placements according to the game rules.
 */
public final class MoveValidator {

  private MoveValidator() {
  }

  /**
   * Validates a placement against the board without considering
   * turn order or game progress.
   *
   * @param board the current board
   * @param move the intended move
   * @return the first validation error or an empty Optional
   *         if the placement is valid
   */
  public static Optional<MoveError> validate(Board board, Move move) {
    Objects.requireNonNull(board, "Board must not be null");
    Objects.requireNonNull(move, "Move must not be null");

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

  /**
   * Validates a move against the current game state,
   * including turn order, available stones and board restrictions.
   *
   * @param state the current game state
   * @param move the intended move
   * @return the first validation error or an empty Optional
   *         if the move is valid
   */
  public static Optional<MoveError> validate(GameState state, Move move) {
    Objects.requireNonNull(state, "Game state must not be null");
    Objects.requireNonNull(move, "Move must not be null");

    if (state.isFinished()) {
      return Optional.of(MoveError.GAME_FINISHED);
    }

    if (state.activePlayer() != move.player()) {
      return Optional.of(MoveError.NOT_YOUR_TURN);
    }

    if (!state.activePlayerState().hasStonesLeft()) {
      return Optional.of(MoveError.NO_STONES_LEFT);
    }

    return validate(state.board(), move);
  }
}
