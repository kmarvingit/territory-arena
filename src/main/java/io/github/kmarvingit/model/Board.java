package io.github.kmarvingit.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Represents an immutable game board containing the field layout
 * and the currently placed stones.
 */
public final class Board {

  public static final int SIZE = 5;

  private static final FieldType[][] FIELDS = {
      {FieldType.NORMAL, FieldType.NORMAL, FieldType.STAR, FieldType.NORMAL, FieldType.NORMAL},
      {FieldType.NORMAL, FieldType.DIAMOND, FieldType.NORMAL, FieldType.DIAMOND, FieldType.NORMAL},
      {FieldType.STAR, FieldType.NORMAL, FieldType.CASTLE, FieldType.NORMAL, FieldType.STAR},
      {FieldType.NORMAL, FieldType.DIAMOND, FieldType.NORMAL, FieldType.DIAMOND, FieldType.NORMAL},
      {FieldType.NORMAL, FieldType.NORMAL, FieldType.STAR, FieldType.NORMAL, FieldType.NORMAL}
  };

  private final Map<Position, Player> stones;

  public static final Position CASTLE_POSITION = new Position(2, 2);

  /**
   * Creates an empty board without any placed stones.
   */
  public Board() {
    this.stones = Map.of();
  }

  /**
   * Creates a board with an existing stone configuration.
   *
   * @param stones the currently placed stones
   */
  private Board(Map<Position, Player> stones) {
    this.stones = Map.copyOf(stones);
  }

  /**
   * Checks whether a position is within the board boundaries.
   *
   * @param position the position to check
   * @return true if the position is inside the board
   */
  public boolean contains(Position position) {
    return position.row() >= 0
        && position.row() < SIZE
        && position.col() >= 0
        && position.col() < SIZE;
  }

  /**
   * Returns the field type at the given position.
   *
   * @param position the position to inspect
   * @return the corresponding field type
   * @throws IllegalArgumentException if the position is outside the board
   */
  public FieldType fieldAt(Position position) {
    requireInside(position);

    return FIELDS[position.row()][position.col()];
  }

  /**
   * Returns the player occupying the given position, if any.
   *
   * @param position the position to inspect
   * @return the occupying player or an empty Optional
   * @throws IllegalArgumentException if the position is outside the board
   */
  public Optional<Player> playerAt(Position position) {
    requireInside(position);

    return Optional.ofNullable(stones.get(position));
  }

  /**
   * Checks whether a stone can be placed at the given position.
   *
   * @param position the position to check
   * @return true if the position is inside the board,
   *         playable and unoccupied
   */
  public boolean canPlaceAt(Position position) {
    return contains(position)
        && fieldAt(position).isPlayable()
        && playerAt(position).isEmpty();
  }

  /**
   * Returns all orthogonal neighbours within the board boundaries.
   *
   * @param position the position whose neighbours are requested
   * @return a list of neighbouring positions
   * @throws IllegalArgumentException if the position is outside the board
   */
  public List<Position> neighbours(Position position) {
    requireInside(position);

    return position.neighbours().stream()
        .filter(this::contains)
        .toList();
  }

  /**
   * Returns a new board with an additional stone.
   * The original board remains unchanged.
   *
   * @param position the target position
   * @param player the player placing the stone
   * @return a new board containing the additional stone
   * @throws IllegalArgumentException if the placement is invalid
   * @throws NullPointerException if the player is null
   */
  public Board withStone(Position position, Player player) {
    Objects.requireNonNull(player, "Player must not be null");

    if (!canPlaceAt(position)) {
      throw new IllegalArgumentException(
          "Invalid placement at position: " + position
      );
    }

    Map<Position, Player> copy = new HashMap<>(stones);
    copy.put(position, player);

    return new Board(copy);
  }

  /**
   * Ensures that a position is within the board boundaries.
   *
   * @param position the position to validate
   * @throws IllegalArgumentException if the position is outside the board
   */
  private void requireInside(Position position) {
    if (!contains(position)) {
      throw new IllegalArgumentException(
          "Position outside the board: " + position
      );
    }
  }
}