package io.github.kmarvingit.engine;

import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class MoveValidatorTest {

  private Board board;

  @BeforeEach
  void setUp() {
    board = new Board();
  }

  @Test
  void shouldAcceptMoveOnNormalField() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act
    Optional<MoveError> result = MoveValidator.validate(board, move);

    // Assert
    assertThat(result).isEmpty();
  }

  @Test
  void shouldAcceptMoveOnStarField() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 2));

    // Act
    Optional<MoveError> result = MoveValidator.validate(board, move);

    // Assert
    assertThat(result).isEmpty();
  }

  @Test
  void shouldAcceptMoveOnDiamondField() {
    // Arrange
    Move move = new Move(Player.ORANGE, new Position(1, 1));

    // Act
    Optional<MoveError> result = MoveValidator.validate(board, move);

    // Assert
    assertThat(result).isEmpty();
  }

  @Test
  void shouldRejectMoveOutsideBoard() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(-1, 0));

    // Act
    Optional<MoveError> result = MoveValidator.validate(board, move);

    // Assert
    assertThat(result).contains(MoveError.OUTSIDE_BOARD);
  }

  @Test
  void shouldRejectMoveOnCastle() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(2, 2));

    // Act
    Optional<MoveError> result = MoveValidator.validate(board, move);

    // Assert
    assertThat(result).contains(MoveError.FIELD_NOT_PLAYABLE);
  }

  @Test
  void shouldRejectMoveOnFieldOccupiedByOpponent() {
    // Arrange
    Position position = new Position(0, 0);
    board = board.withStone(position, Player.BLUE);
    Move move = new Move(Player.ORANGE, position);

    // Act
    Optional<MoveError> result = MoveValidator.validate(board, move);

    // Assert
    assertThat(result).contains(MoveError.FIELD_OCCUPIED);
  }

  @Test
  void shouldRejectMoveOnFieldOccupiedBySamePlayer() {
    // Arrange
    Position position = new Position(0, 0);
    board = board.withStone(position, Player.BLUE);
    Move move = new Move(Player.BLUE, position);

    // Act
    Optional<MoveError> result = MoveValidator.validate(board, move);

    // Assert
    assertThat(result).contains(MoveError.FIELD_OCCUPIED);
  }

  @Test
  void shouldNotModifyBoardDuringValidation() {
    // Arrange
    Position position = new Position(1, 1);
    Move move = new Move(Player.BLUE, position);

    // Act
    MoveValidator.validate(board, move);

    // Assert
    assertThat(board.playerAt(position)).isEmpty();
    assertThat(board.canPlaceAt(position)).isTrue();
  }
}
