package io.github.kmarvingit.engine;

import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Position;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


/**
 * Generates legal moves for a given game state.
 */
public final class LegalMoveGenerator {

  private LegalMoveGenerator() {
  }

  /**
   * Generates all legal moves for the active player without modifying
   * the current game state.
   *
   * @param state the current game state
   * @return an unmodifiable list of legal moves ordered by row and column
   * @throws NullPointerException if the game state is null
   */
  public static List<Move> generate(GameState state) {
    Objects.requireNonNull(state, "Game state must not be null.");

    List<Move> legalMoveList = new ArrayList<>();
    for(int i = 0; i < Board.SIZE; i++){
      for(int k = 0; k < Board.SIZE; k++){
        Position newPosition = new Position(i, k);
        Move move = new Move(state.activePlayer(), newPosition);

        if(MoveValidator.validate(state, move).isPresent()) continue;
        legalMoveList.add(move);
      }
    }

    return List.copyOf(legalMoveList);
  }
}
