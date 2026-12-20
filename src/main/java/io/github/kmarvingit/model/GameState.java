package io.github.kmarvingit.model;

import java.util.Objects;

/**
 * Represents an immutable snapshot of the entire game.
 */
public record GameState(
    Board board,
    PlayerState blue,
    PlayerState orange,
    Player activePlayer,
    int moveNumber
) {

  public GameState {
    Objects.requireNonNull(board, "Board must not be null");
    Objects.requireNonNull(blue, "Blue player state must not be null");
    Objects.requireNonNull(orange, "Orange player state must not be null");
    Objects.requireNonNull(activePlayer, "Active player must not be null");

    if (blue.player() != Player.BLUE || orange.player() != Player.ORANGE) {
      throw new IllegalArgumentException("Invalid player assignment");
    }

    if (moveNumber < 0 || moveNumber > PlayerState.INITIAL_STONES * 2) {
      throw new IllegalArgumentException("Invalid move number");
    }
  }

  /**
   * Creates the initial game state.
   */
  public static GameState initial() {
    PlayerState initialBluePlayerState = PlayerState.initial(Player.BLUE);
    PlayerState initialOrangePlayerState = PlayerState.initial(Player.ORANGE);

    return new GameState(new Board(), initialBluePlayerState, initialOrangePlayerState, initialBluePlayerState.player(), 0);
  }

  /**
   * Returns the state of the given player.
   */
  public PlayerState playerState(Player player) {
    Objects.requireNonNull(player, "Player must not be null");

    if(blue.player().equals(player)){
      return blue;
    }
    return orange;
  }

  /**
   * Returns the state of the active player.
   */
  public PlayerState activePlayerState() {
    return playerState(activePlayer);
  }

  /**
   * Checks whether both players have used all their stones.
   */
  public boolean isFinished() {
    return !blue.hasStonesLeft() && !orange.hasStonesLeft();
  }
}
