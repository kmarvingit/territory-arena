package io.github.kmarvingit.engine;

import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LegalMoveGeneratorTest {

  private GameState gameState;
  private RuleEngine ruleEngine;

  @BeforeEach
  void setUp() {
    gameState = GameState.initial();
    ruleEngine = new RuleEngine();
  }

  // Initial move generation

  @Test
  void shouldGenerateAllLegalMovesOnInitialBoard() {
    // Act
    List<Move> moves = LegalMoveGenerator.generate(gameState);

    // Assert
    assertThat(moves).hasSize(24);
  }

  @Test
  void shouldExcludeCastlePosition() {
    // Act
    List<Move> moves = LegalMoveGenerator.generate(gameState);

    // Assert
    assertThat(moves)
        .extracting(Move::position)
        .doesNotContain(Board.CASTLE_POSITION);
  }

  @Test
  void shouldIncludeAllPlayableFieldTypes() {
    // Act
    List<Move> moves = LegalMoveGenerator.generate(gameState);

    // Assert
    assertThat(moves)
        .extracting(Move::position)
        .contains(
            new Position(0, 0), // Normal
            new Position(0, 2), // Star
            new Position(1, 1)  // Diamond
        );
  }

  @Test
  void shouldOnlyGeneratePositionsWithinBoardBoundaries() {
    // Act
    List<Move> moves = LegalMoveGenerator.generate(gameState);

    // Assert
    assertThat(moves).allSatisfy(move ->
        assertThat(gameState.board().contains(move.position())).isTrue()
    );
  }

  // Player-specific move generation

  @Test
  void shouldGenerateMovesForBlueInitially() {
    // Act
    List<Move> moves = LegalMoveGenerator.generate(gameState);

    // Assert
    assertThat(moves)
        .isNotEmpty()
        .allSatisfy(move ->
            assertThat(move.player()).isEqualTo(Player.BLUE)
        );
  }

  @Test
  void shouldGenerateMovesForOrangeAfterBlueMove() {
    // Arrange
    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(0, 0))
    );

    // Act
    List<Move> moves = LegalMoveGenerator.generate(state);

    // Assert
    assertThat(moves)
        .hasSize(23)
        .allSatisfy(move ->
            assertThat(move.player()).isEqualTo(Player.ORANGE)
        );
  }

  // Occupied positions

  @Test
  void shouldExcludeOccupiedPosition() {
    // Arrange
    Position occupiedPosition = new Position(1, 1);

    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, occupiedPosition)
    );

    // Act
    List<Move> moves = LegalMoveGenerator.generate(state);

    // Assert
    assertThat(moves).hasSize(23);
    assertThat(moves)
        .extracting(Move::position)
        .doesNotContain(occupiedPosition);
  }

  @Test
  void shouldExcludePositionsOccupiedByBothPlayers() {
    // Arrange
    Position bluePosition = new Position(0, 0);
    Position orangePosition = new Position(4, 4);

    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, bluePosition)
    );

    state = ruleEngine.apply(
        state,
        new Move(Player.ORANGE, orangePosition)
    );

    // Act
    List<Move> moves = LegalMoveGenerator.generate(state);

    // Assert
    assertThat(moves).hasSize(22);
    assertThat(moves)
        .extracting(Move::position)
        .doesNotContain(bluePosition, orangePosition);
  }

  @Test
  void shouldReduceNumberOfLegalMovesAfterEachTurn() {
    // Arrange
    GameState state = gameState;

    // Act & Assert
    for (int turn = 0; turn < 24; turn++) {
      List<Move> moves = LegalMoveGenerator.generate(state);

      assertThat(moves)
          .as("Legal moves after %d turns", turn)
          .hasSize(24 - turn);

      state = ruleEngine.apply(state, moves.getFirst());
    }

    assertThat(LegalMoveGenerator.generate(state)).isEmpty();
  }

  // Game completion

  @Test
  void shouldReturnExactlyOneMoveBeforeGameEnds() {
    // Arrange
    GameState state = playMoves(23);

    // Act
    List<Move> moves = LegalMoveGenerator.generate(state);

    // Assert
    assertThat(state.isFinished()).isFalse();
    assertThat(moves).hasSize(1);
    assertThat(moves.getFirst().player()).isEqualTo(Player.ORANGE);
    assertThat(moves.getFirst().position()).isEqualTo(new Position(4, 4));
  }

  @Test
  void shouldReturnEmptyListWhenGameIsFinished() {
    // Arrange
    GameState state = playMoves(24);

    // Act
    List<Move> moves = LegalMoveGenerator.generate(state);

    // Assert
    assertThat(state.isFinished()).isTrue();
    assertThat(moves).isEmpty();
  }

  // Validation

  @Test
  void shouldOnlyGenerateValidMoves() {
    // Arrange
    GameState state = playMoves(8);

    // Act
    List<Move> moves = LegalMoveGenerator.generate(state);

    // Assert
    assertThat(moves)
        .hasSize(16)
        .allSatisfy(move ->
            assertThat(MoveValidator.validate(state, move)).isEmpty()
        );
  }

  @Test
  void shouldRejectNullGameState() {
    // Act & Assert
    assertThatThrownBy(() -> LegalMoveGenerator.generate(null))
        .isInstanceOf(NullPointerException.class);
  }

  // Determinism and ordering

  @Test
  void shouldReturnMovesOrderedByRowAndColumn() {
    // Arrange
    Comparator<Move> comparator = Comparator
        .comparingInt((Move move) -> move.position().row())
        .thenComparingInt(move -> move.position().col());

    // Act
    List<Move> moves = LegalMoveGenerator.generate(gameState);

    // Assert
    assertThat(moves).isSortedAccordingTo(comparator);
    assertThat(moves.getFirst().position())
        .isEqualTo(new Position(0, 0));
    assertThat(moves.getLast().position())
        .isEqualTo(new Position(4, 4));
  }

  @Test
  void shouldReturnIdenticalMovesForIdenticalGameState() {
    // Arrange
    GameState state = playMoves(6);

    // Act
    List<Move> firstResult = LegalMoveGenerator.generate(state);
    List<Move> secondResult = LegalMoveGenerator.generate(state);

    // Assert
    assertThat(firstResult).containsExactlyElementsOf(secondResult);
  }

  @Test
  void shouldNotGenerateDuplicateMoves() {
    // Act
    List<Move> moves = LegalMoveGenerator.generate(gameState);

    // Assert
    assertThat(moves).doesNotHaveDuplicates();
    assertThat(moves)
        .extracting(Move::position)
        .doesNotHaveDuplicates();
  }

  // Immutability

  @Test
  void shouldReturnUnmodifiableList() {
    // Arrange
    List<Move> moves = LegalMoveGenerator.generate(gameState);

    // Act & Assert
    assertThatThrownBy(() -> moves.add(
        new Move(Player.BLUE, new Position(0, 0))
    )).isInstanceOf(UnsupportedOperationException.class);

    assertThatThrownBy(moves::clear)
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void shouldNotModifyGameStateDuringMoveGeneration() {
    // Arrange
    Position occupiedPosition = new Position(1, 1);

    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, occupiedPosition)
    );

    // Act
    LegalMoveGenerator.generate(state);

    // Assert
    assertThat(state.activePlayer()).isEqualTo(Player.ORANGE);
    assertThat(state.moveNumber()).isEqualTo(1);
    assertThat(state.blue().score()).isEqualTo(3);
    assertThat(state.orange().score()).isZero();
    assertThat(state.blue().remainingStones()).isEqualTo(11);
    assertThat(state.orange().remainingStones()).isEqualTo(12);
    assertThat(state.board().playerAt(occupiedPosition))
        .contains(Player.BLUE);
    assertThat(state.isFinished()).isFalse();
  }

  // Integration with the rule engine

  @Test
  void shouldAllowCompleteGameUsingGeneratedMoves() {
    // Arrange
    GameState state = gameState;

    // Act
    for (int turn = 0; turn < 24; turn++) {
      List<Move> moves = LegalMoveGenerator.generate(state);

      assertThat(moves).isNotEmpty();

      Move selectedMove = moves.getFirst();

      assertThat(selectedMove.player()).isEqualTo(state.activePlayer());
      assertThat(MoveValidator.validate(state, selectedMove)).isEmpty();

      state = ruleEngine.apply(state, selectedMove);
    }

    // Assert
    assertThat(state.isFinished()).isTrue();
    assertThat(state.moveNumber()).isEqualTo(24);
    assertThat(state.blue().remainingStones()).isZero();
    assertThat(state.orange().remainingStones()).isZero();
    assertThat(LegalMoveGenerator.generate(state)).isEmpty();
  }

  // Test helpers

  /**
   * Creates a game state by executing the specified number of moves
   * in row-major order, skipping the castle position.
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

        Move move = new Move(state.activePlayer(), position);
        state = ruleEngine.apply(state, move);
      }
    }

    return state;
  }
}
