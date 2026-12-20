package io.github.kmarvingit.engine;

import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.PlayerState;
import io.github.kmarvingit.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoveValidatorTest {

  private Board board;
  private GameState gameState;

  @BeforeEach
  void setUp() {
    gameState = GameState.initial();
    board = gameState.board();
  }

  // Board validation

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
    Board occupiedBoard = board.withStone(position, Player.BLUE);
    Move move = new Move(Player.ORANGE, position);

    // Act
    Optional<MoveError> result = MoveValidator.validate(occupiedBoard, move);

    // Assert
    assertThat(result).contains(MoveError.FIELD_OCCUPIED);
  }

  @Test
  void shouldRejectMoveOnFieldOccupiedBySamePlayer() {
    // Arrange
    Position position = new Position(0, 0);
    Board occupiedBoard = board.withStone(position, Player.BLUE);
    Move move = new Move(Player.BLUE, position);

    // Act
    Optional<MoveError> result = MoveValidator.validate(occupiedBoard, move);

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

  // Game state validation

  @Test
  void shouldAcceptValidMoveForActivePlayer() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act
    Optional<MoveError> result = MoveValidator.validate(gameState, move);

    // Assert
    assertThat(result).isEmpty();
  }

  @Test
  void shouldRejectMoveWhenGameIsFinished() {
    // Arrange
    GameState finishedState = createFinishedGameState();
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act
    Optional<MoveError> result = MoveValidator.validate(finishedState, move);

    // Assert
    assertThat(result).contains(MoveError.GAME_FINISHED);
  }

  @Test
  void shouldRejectMoveWhenNotPlayersTurn() {
    // Arrange
    Move move = new Move(Player.ORANGE, new Position(0, 0));

    // Act
    Optional<MoveError> result = MoveValidator.validate(gameState, move);

    // Assert
    assertThat(result).contains(MoveError.NOT_YOUR_TURN);
  }

  @Test
  void shouldRejectMoveWhenPlayerHasNoStonesLeft() {
    // Arrange
    GameState state = new GameState(
        board,
        new PlayerState(Player.BLUE, 15, 0),
        new PlayerState(Player.ORANGE, 12, 1),
        Player.BLUE,
        23
    );

    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act
    Optional<MoveError> result = MoveValidator.validate(state, move);

    // Assert
    assertThat(result).contains(MoveError.NO_STONES_LEFT);
  }

  @Test
  void shouldRejectMoveOnOccupiedFieldInGameState() {
    // Arrange
    Position position = new Position(0, 0);
    Board occupiedBoard = board.withStone(position, Player.BLUE);

    GameState state = new GameState(
        occupiedBoard,
        gameState.blue().useStone().addPoints(1),
        gameState.orange(),
        Player.ORANGE,
        1
    );

    Move move = new Move(Player.ORANGE, position);

    // Act
    Optional<MoveError> result = MoveValidator.validate(state, move);

    // Assert
    assertThat(result).contains(MoveError.FIELD_OCCUPIED);
  }

  @Test
  void shouldRejectMoveOnCastleInGameState() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(2, 2));

    // Act
    Optional<MoveError> result = MoveValidator.validate(gameState, move);

    // Assert
    assertThat(result).contains(MoveError.FIELD_NOT_PLAYABLE);
  }

  @Test
  void shouldRejectMoveOutsideBoardInGameState() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(-1, 0));

    // Act
    Optional<MoveError> result = MoveValidator.validate(gameState, move);

    // Assert
    assertThat(result).contains(MoveError.OUTSIDE_BOARD);
  }

  // Validation priority

  @Test
  void shouldPrioritizeGameFinishedOverWrongTurn() {
    // Arrange
    GameState finishedState = createFinishedGameState();
    Move move = new Move(Player.ORANGE, new Position(0, 0));

    // Act
    Optional<MoveError> result = MoveValidator.validate(finishedState, move);

    // Assert
    assertThat(result).contains(MoveError.GAME_FINISHED);
  }

  @Test
  void shouldPrioritizeWrongTurnOverInvalidPosition() {
    // Arrange
    Move move = new Move(Player.ORANGE, new Position(-1, 0));

    // Act
    Optional<MoveError> result = MoveValidator.validate(gameState, move);

    // Assert
    assertThat(result).contains(MoveError.NOT_YOUR_TURN);
  }

  // Null validation

  @Test
  void shouldRejectNullGameState() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act & Assert
    assertThatThrownBy(() -> MoveValidator.validate((GameState) null, move))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullBoard() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act & Assert
    assertThatThrownBy(() -> MoveValidator.validate((Board) null, move))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullMoveForGameState() {
    // Act & Assert
    assertThatThrownBy(() -> MoveValidator.validate(gameState, null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullMoveForBoard() {
    // Act & Assert
    assertThatThrownBy(() -> MoveValidator.validate(board, null))
        .isInstanceOf(NullPointerException.class);
  }

  // Immutability

  @Test
  void shouldNotModifyGameStateDuringValidation() {
    // Arrange
    Position position = new Position(0, 0);
    Move move = new Move(Player.BLUE, position);

    // Act
    MoveValidator.validate(gameState, move);

    // Assert
    assertThat(gameState.board().playerAt(position)).isEmpty();
    assertThat(gameState.activePlayer()).isEqualTo(Player.BLUE);
    assertThat(gameState.blue().remainingStones()).isEqualTo(12);
    assertThat(gameState.orange().remainingStones()).isEqualTo(12);
    assertThat(gameState.blue().score()).isZero();
    assertThat(gameState.orange().score()).isZero();
    assertThat(gameState.moveNumber()).isZero();
    assertThat(gameState.isFinished()).isFalse();
  }

  // Test helpers

  private GameState createFinishedGameState() {
    return new GameState(
        board,
        new PlayerState(Player.BLUE, 15, 0),
        new PlayerState(Player.ORANGE, 18, 0),
        Player.BLUE,
        24
    );
  }
}
