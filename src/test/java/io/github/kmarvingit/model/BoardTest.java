package io.github.kmarvingit.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BoardTest {

  private Board board;

  private static List<Position> generateAllPositions() {
    List<Position> positions = new ArrayList<>();

    for (int row = 0; row < Board.SIZE; row++) {
      for (int col = 0; col < Board.SIZE; col++) {
        positions.add(new Position(row, col));
      }
    }

    return positions;
  }

  @BeforeEach
  void setUp() {
    board = new Board();
  }

  @Test
  void shouldCreateEmptyBoard() {
    for (Position position : generateAllPositions()) {
      assertThat(board.playerAt(position)).as("Stone at %s", position).isEmpty();
    }
  }

  @Test
  void shouldHaveCorrectFieldLayout() {
    // Arrange: the standard layout from the README
    List<Position> stars = List.of(
        new Position(0, 2), new Position(2, 0),
        new Position(2, 4), new Position(4, 2)
    );
    List<Position> diamonds = List.of(
        new Position(1, 1), new Position(1, 3),
        new Position(3, 1), new Position(3, 3)
    );
    Position castle = new Position(2, 2);

    // Act & Assert
    assertThat(Board.SIZE).isEqualTo(5);
    for (Position position : generateAllPositions()) {
      FieldType expected = FieldType.NORMAL;
      if (stars.contains(position)) {
        expected = FieldType.STAR;
      } else if (diamonds.contains(position)) {
        expected = FieldType.DIAMOND;
      } else if (position.equals(castle)) {
        expected = FieldType.CASTLE;
      }

      assertThat(board.fieldAt(position)).as("Field at %s", position).isEqualTo(expected);
    }
  }

  @Test
  void shouldAcceptPositionsWithinBoard() {
    for (Position position : generateAllPositions()) {
      assertThat(board.contains(position)).as("Inside: %s", position).isTrue();
    }
  }

  @Test
  void shouldRejectPositionsOutsideBoard() {
    // Arrange: one position beyond each edge
    List<Position> outside = List.of(
        new Position(-1, 2), new Position(5, 2),
        new Position(2, -1), new Position(2, 5)
    );

    // Act & Assert
    for (Position position : outside) {
      assertThat(board.contains(position)).as("Inside: %s", position).isFalse();
      assertThat(board.canPlaceAt(position)).as("Playable: %s", position).isFalse();
      assertThatThrownBy(() -> board.withStone(position, Player.BLUE))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void shouldAllowPlacementOnEveryFreeFieldExceptTheCastle() {
    // Arrange
    Position castle = new Position(2, 2);

    // Act
    List<Position> playable = generateAllPositions().stream()
        .filter(board::canPlaceAt)
        .toList();

    // Assert
    assertThat(playable).hasSize(24).doesNotContain(castle);
  }

  @Test
  void shouldRejectPlacementOnCastle() {
    // Arrange
    Position castle = new Position(2, 2);

    // Act & Assert: the castle is inside the board and empty, but not playable
    assertThat(board.contains(castle)).isTrue();
    assertThat(board.playerAt(castle)).isEmpty();
    assertThat(board.canPlaceAt(castle)).isFalse();
    assertThatThrownBy(() -> board.withStone(castle, Player.BLUE))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectPlacementOnOccupiedField() {
    // Arrange
    Position position = new Position(1, 3);
    Board occupied = board.withStone(position, Player.BLUE);

    // Act & Assert
    assertThat(occupied.canPlaceAt(position)).isFalse();
    assertThatThrownBy(() -> occupied.withStone(position, Player.ORANGE))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(occupied.playerAt(position)).contains(Player.BLUE);
  }

  @Test
  void shouldRejectNullPlayer() {
    assertThatThrownBy(() -> board.withStone(new Position(0, 0), null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldPlaceStoneWithoutChangingFieldType() {
    // Arrange
    Position diamond = new Position(1, 3);

    // Act
    Board updated = board.withStone(diamond, Player.ORANGE);

    // Assert
    assertThat(updated.playerAt(diamond)).contains(Player.ORANGE);
    assertThat(updated.fieldAt(diamond)).isEqualTo(FieldType.DIAMOND);
  }

  @Test
  void shouldNotModifyOriginalBoard() {
    // Arrange
    Position position = new Position(0, 1);

    // Act
    Board updated = board.withStone(position, Player.BLUE);

    // Assert
    assertThat(updated).isNotSameAs(board);
    assertThat(updated.playerAt(position)).contains(Player.BLUE);
    assertThat(board.playerAt(position)).isEmpty();
    assertThat(board.canPlaceAt(position)).isTrue();
  }

  @Test
  void shouldCreateIndependentSimulationsAndPreserveExistingStones() {
    // Arrange: both simulations start with the same blue stone
    Position existing = new Position(0, 0);
    Position first = new Position(1, 0);
    Position second = new Position(0, 1);
    Board original = board.withStone(existing, Player.BLUE);

    // Act: simulate two alternative moves for Orange
    Board simulationA = original.withStone(first, Player.ORANGE);
    Board simulationB = original.withStone(second, Player.ORANGE);

    // Assert
    assertThat(original.playerAt(first)).isEmpty();
    assertThat(original.playerAt(second)).isEmpty();

    assertThat(simulationA.playerAt(existing)).contains(Player.BLUE);
    assertThat(simulationA.playerAt(first)).contains(Player.ORANGE);
    assertThat(simulationA.playerAt(second)).isEmpty();

    assertThat(simulationB.playerAt(existing)).contains(Player.BLUE);
    assertThat(simulationB.playerAt(first)).isEmpty();
    assertThat(simulationB.playerAt(second)).contains(Player.ORANGE);
  }

  @Test
  void shouldReturnFourNeighboursIncludingCastleAndOccupiedFields() {
    // Arrange
    Board occupied = board.withStone(new Position(1, 1), Player.BLUE);

    // Act
    List<Position> neighbours = occupied.neighbours(new Position(1, 2));

    // Assert
    assertThat(neighbours).containsExactlyInAnyOrder(
        new Position(0, 2), new Position(2, 2),
        new Position(1, 1), new Position(1, 3)
    );
  }

  @Test
  void shouldReturnThreeNeighboursForEdgePosition() {
    List<Position> neighbours = board.neighbours(new Position(0, 2));

    assertThat(neighbours).containsExactlyInAnyOrder(
        new Position(0, 1), new Position(0, 3), new Position(1, 2)
    );
  }

  @Test
  void shouldReturnTwoNeighboursForCornerPosition() {
    List<Position> neighbours = board.neighbours(new Position(4, 4));

    assertThat(neighbours).containsExactlyInAnyOrder(
        new Position(3, 4), new Position(4, 3)
    );
  }

  @Test
  void shouldThrowExceptionForInvalidPosition() {
    // Arrange
    Position outside = new Position(-1, 0);

    // Act & Assert
    assertThatThrownBy(() -> board.fieldAt(outside))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> board.playerAt(outside))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> board.neighbours(outside))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
