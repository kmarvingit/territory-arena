package io.github.kmarvingit.engine;

import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.Position;
import io.github.kmarvingit.model.ScoreBreakdown;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoveScorerTest {

  private Board board;

  @BeforeEach
  void setUp() {
    board = new Board();
  }

  // Placement and field bonuses

  @Test
  void shouldScoreNormalFieldWithoutNeighbours() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act
    ScoreBreakdown result = MoveScorer.score(board, move);

    // Assert
    assertThat(result.placementPoints()).isEqualTo(1);
    assertThat(result.fieldBonus()).isZero();
    assertThat(result.adjacencyBonus()).isZero();
    assertThat(result.total()).isEqualTo(1);
  }

  @Test
  void shouldScoreStarFieldWithoutNeighbours() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 2));

    // Act
    ScoreBreakdown result = MoveScorer.score(board, move);

    // Assert
    assertThat(result.placementPoints()).isEqualTo(1);
    assertThat(result.fieldBonus()).isEqualTo(1);
    assertThat(result.adjacencyBonus()).isZero();
    assertThat(result.total()).isEqualTo(2);
  }

  @Test
  void shouldScoreDiamondFieldWithoutNeighbours() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(1, 1));

    // Act
    ScoreBreakdown result = MoveScorer.score(board, move);

    // Assert
    assertThat(result.placementPoints()).isEqualTo(1);
    assertThat(result.fieldBonus()).isEqualTo(2);
    assertThat(result.adjacencyBonus()).isZero();
    assertThat(result.total()).isEqualTo(3);
  }

  // Adjacency bonuses

  @Test
  void shouldScoreOneFriendlyNeighbour() {
    // Arrange
    board = board.withStone(new Position(0, 1), Player.BLUE);
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act
    ScoreBreakdown result = MoveScorer.score(board, move);

    // Assert
    assertThat(result.adjacencyBonus()).isEqualTo(1);
    assertThat(result.total()).isEqualTo(2);
  }

  @Test
  void shouldScoreDiamondFieldWithTwoFriendlyNeighbours() {
    // Arrange
    board = board
        .withStone(new Position(0, 1), Player.BLUE)
        .withStone(new Position(1, 0), Player.BLUE);

    Move move = new Move(Player.BLUE, new Position(1, 1));

    // Act
    ScoreBreakdown result = MoveScorer.score(board, move);

    // Assert
    assertThat(result.placementPoints()).isEqualTo(1);
    assertThat(result.fieldBonus()).isEqualTo(2);
    assertThat(result.adjacencyBonus()).isEqualTo(2);
    assertThat(result.total()).isEqualTo(5);
  }

  @Test
  void shouldScoreFourFriendlyNeighbours() {
    // Arrange
    board = board
        .withStone(new Position(0, 1), Player.BLUE)
        .withStone(new Position(2, 1), Player.BLUE)
        .withStone(new Position(1, 0), Player.BLUE)
        .withStone(new Position(1, 2), Player.BLUE);

    Move move = new Move(Player.BLUE, new Position(1, 1));

    // Act
    ScoreBreakdown result = MoveScorer.score(board, move);

    // Assert
    assertThat(result.placementPoints()).isEqualTo(1);
    assertThat(result.fieldBonus()).isEqualTo(2);
    assertThat(result.adjacencyBonus()).isEqualTo(4);
    assertThat(result.total()).isEqualTo(7);
  }

  @Test
  void shouldIgnoreOpponentNeighbours() {
    // Arrange
    board = board
        .withStone(new Position(0, 1), Player.ORANGE)
        .withStone(new Position(1, 0), Player.ORANGE);

    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act
    ScoreBreakdown result = MoveScorer.score(board, move);

    // Assert
    assertThat(result.adjacencyBonus()).isZero();
    assertThat(result.total()).isEqualTo(1);
  }

  @Test
  void shouldOnlyCountFriendlyNeighboursWhenBothPlayersAreAdjacent() {
    // Arrange
    board = board
        .withStone(new Position(0, 1), Player.BLUE)
        .withStone(new Position(1, 0), Player.BLUE)
        .withStone(new Position(2, 1), Player.ORANGE)
        .withStone(new Position(1, 2), Player.ORANGE);

    Move move = new Move(Player.BLUE, new Position(1, 1));

    // Act
    ScoreBreakdown result = MoveScorer.score(board, move);

    // Assert
    assertThat(result.adjacencyBonus()).isEqualTo(2);
    assertThat(result.total()).isEqualTo(5);
  }

  @Test
  void shouldIgnoreDiagonalNeighbours() {
    // Arrange
    board = board
        .withStone(new Position(0, 0), Player.BLUE)
        .withStone(new Position(0, 2), Player.BLUE)
        .withStone(new Position(2, 0), Player.BLUE);

    Move move = new Move(Player.BLUE, new Position(1, 1));

    // Act
    ScoreBreakdown result = MoveScorer.score(board, move);

    // Assert
    assertThat(result.adjacencyBonus()).isZero();
    assertThat(result.total()).isEqualTo(3);
  }

  @Test
  void shouldOnlyCountDirectNeighboursAndNotEntireCluster() {
    // Arrange
    board = board
        .withStone(new Position(0, 1), Player.BLUE)
        .withStone(new Position(0, 2), Player.BLUE)
        .withStone(new Position(0, 3), Player.BLUE);

    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act
    ScoreBreakdown result = MoveScorer.score(board, move);

    // Assert
    assertThat(result.adjacencyBonus()).isEqualTo(1);
    assertThat(result.total()).isEqualTo(2);
  }

  @Test
  void shouldCalculateScoreForOrangePlayer() {
    // Arrange
    board = board
        .withStone(new Position(0, 1), Player.ORANGE)
        .withStone(new Position(1, 0), Player.BLUE);

    Move move = new Move(Player.ORANGE, new Position(1, 1));

    // Act
    ScoreBreakdown result = MoveScorer.score(board, move);

    // Assert
    assertThat(result.adjacencyBonus()).isEqualTo(1);
    assertThat(result.total()).isEqualTo(4);
  }

  // Invalid moves

  @Test
  void shouldRejectMoveOnOccupiedField() {
    // Arrange
    Position position = new Position(0, 0);
    board = board.withStone(position, Player.ORANGE);
    Move move = new Move(Player.BLUE, position);

    // Act & Assert
    assertThatThrownBy(() -> MoveScorer.score(board, move))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectMoveOnCastle() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(2, 2));

    // Act & Assert
    assertThatThrownBy(() -> MoveScorer.score(board, move))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectMoveOutsideBoard() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(-1, 0));

    // Act & Assert
    assertThatThrownBy(() -> MoveScorer.score(board, move))
        .isInstanceOf(IllegalArgumentException.class);
  }

  // Null validation

  @Test
  void shouldRejectNullBoard() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act & Assert
    assertThatThrownBy(() -> MoveScorer.score(null, move))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullMove() {
    // Act & Assert
    assertThatThrownBy(() -> MoveScorer.score(board, null))
        .isInstanceOf(NullPointerException.class);
  }

  // Immutability and determinism

  @Test
  void shouldNotModifyBoardDuringScoring() {
    // Arrange
    Position existingPosition = new Position(0, 1);
    Position targetPosition = new Position(1, 1);

    board = board.withStone(existingPosition, Player.BLUE);
    Move move = new Move(Player.BLUE, targetPosition);

    // Act
    MoveScorer.score(board, move);

    // Assert
    assertThat(board.playerAt(existingPosition)).contains(Player.BLUE);
    assertThat(board.playerAt(targetPosition)).isEmpty();
    assertThat(board.canPlaceAt(targetPosition)).isTrue();
  }

  @Test
  void shouldReturnSameScoreForIdenticalInputs() {
    // Arrange
    board = board
        .withStone(new Position(0, 1), Player.BLUE)
        .withStone(new Position(1, 0), Player.BLUE);

    Move move = new Move(Player.BLUE, new Position(1, 1));

    // Act
    ScoreBreakdown firstResult = MoveScorer.score(board, move);
    ScoreBreakdown secondResult = MoveScorer.score(board, move);

    // Assert
    assertThat(firstResult).isEqualTo(secondResult);
  }
}
