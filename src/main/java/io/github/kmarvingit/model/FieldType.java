package io.github.kmarvingit.model;

/**
 * Represents the different field types on the game board.
 * Each field type defines its immediate bonus points
 * and whether a stone can be placed on it.
 */
public enum FieldType {
  NORMAL(0, true),
  STAR(1, true),
  DIAMOND(2, true),
  CASTLE(0, false);

  private final int bonusPoints;
  private final boolean playable;

  FieldType(int bonusPoints, boolean playable) {
    this.bonusPoints = bonusPoints;
    this.playable = playable;
  }

  public int getBonusPoints() {
    return bonusPoints;
  }

  public boolean isPlayable() {
    return playable;
  }
}
