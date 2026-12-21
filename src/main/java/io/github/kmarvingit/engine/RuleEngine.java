package io.github.kmarvingit.engine;

import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.PlayerState;
import io.github.kmarvingit.model.ScoreBreakdown;

import java.util.Optional;

public class RuleEngine {


  public GameState apply(GameState previousGameState, Move move) {
    Optional<MoveError> validationError = MoveValidator.validate(previousGameState, move);
    validationError.ifPresent(error -> {
      throw new IllegalArgumentException("Invalid move: " + error);
    });

    ScoreBreakdown scoreBreakdown = MoveScorer.score(previousGameState.board(), move);

    GameState nextState = processMove(previousGameState, move, scoreBreakdown);
    if (!nextState.isFinished()) return nextState;

    return applyCastleBonus(nextState);

  }

  private GameState applyCastleBonus(GameState gameState) {
    Optional<Player> castleOwner = CastleScorer.determineOwner(gameState.board());
    if (castleOwner.isEmpty()) return gameState;
    if (castleOwner.get() == Player.BLUE)
      return new GameState(gameState.board(), gameState.blue().addPoints(CastleScorer.CASTLE_BONUS), gameState.orange(), gameState.activePlayer(), gameState.moveNumber());

    return new GameState(gameState.board(), gameState.blue(), gameState.orange().addPoints(CastleScorer.CASTLE_BONUS), gameState.activePlayer(), gameState.moveNumber());
  }


  private GameState processMove(GameState gameState, Move move, ScoreBreakdown scoreBreakdown) {
    PlayerState updatedPlayer = gameState.playerState(move.player())
        .useStone()
        .addPoints(scoreBreakdown.total());
    Board updatedBoard = gameState.board().withStone(move.position(), updatedPlayer.player());
    if (updatedPlayer.player() == Player.BLUE) {
      return new GameState(updatedBoard, updatedPlayer, gameState.orange(), Player.ORANGE, gameState.moveNumber() + 1);
    }
    return new GameState(updatedBoard, gameState.blue(), updatedPlayer, Player.BLUE, gameState.moveNumber() + 1);


  }
}
