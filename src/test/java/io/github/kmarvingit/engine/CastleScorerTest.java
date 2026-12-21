package io.github.kmarvingit.engine;

import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CastleScorerTest {

  private Board board;

  @BeforeEach
  void setUp() {
    board = new Board();
  }

  // Castle ownership

  @Test
  void shouldReturnEmptyWhenNoStonesAreAdjacent() {
    // Act
    Optional<Player> result = CastleScorer.determineOwner(board);

    // Assert
    assertThat(result).isEmpty();
  }

  @Test
  void shouldReturnBlueWhenOnlyBlueIsAdjacent() {
    // Arrange
    board = board.withStone(new Position(1, 2), Player.BLUE);

    // Act
    Optional<Player> result = CastleScorer.determineOwner(board);

    // Assert
    assertThat(result).contains(Player.BLUE);
  }

  @Test
  void shouldReturnOrangeWhenOnlyOrangeIsAdjacent() {
    // Arrange
    board = board.withStone(new Position(2, 1), Player.ORANGE);

    // Act
    Optional<Player> result = CastleScorer.determineOwner(board);

    // Assert
    assertThat(result).contains(Player.ORANGE);
  }

  @Test
  void shouldReturnBlueWhenBlueHasMajority() {
    // Arrange
    board = board
        .withStone(new Position(1, 2), Player.BLUE)
        .withStone(new Position(2, 1), Player.BLUE)
        .withStone(new Position(2, 3), Player.BLUE)
        .withStone(new Position(3, 2), Player.ORANGE);

    // Act
    Optional<Player> result = CastleScorer.determineOwner(board);

    // Assert
    assertThat(result).contains(Player.BLUE);
  }

  @Test
  void shouldReturnOrangeWhenOrangeHasMajority() {
    // Arrange
    board = board
        .withStone(new Position(1, 2), Player.ORANGE)
        .withStone(new Position(2, 1), Player.ORANGE)
        .withStone(new Position(2, 3), Player.ORANGE)
        .withStone(new Position(3, 2), Player.BLUE);

    // Act
    Optional<Player> result = CastleScorer.determineOwner(board);

    // Assert
    assertThat(result).contains(Player.ORANGE);
  }

  @Test
  void shouldReturnOwnerWhenCastleIsCompletelySurroundedByOnePlayer() {
    // Arrange
    board = board
        .withStone(new Position(1, 2), Player.BLUE)
        .withStone(new Position(2, 1), Player.BLUE)
        .withStone(new Position(2, 3), Player.BLUE)
        .withStone(new Position(3, 2), Player.BLUE);

    // Act
    Optional<Player> result = CastleScorer.determineOwner(board);

    // Assert
    assertThat(result).contains(Player.BLUE);
  }

  @Test
  void shouldDetermineOwnerWhenCastleIsPartiallySurrounded() {
    // Arrange
    board = board
        .withStone(new Position(1, 2), Player.BLUE)
        .withStone(new Position(2, 1), Player.BLUE)
        .withStone(new Position(2, 3), Player.ORANGE);

    // Act
    Optional<Player> result = CastleScorer.determineOwner(board);

    // Assert
    assertThat(result).contains(Player.BLUE);
  }

  // Ties

  @Test
  void shouldReturnEmptyWhenBothPlayersHaveOneAdjacentStone() {
    // Arrange
    board = board
        .withStone(new Position(1, 2), Player.BLUE)
        .withStone(new Position(3, 2), Player.ORANGE);

    // Act
    Optional<Player> result = CastleScorer.determineOwner(board);

    // Assert
    assertThat(result).isEmpty();
  }

  @Test
  void shouldReturnEmptyWhenBothPlayersHaveTwoAdjacentStones() {
    // Arrange
    board = board
        .withStone(new Position(1, 2), Player.BLUE)
        .withStone(new Position(2, 1), Player.BLUE)
        .withStone(new Position(2, 3), Player.ORANGE)
        .withStone(new Position(3, 2), Player.ORANGE);

    // Act
    Optional<Player> result = CastleScorer.determineOwner(board);

    // Assert
    assertThat(result).isEmpty();
  }

  // Adjacency rules

  @Test
  void shouldIgnoreDiagonalStones() {
    // Arrange
    board = board
        .withStone(new Position(1, 1), Player.BLUE)
        .withStone(new Position(1, 3), Player.BLUE)
        .withStone(new Position(3, 1), Player.BLUE)
        .withStone(new Position(3, 3), Player.BLUE);

    // Act
    Optional<Player> result = CastleScorer.determineOwner(board);

    // Assert
    assertThat(result).isEmpty();
  }

  @Test
  void shouldIgnoreNonAdjacentStones() {
    // Arrange
    board = board
        .withStone(new Position(0, 0), Player.BLUE)
        .withStone(new Position(0, 2), Player.BLUE)
        .withStone(new Position(4, 4), Player.BLUE)
        .withStone(new Position(1, 2), Player.ORANGE);

    // Act
    Optional<Player> result = CastleScorer.determineOwner(board);

    // Assert
    assertThat(result).contains(Player.ORANGE);
  }

  // Null validation

  @Test
  void shouldRejectNullBoard() {
    // Act & Assert
    assertThatThrownBy(() -> CastleScorer.determineOwner(null))
        .isInstanceOf(NullPointerException.class);
  }

  // Immutability and determinism

  @Test
  void shouldNotModifyBoardDuringOwnershipDetermination() {
    // Arrange
    Position bluePosition = new Position(1, 2);
    Position orangePosition = new Position(2, 1);

    board = board
        .withStone(bluePosition, Player.BLUE)
        .withStone(orangePosition, Player.ORANGE);

    // Act
    CastleScorer.determineOwner(board);

    // Assert
    assertThat(board.playerAt(bluePosition)).contains(Player.BLUE);
    assertThat(board.playerAt(orangePosition)).contains(Player.ORANGE);
    assertThat(board.playerAt(Board.CASTLE_POSITION)).isEmpty();
    assertThat(board.playerAt(new Position(3, 2))).isEmpty();
  }

  @Test
  void shouldReturnSameOwnerForIdenticalInputs() {
    // Arrange
    board = board
        .withStone(new Position(1, 2), Player.BLUE)
        .withStone(new Position(2, 1), Player.BLUE)
        .withStone(new Position(3, 2), Player.ORANGE);

    // Act
    Optional<Player> firstResult = CastleScorer.determineOwner(board);
    Optional<Player> secondResult = CastleScorer.determineOwner(board);

    // Assert
    assertThat(firstResult).isEqualTo(secondResult);
    assertThat(firstResult).contains(Player.BLUE);
  }
}
