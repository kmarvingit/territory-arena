package io.github.kmarvingit.engine;

import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RuleEngineTest {

  private RuleEngine ruleEngine;
  private GameState gameState;

  @BeforeEach
  void setUp() {
    ruleEngine = new RuleEngine();
    gameState = GameState.initial();
  }

  // Move execution

  @Test
  void shouldPlaceStoneOnBoard() {
    // Arrange
    Position position = new Position(0, 0);
    Move move = new Move(Player.BLUE, position);

    // Act
    GameState result = ruleEngine.apply(gameState, move);

    // Assert
    assertThat(result.board().playerAt(position)).contains(Player.BLUE);
  }

  @Test
  void shouldConsumeExactlyOneStone() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act
    GameState result = ruleEngine.apply(gameState, move);

    // Assert
    assertThat(result.blue().remainingStones()).isEqualTo(11);
    assertThat(result.orange().remainingStones()).isEqualTo(12);
  }

  @Test
  void shouldSwitchActivePlayerAfterMove() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act
    GameState result = ruleEngine.apply(gameState, move);

    // Assert
    assertThat(result.activePlayer()).isEqualTo(Player.ORANGE);
  }

  @Test
  void shouldSwitchBackToBlueAfterOrangeMove() {
    // Arrange
    GameState afterBlueMove = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(0, 0))
    );

    Move move = new Move(Player.ORANGE, new Position(4, 4));

    // Act
    GameState result = ruleEngine.apply(afterBlueMove, move);

    // Assert
    assertThat(result.activePlayer()).isEqualTo(Player.BLUE);
    assertThat(result.blue().remainingStones()).isEqualTo(11);
    assertThat(result.orange().remainingStones()).isEqualTo(11);
  }

  @Test
  void shouldIncrementMoveNumberAfterEachMove() {
    // Act
    GameState first = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(0, 0))
    );

    GameState second = ruleEngine.apply(
        first,
        new Move(Player.ORANGE, new Position(4, 4))
    );

    // Assert
    assertThat(gameState.moveNumber()).isZero();
    assertThat(first.moveNumber()).isEqualTo(1);
    assertThat(second.moveNumber()).isEqualTo(2);
  }

  // Scoring

  @Test
  void shouldAwardPlacementPointsOnNormalField() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act
    GameState result = ruleEngine.apply(gameState, move);

    // Assert
    assertThat(result.blue().score()).isEqualTo(1);
    assertThat(result.orange().score()).isZero();
  }

  @Test
  void shouldAwardStarBonus() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 2));

    // Act
    GameState result = ruleEngine.apply(gameState, move);

    // Assert
    assertThat(result.blue().score()).isEqualTo(2);
  }

  @Test
  void shouldAwardDiamondBonus() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(1, 1));

    // Act
    GameState result = ruleEngine.apply(gameState, move);

    // Assert
    assertThat(result.blue().score()).isEqualTo(3);
  }

  @Test
  void shouldAccumulatePointsAcrossMultipleTurns() {
    // Arrange
    GameState first = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(0, 0))
    );

    GameState second = ruleEngine.apply(
        first,
        new Move(Player.ORANGE, new Position(4, 4))
    );

    Move move = new Move(Player.BLUE, new Position(1, 1));

    // Act
    GameState result = ruleEngine.apply(second, move);

    // Assert
    assertThat(result.blue().score()).isEqualTo(4);
    assertThat(result.orange().score()).isEqualTo(1);
    assertThat(result.blue().remainingStones()).isEqualTo(10);
  }

  @Test
  void shouldAwardAdjacencyBonusForFriendlyStone() {
    // Arrange
    GameState first = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(0, 0))
    );

    GameState second = ruleEngine.apply(
        first,
        new Move(Player.ORANGE, new Position(4, 4))
    );

    Move move = new Move(Player.BLUE, new Position(0, 1));

    // Act
    GameState result = ruleEngine.apply(second, move);

    // Assert
    // First blue move: 1 placement point.
    // Second blue move: 1 placement point + 1 adjacency point.
    assertThat(result.blue().score()).isEqualTo(3);
    assertThat(result.orange().score()).isEqualTo(1);
  }

  @Test
  void shouldNotAwardAdjacencyBonusForOpponentStone() {
    // Arrange
    GameState first = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(0, 0))
    );

    Move move = new Move(Player.ORANGE, new Position(0, 1));

    // Act
    GameState result = ruleEngine.apply(first, move);

    // Assert
    assertThat(result.blue().score()).isEqualTo(1);
    assertThat(result.orange().score()).isEqualTo(1);
  }

  @Test
  void shouldNotAwardCastleBonusBeforeGameEnds() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(1, 2));

    // Act
    GameState result = ruleEngine.apply(gameState, move);

    // Assert
    assertThat(CastleScorer.determineOwner(result.board()))
        .contains(Player.BLUE);
    assertThat(result.blue().score()).isEqualTo(1);
    assertThat(result.isFinished()).isFalse();
  }

  // Invalid moves

  @Test
  void shouldRejectMoveWhenNotPlayersTurn() {
    // Arrange
    Move move = new Move(Player.ORANGE, new Position(0, 0));

    // Act & Assert
    assertThatThrownBy(() -> ruleEngine.apply(gameState, move))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("NOT_YOUR_TURN");
  }

  @Test
  void shouldRejectMoveOnOccupiedField() {
    // Arrange
    Position position = new Position(0, 0);

    GameState first = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, position)
    );

    Move move = new Move(Player.ORANGE, position);

    // Act & Assert
    assertThatThrownBy(() -> ruleEngine.apply(first, move))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("FIELD_OCCUPIED");
  }

  @Test
  void shouldRejectMoveOnCastle() {
    // Arrange
    Move move = new Move(Player.BLUE, Board.CASTLE_POSITION);

    // Act & Assert
    assertThatThrownBy(() -> ruleEngine.apply(gameState, move))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("FIELD_NOT_PLAYABLE");
  }

  @Test
  void shouldRejectMoveOutsideBoard() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(-1, 0));

    // Act & Assert
    assertThatThrownBy(() -> ruleEngine.apply(gameState, move))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("OUTSIDE_BOARD");
  }

  @Test
  void shouldRejectMoveAfterGameHasFinished() {
    // Arrange
    GameState finishedState = playCompleteGame(
        "BBBBB",
        "BBBBB",
        "BB#OO",
        "OOOOO",
        "OOOOO"
    );

    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act & Assert
    assertThatThrownBy(() -> ruleEngine.apply(finishedState, move))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("GAME_FINISHED");
  }

  // Null validation

  @Test
  void shouldRejectNullGameState() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act & Assert
    assertThatThrownBy(() -> ruleEngine.apply(null, move))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullMove() {
    // Act & Assert
    assertThatThrownBy(() -> ruleEngine.apply(gameState, null))
        .isInstanceOf(NullPointerException.class);
  }

  // Immutability

  @Test
  void shouldNotModifyOriginalGameState() {
    // Arrange
    Position position = new Position(1, 1);
    Move move = new Move(Player.BLUE, position);

    // Act
    GameState result = ruleEngine.apply(gameState, move);

    // Assert
    assertThat(result).isNotSameAs(gameState);
    assertThat(result.board()).isNotSameAs(gameState.board());

    assertThat(gameState.board().playerAt(position)).isEmpty();
    assertThat(gameState.activePlayer()).isEqualTo(Player.BLUE);
    assertThat(gameState.blue().score()).isZero();
    assertThat(gameState.orange().score()).isZero();
    assertThat(gameState.blue().remainingStones()).isEqualTo(12);
    assertThat(gameState.orange().remainingStones()).isEqualTo(12);
    assertThat(gameState.moveNumber()).isZero();
  }

  @Test
  void shouldAllowIndependentMoveSimulations() {
    // Arrange
    Move moveA = new Move(Player.BLUE, new Position(0, 0));
    Move moveB = new Move(Player.BLUE, new Position(1, 1));

    // Act
    GameState simulationA = ruleEngine.apply(gameState, moveA);
    GameState simulationB = ruleEngine.apply(gameState, moveB);

    // Assert
    assertThat(simulationA.blue().score()).isEqualTo(1);
    assertThat(simulationB.blue().score()).isEqualTo(3);

    assertThat(simulationA.board().playerAt(moveA.position()))
        .contains(Player.BLUE);
    assertThat(simulationA.board().playerAt(moveB.position()))
        .isEmpty();

    assertThat(simulationB.board().playerAt(moveB.position()))
        .contains(Player.BLUE);
    assertThat(simulationB.board().playerAt(moveA.position()))
        .isEmpty();

    assertThat(gameState.blue().score()).isZero();
    assertThat(gameState.moveNumber()).isZero();
  }

  // Determinism

  @Test
  void shouldProduceIdenticalResultsForIdenticalInputs() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(1, 1));

    // Act
    GameState first = ruleEngine.apply(gameState, move);
    GameState second = ruleEngine.apply(gameState, move);

    // Assert
    assertThat(first.blue()).isEqualTo(second.blue());
    assertThat(first.orange()).isEqualTo(second.orange());
    assertThat(first.activePlayer()).isEqualTo(second.activePlayer());
    assertThat(first.moveNumber()).isEqualTo(second.moveNumber());

    for (int row = 0; row < Board.SIZE; row++) {
      for (int col = 0; col < Board.SIZE; col++) {
        Position position = new Position(row, col);

        assertThat(first.board().playerAt(position))
            .isEqualTo(second.board().playerAt(position));
      }
    }
  }

  // Complete game and final scoring

  @Test
  void shouldFinishGameAfterExactlyTwentyFourMoves() {
    // Arrange & Act
    GameState state = GameState.initial();

    for (int row = 0; row < Board.SIZE; row++) {
      for (int col = 0; col < Board.SIZE; col++) {
        Position position = new Position(row, col);

        if (position.equals(Board.CASTLE_POSITION)) {
          continue;
        }

        assertThat(state.isFinished()).isFalse();

        Move move = new Move(state.activePlayer(), position);
        state = ruleEngine.apply(state, move);
      }
    }

    // Assert
    assertThat(state.isFinished()).isTrue();
    assertThat(state.moveNumber()).isEqualTo(24);
    assertThat(state.blue().remainingStones()).isZero();
    assertThat(state.orange().remainingStones()).isZero();
    assertThat(state.board().playerAt(Board.CASTLE_POSITION)).isEmpty();
  }

  @Test
  void shouldAwardCastleBonusToBlueAtGameEnd() {
    // Arrange & Act
    GameState result = playCompleteGame(
        "BBBBB",
        "BBBBB",
        "OB#BO",
        "OOOOO",
        "OOOOO"
    );

    // Assert
    assertThat(result.isFinished()).isTrue();
    assertThat(result.moveNumber()).isEqualTo(24);
    assertThat(CastleScorer.determineOwner(result.board()))
        .contains(Player.BLUE);

    // Blue: 12 placements + 5 field bonuses + 15 adjacencies + 3 castle points.
    // Orange: 12 placements + 7 field bonuses + 15 adjacencies.
    assertThat(result.blue().score()).isEqualTo(35);
    assertThat(result.orange().score()).isEqualTo(34);
  }

  @Test
  void shouldAwardCastleBonusToOrangeAtGameEnd() {
    // Arrange & Act
    GameState result = playCompleteGame(
        "OOOOO",
        "OOOOO",
        "BO#OB",
        "BBBBB",
        "BBBBB"
    );

    // Assert
    assertThat(result.isFinished()).isTrue();
    assertThat(result.moveNumber()).isEqualTo(24);
    assertThat(CastleScorer.determineOwner(result.board()))
        .contains(Player.ORANGE);

    // Blue: 12 placements + 7 field bonuses + 15 adjacencies.
    // Orange: 12 placements + 5 field bonuses + 15 adjacencies + 3 castle points.
    assertThat(result.blue().score()).isEqualTo(34);
    assertThat(result.orange().score()).isEqualTo(35);
  }

  @Test
  void shouldNotAwardCastleBonusWhenOwnershipIsTied() {
    // Arrange & Act
    GameState result = playCompleteGame(
        "BBBBB",
        "BBBBB",
        "BB#OO",
        "OOOOO",
        "OOOOO"
    );

    // Assert
    assertThat(result.isFinished()).isTrue();
    assertThat(result.moveNumber()).isEqualTo(24);
    assertThat(CastleScorer.determineOwner(result.board())).isEmpty();

    // Both players earn 12 placement points, 6 field bonus points
    // and 16 adjacency points. No castle bonus applies.
    assertThat(result.blue().score()).isEqualTo(34);
    assertThat(result.orange().score()).isEqualTo(34);
  }

  // Test helpers

  /**
   * Plays a complete game using the specified target layout.
   * B represents Blue, O represents Orange and # represents the castle.
   * All moves are executed through the rule engine.
   */
  private GameState playCompleteGame(String... layout) {
    List<Position> bluePositions = new ArrayList<>();
    List<Position> orangePositions = new ArrayList<>();

    for (int row = 0; row < Board.SIZE; row++) {
      for (int col = 0; col < Board.SIZE; col++) {
        Position position = new Position(row, col);

        switch (layout[row].charAt(col)) {
          case 'B' -> bluePositions.add(position);
          case 'O' -> orangePositions.add(position);
          case '#' -> assertThat(position)
              .isEqualTo(Board.CASTLE_POSITION);
          default -> throw new IllegalArgumentException(
              "Invalid layout character"
          );
        }
      }
    }

    assertThat(bluePositions).hasSize(12);
    assertThat(orangePositions).hasSize(12);

    GameState state = GameState.initial();

    for (int i = 0; i < bluePositions.size(); i++) {
      state = ruleEngine.apply(
          state,
          new Move(Player.BLUE, bluePositions.get(i))
      );

      state = ruleEngine.apply(
          state,
          new Move(Player.ORANGE, orangePositions.get(i))
      );
    }

    return state;
  }
}
