package io.github.kmarvingit.model;

import java.util.List;

/**
 * Represents a position on a two-dimensional grid.
 * Coordinates are zero-based, starting at the top-left corner.
 * Board boundaries are validated by the Board class.
 *
 * @param row the row coordinate
 * @param col the column coordinate
 */
public record Position(int row, int col) {

  public List<Position> neighbours() {
    return List.of(new Position(row + 1, col), new Position(row - 1, col), new Position(row, col - 1),  new Position(row, col + 1) );
  }
}
