package io.github.kmarvingit.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PositionTest {

  @Test
  void shouldReturnFourOrthogonalNeighbours() {
    // Arrange
    Position position = new Position(1, 3);

    // Act
    List<Position> neighbours = position.neighbours();

    // Assert
    assertThat(neighbours).containsExactlyInAnyOrder(
        new Position(0, 3),
        new Position(2, 3),
        new Position(1, 2),
        new Position(1, 4)
    );
  }

  @Test
  void shouldIncludeNeighboursOutsideBoard() {
    // Arrange
    Position position = new Position(0, 0);

    // Act
    List<Position> neighbours = position.neighbours();

    // Assert
    assertThat(neighbours).containsExactlyInAnyOrder(
        new Position(-1, 0),
        new Position(1, 0),
        new Position(0, -1),
        new Position(0, 1)
    );
  }

  @Test
  void shouldNotIncludeDiagonalNeighbours() {
    // Arrange
    Position position = new Position(2, 2);

    // Act
    List<Position> neighbours = position.neighbours();

    // Assert
    assertThat(neighbours).doesNotContain(
        new Position(1, 1),
        new Position(1, 3),
        new Position(3, 1),
        new Position(3, 3)
    );
  }
}
