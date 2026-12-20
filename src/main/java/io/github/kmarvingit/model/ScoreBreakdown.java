package io.github.kmarvingit.model;

/**
 * Represents the individual scoring components of a move.
 */
public record ScoreBreakdown(
    int placementPoints,
    int fieldBonus,
    int adjacencyBonus
) {

  public ScoreBreakdown {
    if (placementPoints < 0) {
      throw new IllegalArgumentException("Placement points must not be negative");
    }

    if (fieldBonus < 0) {
      throw new IllegalArgumentException("Field bonus must not be negative");
    }

    if (adjacencyBonus < 0) {
      throw new IllegalArgumentException("Adjacency bonus must not be negative");
    }
  }

  /**
   * Returns the total number of points awarded for this move.
   */
  public int total() {
    return placementPoints + fieldBonus + adjacencyBonus;
  }
}