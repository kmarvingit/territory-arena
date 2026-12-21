package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.LegalMoveGenerator;
import io.github.kmarvingit.engine.MoveValidator;
import io.github.kmarvingit.engine.RuleEngine;
import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.Position;
import io.github.kmarvingit.model.ScoreBreakdown;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoveEvaluatorTest {

  private MoveEvaluator moveEvaluator;
  private RuleEngine ruleEngine;
  private GameState gameState;

  @BeforeEach
  void setUp() {
    ruleEngine = new RuleEngine();
    moveEvaluator = new MoveEvaluator(ruleEngine);
    gameState = GameState.initial();
  }

  // Move generation

  @Test
  void shouldEvaluateAllLegalMovesOnInitialBoard() {
    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    // Assert
    assertThat(results).hasSize(24);
  }

  @Test
  void shouldEvaluateEveryLegalMoveExactlyOnce() {
    // Arrange
    List<Move> legalMoves = LegalMoveGenerator.generate(gameState);

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    // Assert
    assertThat(results)
        .extracting(EvaluatedMove::move)
        .containsExactlyInAnyOrderElementsOf(legalMoves)
        .doesNotHaveDuplicates();
  }

  @Test
  void shouldOnlyEvaluateValidMoves() {
    // Arrange
    GameState state = playMoves(6);

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    // Assert
    assertThat(results)
        .hasSize(18)
        .allSatisfy(result ->
            assertThat(MoveValidator.validate(state, result.move()))
                .isEmpty()
        );
  }

  @Test
  void shouldExcludeCastlePosition() {
    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    // Assert
    assertThat(results)
        .extracting(result -> result.move().position())
        .doesNotContain(Board.CASTLE_POSITION);
  }

  @Test
  void shouldExcludeOccupiedPositions() {
    // Arrange
    Position occupiedPosition = new Position(1, 1);

    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, occupiedPosition)
    );

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    // Assert
    assertThat(results).hasSize(23);

    assertThat(results)
        .extracting(result -> result.move().position())
        .doesNotContain(occupiedPosition);
  }

  @Test
  void shouldEvaluateMovesForActivePlayerOnly() {
    // Arrange
    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(0, 0))
    );

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    // Assert
    assertThat(results)
        .isNotEmpty()
        .allSatisfy(result ->
            assertThat(result.move().player()).isEqualTo(Player.ORANGE)
        );
  }

  // Score calculation

  @Test
  void shouldEvaluateNormalFieldCorrectly() {
    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    EvaluatedMove result = findMoveAt(results, new Position(0, 0));

    // Assert
    assertThat(result.scoreGain()).isEqualTo(1);
    assertThat(result.breakdown())
        .isEqualTo(new ScoreBreakdown(1, 0, 0));
  }

  @Test
  void shouldEvaluateStarFieldCorrectly() {
    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    EvaluatedMove result = findMoveAt(results, new Position(0, 2));

    // Assert
    assertThat(result.scoreGain()).isEqualTo(2);
    assertThat(result.breakdown())
        .isEqualTo(new ScoreBreakdown(1, 1, 0));
  }

  @Test
  void shouldEvaluateDiamondFieldCorrectly() {
    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    EvaluatedMove result = findMoveAt(results, new Position(1, 1));

    // Assert
    assertThat(result.scoreGain()).isEqualTo(3);
    assertThat(result.breakdown())
        .isEqualTo(new ScoreBreakdown(1, 2, 0));
  }

  @Test
  void shouldIncludeFriendlyNeighboursInScoreGain() {
    // Arrange
    GameState state = createStateWithTwoFriendlyNeighbours();

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    EvaluatedMove result = findMoveAt(results, new Position(1, 1));

    // Assert
    assertThat(result.breakdown().placementPoints()).isEqualTo(1);
    assertThat(result.breakdown().fieldBonus()).isEqualTo(2);
    assertThat(result.breakdown().adjacencyBonus()).isEqualTo(2);
    assertThat(result.scoreGain()).isEqualTo(5);
  }

  @Test
  void shouldIgnoreOpponentNeighbours() {
    // Arrange
    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(0, 1))
    );

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    EvaluatedMove result = findMoveAt(results, new Position(1, 1));

    // Assert
    assertThat(result.move().player()).isEqualTo(Player.ORANGE);
    assertThat(result.breakdown().adjacencyBonus()).isZero();
    assertThat(result.scoreGain()).isEqualTo(3);
  }

  @Test
  void shouldCalculateScoreGainInsteadOfTotalPlayerScore() {
    // Arrange
    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(1, 1))
    );

    state = ruleEngine.apply(
        state,
        new Move(Player.ORANGE, new Position(4, 4))
    );

    // Blue already has 3 points.
    assertThat(state.blue().score()).isEqualTo(3);

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    EvaluatedMove result = findMoveAt(results, new Position(0, 0));

    // Assert
    // The existing blue stone is diagonal and grants no bonus.
    // Blue would have 4 points in total, but only gains 1 point.
    assertThat(result.scoreGain()).isEqualTo(1);
  }

  @Test
  void shouldCalculateScoreGainForOrangePlayer() {
    // Arrange
    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(0, 0))
    );

    state = ruleEngine.apply(
        state,
        new Move(Player.ORANGE, new Position(1, 1))
    );

    state = ruleEngine.apply(
        state,
        new Move(Player.BLUE, new Position(4, 4))
    );

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    EvaluatedMove result = findMoveAt(results, new Position(1, 2));

    // Assert
    assertThat(result.move().player()).isEqualTo(Player.ORANGE);
    assertThat(result.breakdown().adjacencyBonus()).isEqualTo(1);
    assertThat(result.scoreGain()).isEqualTo(2);
  }

  @Test
  void shouldMatchRegularScoreBreakdownDuringNormalTurns() {
    // Arrange
    GameState state = playMoves(8);

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    // Assert
    assertThat(results)
        .isNotEmpty()
        .allSatisfy(result ->
            assertThat(result.scoreGain())
                .isEqualTo(result.breakdown().total())
        );
  }

  // Ranking and tie-breaking

  @Test
  void shouldRankMovesByDescendingScoreGain() {
    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    // Assert
    for (int i = 1; i < results.size(); i++) {
      assertThat(results.get(i - 1).scoreGain())
          .isGreaterThanOrEqualTo(results.get(i).scoreGain());
    }
  }

  @Test
  void shouldRankDiamondFieldsFirstOnInitialBoard() {
    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    // Assert
    assertThat(results.subList(0, 4))
        .extracting(result -> result.move().position())
        .containsExactly(
            new Position(1, 1),
            new Position(1, 3),
            new Position(3, 1),
            new Position(3, 3)
        );

    assertThat(results.subList(0, 4))
        .extracting(EvaluatedMove::scoreGain)
        .containsOnly(3);
  }

  @Test
  void shouldRankStarFieldsAfterDiamondFields() {
    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    // Assert
    assertThat(results.subList(4, 8))
        .extracting(result -> result.move().position())
        .containsExactly(
            new Position(0, 2),
            new Position(2, 0),
            new Position(2, 4),
            new Position(4, 2)
        );

    assertThat(results.subList(4, 8))
        .extracting(EvaluatedMove::scoreGain)
        .containsOnly(2);
  }

  @Test
  void shouldBreakTiesByAscendingRow() {
    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    // Assert
    assertThat(results.get(1).move().position())
        .isEqualTo(new Position(1, 3));

    assertThat(results.get(2).move().position())
        .isEqualTo(new Position(3, 1));

    assertThat(results.get(1).scoreGain())
        .isEqualTo(results.get(2).scoreGain());
  }

  @Test
  void shouldBreakTiesByAscendingColumnWithinSameRow() {
    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    // Assert
    assertThat(results.get(0).move().position())
        .isEqualTo(new Position(1, 1));

    assertThat(results.get(1).move().position())
        .isEqualTo(new Position(1, 3));

    assertThat(results.get(0).scoreGain())
        .isEqualTo(results.get(1).scoreGain());
  }

  @Test
  void shouldRankMoveWithHighestImmediateGainFirst() {
    // Arrange
    GameState state = createStateWithTwoFriendlyNeighbours();

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    // Assert
    EvaluatedMove bestMove = results.getFirst();

    assertThat(bestMove.move().position())
        .isEqualTo(new Position(1, 1));

    assertThat(bestMove.scoreGain()).isEqualTo(5);
    assertThat(bestMove.breakdown())
        .isEqualTo(new ScoreBreakdown(1, 2, 2));
  }

  // Endgame evaluation

  @Test
  void shouldReturnEmptyListWhenGameIsFinished() {
    // Arrange
    GameState state = playMoves(24);

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    // Assert
    assertThat(state.isFinished()).isTrue();
    assertThat(results).isEmpty();
  }

  @Test
  void shouldEvaluateExactlyOneMoveBeforeGameEnds() {
    // Arrange
    GameState state = playMoves(23);

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    // Assert
    assertThat(results).hasSize(1);
    assertThat(results.getFirst().move().player())
        .isEqualTo(Player.ORANGE);
    assertThat(results.getFirst().move().position())
        .isEqualTo(new Position(4, 4));
  }

  @Test
  void shouldIncludeCastleBonusWhenActivePlayerWinsCastle() {
    // Arrange
    GameState state = createStateBeforeLastMove(
        "BOOOO",
        "OOOOO",
        "BO#OB",
        "BB.BB",
        "BBBBB"
    );

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    // Assert
    assertThat(results).hasSize(1);

    EvaluatedMove result = results.getFirst();

    assertThat(result.move().player()).isEqualTo(Player.ORANGE);
    assertThat(result.move().position()).isEqualTo(new Position(3, 2));

    // Orange gains 1 placement point and 3 castle points.
    assertThat(result.breakdown().total()).isEqualTo(1);
    assertThat(result.scoreGain()).isEqualTo(4);
  }

  @Test
  void shouldNotIncludeCastleBonusAwardedToOpponent() {
    // Arrange
    GameState state = createStateBeforeLastMove(
        "BBBBB",
        "BBBBB",
        "OB#BO",
        "OO.OO",
        "OOOOO"
    );

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    // Assert
    assertThat(results).hasSize(1);

    EvaluatedMove result = results.getFirst();

    // Orange gains 1 placement point and 3 adjacency points.
    // Blue receives the castle bonus, not Orange.
    assertThat(result.breakdown().total()).isEqualTo(4);
    assertThat(result.scoreGain()).isEqualTo(4);
  }

  @Test
  void shouldNotIncludeCastleBonusWhenOwnershipIsTied() {
    // Arrange
    GameState state = createStateBeforeLastMove(
        "BBBBB",
        "BBBBB",
        "BB#OO",
        "OO.OO",
        "OOOOO"
    );

    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(state);

    // Assert
    assertThat(results).hasSize(1);

    EvaluatedMove result = results.getFirst();

    // Both players control two castle neighbours after the last move.
    assertThat(result.breakdown().total()).isEqualTo(4);
    assertThat(result.scoreGain()).isEqualTo(4);
  }

  // Determinism and immutability

  @Test
  void shouldReturnIdenticalEvaluationsForIdenticalInputs() {
    // Arrange
    GameState state = playMoves(6);

    // Act
    List<EvaluatedMove> first = moveEvaluator.evaluate(state);
    List<EvaluatedMove> second = moveEvaluator.evaluate(state);

    // Assert
    assertThat(first).containsExactlyElementsOf(second);
  }

  @Test
  void shouldNotModifyOriginalGameState() {
    // Arrange
    Position position = new Position(1, 1);

    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, position)
    );

    // Act
    moveEvaluator.evaluate(state);

    // Assert
    assertThat(state.activePlayer()).isEqualTo(Player.ORANGE);
    assertThat(state.moveNumber()).isEqualTo(1);
    assertThat(state.blue().score()).isEqualTo(3);
    assertThat(state.orange().score()).isZero();
    assertThat(state.blue().remainingStones()).isEqualTo(11);
    assertThat(state.orange().remainingStones()).isEqualTo(12);
    assertThat(state.board().playerAt(position)).contains(Player.BLUE);
    assertThat(LegalMoveGenerator.generate(state)).hasSize(23);
  }

  @Test
  void shouldSimulateMovesIndependently() {
    // Act
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    // Assert
    // No simulation may affect another simulation.
    // Every move starts from the same empty board.
    assertThat(results)
        .hasSize(24)
        .allSatisfy(result ->
            assertThat(result.breakdown().adjacencyBonus()).isZero()
        );

    assertThat(gameState.moveNumber()).isZero();
    assertThat(gameState.blue().score()).isZero();
    assertThat(gameState.orange().score()).isZero();
  }

  @Test
  void shouldReturnUnmodifiableResultList() {
    // Arrange
    List<EvaluatedMove> results = moveEvaluator.evaluate(gameState);

    // Act & Assert
    assertThatThrownBy(results::clear)
        .isInstanceOf(UnsupportedOperationException.class);
  }

  // Null validation

  @Test
  void shouldRejectNullRuleEngine() {
    // Act & Assert
    assertThatThrownBy(() -> new MoveEvaluator(null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullGameState() {
    // Act & Assert
    assertThatThrownBy(() -> moveEvaluator.evaluate(null))
        .isInstanceOf(NullPointerException.class);
  }

  // Test helpers

  /**
   * Finds the evaluated move targeting the given position.
   */
  private EvaluatedMove findMoveAt(
      List<EvaluatedMove> results,
      Position position
  ) {
    return results.stream()
        .filter(result -> result.move().position().equals(position))
        .findFirst()
        .orElseThrow(() ->
            new AssertionError("No evaluated move found at " + position)
        );
  }

  /**
   * Creates a state in which Blue can place a stone on the diamond
   * at (1, 1) next to two friendly stones.
   */
  private GameState createStateWithTwoFriendlyNeighbours() {
    GameState state = GameState.initial();

    state = ruleEngine.apply(
        state,
        new Move(Player.BLUE, new Position(0, 1))
    );

    state = ruleEngine.apply(
        state,
        new Move(Player.ORANGE, new Position(4, 4))
    );

    state = ruleEngine.apply(
        state,
        new Move(Player.BLUE, new Position(1, 0))
    );

    state = ruleEngine.apply(
        state,
        new Move(Player.ORANGE, new Position(4, 3))
    );

    return state;
  }

  /**
   * Executes the specified number of moves in row-major order,
   * skipping the castle position.
   */
  private GameState playMoves(int numberOfMoves) {
    GameState state = GameState.initial();

    for (int row = 0; row < Board.SIZE; row++) {
      for (int col = 0; col < Board.SIZE; col++) {
        if (state.moveNumber() == numberOfMoves) {
          return state;
        }

        Position position = new Position(row, col);

        if (position.equals(Board.CASTLE_POSITION)) {
          continue;
        }

        state = ruleEngine.apply(
            state,
            new Move(state.activePlayer(), position)
        );
      }
    }

    return state;
  }

  /**
   * Creates a valid game state immediately before the final move.
   * B represents Blue, O represents Orange, # represents the castle
   * and . represents the remaining free position.
   */
  private GameState createStateBeforeLastMove(String... layout) {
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
          case '.' -> {
            // Leave this position available for the final move.
          }
          default -> throw new IllegalArgumentException(
              "Invalid layout character"
          );
        }
      }
    }

    assertThat(bluePositions).hasSize(12);
    assertThat(orangePositions).hasSize(11);

    GameState state = GameState.initial();

    for (int i = 0; i < orangePositions.size(); i++) {
      state = ruleEngine.apply(
          state,
          new Move(Player.BLUE, bluePositions.get(i))
      );

      state = ruleEngine.apply(
          state,
          new Move(Player.ORANGE, orangePositions.get(i))
      );
    }

    state = ruleEngine.apply(
        state,
        new Move(Player.BLUE, bluePositions.getLast())
    );

    assertThat(state.moveNumber()).isEqualTo(23);
    assertThat(state.activePlayer()).isEqualTo(Player.ORANGE);
    assertThat(state.isFinished()).isFalse();

    return state;
  }
}
