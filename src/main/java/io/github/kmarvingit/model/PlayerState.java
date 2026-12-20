package io.github.kmarvingit.model;

import java.util.Objects;

/**
 * Represents the immutable state of a single player.
 *
 * @param player the player this state belongs to
 * @param score the player's current score
 * @param remainingStones the number of stones available for placement
 */
public record PlayerState(
    Player player,
    int score,
    int remainingStones
) {

  public static final int INITIAL_STONES = 12;

  public PlayerState {
    Objects.requireNonNull(player, "Player must not be null");

    if (score < 0) {
      throw new IllegalArgumentException("Score must not be negative");
    }

    if (remainingStones < 0 || remainingStones > INITIAL_STONES) {
      throw new IllegalArgumentException(
          "Remaining stones must be between 0 and " + INITIAL_STONES
      );
    }
  }

  /**
   * Creates the initial player state with zero points and all stones available.
   */
  public static PlayerState initial(Player player) {
    return new PlayerState(player, 0, INITIAL_STONES);
  }

  /**
   * Returns a new player state with the given points added.
   *
   * @throws IllegalArgumentException if the given points are negative
   */
  public PlayerState addPoints(int points) {
    if (points < 0) {
      throw new IllegalArgumentException("Points must not be negative");
    }

    return new PlayerState(player, score + points, remainingStones);
  }

  /**
   * Returns a new player state with one fewer stone.
   *
   * @throws IllegalStateException if no stones are left
   */
  public PlayerState useStone() {
    if (!hasStonesLeft()) {
      throw new IllegalStateException("No stones left");
    }

    return new PlayerState(player, score, remainingStones - 1);
  }

  /**
   * Checks whether the player has any stones left to place.
   */
  public boolean hasStonesLeft() {
    return remainingStones > 0;
  }
}
