package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.MoveValidator;
import io.github.kmarvingit.engine.RuleEngine;
import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GreedyBotTest {

  private RuleEngine ruleEngine;
  private MoveEvaluator moveEvaluator;
  private Bot greedyBot;
  private GameState gameState;

  @BeforeEach
  void setUp() {
    ruleEngine = new RuleEngine();
    moveEvaluator = new MoveEvaluator(ruleEngine);
    greedyBot = new GreedyBot(moveEvaluator);
    gameState = GameState.initial();
  }

  // Move selection

  @Test
  void shouldChooseBestMoveOnInitialBoard() {
    // Act
    Optional<Move> result = greedyBot.chooseMove(gameState);

    // Assert
    assertThat(result).contains(
        new Move(Player.BLUE, new Position(1, 1))
    );
  }

  @Test
  void shouldChooseMoveWithHighestScoreGain() {
    // Arrange
    GameState state = createStateWithBestDiamondMove();

    // Act
    Optional<Move> result = greedyBot.chooseMove(state);

    // Assert
    // Diamond at (3, 3): 1 placement + 2 field bonus + 2 adjacency.
    assertThat(result).contains(
        new Move(Player.BLUE, new Position(3, 3))
    );
  }

  @Test
  void shouldChooseMoveForActivePlayer() {
    // Arrange
    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(0, 0))
    );

    // Act
    Optional<Move> result = greedyBot.chooseMove(state);

    // Assert
    assertThat(result).isPresent();
    assertThat(result.orElseThrow().player()).isEqualTo(Player.ORANGE);
  }

  @Test
  void shouldChooseFirstRankedMoveFromEvaluator() {
    // Arrange
    GameState state = createStateWithBestDiamondMove();

    Move expectedMove = moveEvaluator.evaluate(state)
        .getFirst()
        .move();

    // Act
    Optional<Move> result = greedyBot.chooseMove(state);

    // Assert
    assertThat(result).contains(expectedMove);
  }

  @Test
  void shouldNotChooseOccupiedPosition() {
    // Arrange
    Position occupiedPosition = new Position(1, 1);

    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, occupiedPosition)
    );

    // Act
    Optional<Move> result = greedyBot.chooseMove(state);

    // Assert
    assertThat(result).isPresent();
    assertThat(result.orElseThrow().position())
        .isNotEqualTo(occupiedPosition);
  }

  @Test
  void shouldChooseOnlyLegalMoves() {
    // Arrange
    GameState state = createStateWithBestDiamondMove();

    // Act
    Optional<Move> result = greedyBot.chooseMove(state);

    // Assert
    assertThat(result).isPresent();
    assertThat(MoveValidator.validate(state, result.orElseThrow()))
        .isEmpty();
  }

  // Determinism and tie-breaking

  @Test
  void shouldChooseSameMoveForIdenticalState() {
    // Arrange
    GameState state = createStateWithBestDiamondMove();

    // Act
    Optional<Move> first = greedyBot.chooseMove(state);
    Optional<Move> second = greedyBot.chooseMove(state);
    Optional<Move> third = greedyBot.chooseMove(state);

    // Assert
    assertThat(first).isPresent();
    assertThat(first).isEqualTo(second);
    assertThat(second).isEqualTo(third);
  }

  @Test
  void shouldResolveEqualScoresByRowAndColumn() {
    // Arrange
    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(1, 1))
    );

    // Act
    Optional<Move> result = greedyBot.chooseMove(state);

    // Assert
    // Three equally valuable diamonds remain.
    // The smallest row and column should be preferred.
    assertThat(result).contains(
        new Move(Player.ORANGE, new Position(1, 3))
    );
  }

  // Game completion

  @Test
  void shouldReturnEmptyWhenGameIsFinished() {
    // Arrange
    GameState finishedState = playMoves(24);

    // Act
    Optional<Move> result = greedyBot.chooseMove(finishedState);

    // Assert
    assertThat(finishedState.isFinished()).isTrue();
    assertThat(result).isEmpty();
  }

  @Test
  void shouldChooseLastRemainingMove() {
    // Arrange
    GameState state = playMoves(23);

    // Act
    Optional<Move> result = greedyBot.chooseMove(state);

    // Assert
    assertThat(result).contains(
        new Move(Player.ORANGE, new Position(4, 4))
    );
  }

  // Immutability

  @Test
  void shouldNotModifyGameState() {
    // Arrange
    GameState state = createStateWithBestDiamondMove();

    int blueScore = state.blue().score();
    int orangeScore = state.orange().score();
    int moveNumber = state.moveNumber();

    // Act
    Optional<Move> result = greedyBot.chooseMove(state);

    // Assert
    assertThat(result).isPresent();
    assertThat(state.blue().score()).isEqualTo(blueScore);
    assertThat(state.orange().score()).isEqualTo(orangeScore);
    assertThat(state.moveNumber()).isEqualTo(moveNumber);
    assertThat(state.activePlayer()).isEqualTo(Player.BLUE);
    assertThat(state.blue().remainingStones()).isEqualTo(10);
    assertThat(state.orange().remainingStones()).isEqualTo(10);
    assertThat(state.board().playerAt(result.orElseThrow().position()))
        .isEmpty();
  }

  // Null validation

  @Test
  void shouldRejectNullEvaluator() {
    // Act & Assert
    assertThatThrownBy(() -> new GreedyBot(null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullGameState() {
    // Act & Assert
    assertThatThrownBy(() -> greedyBot.chooseMove(null))
        .isInstanceOf(NullPointerException.class);
  }

  // Complete bot-vs-bot game

  @Test
  void shouldCompleteGameAgainstItself() {
    // Arrange
    Bot blueBot = new GreedyBot(moveEvaluator);
    Bot orangeBot = new GreedyBot(moveEvaluator);

    GameState state = GameState.initial();

    // Act
    for (int turn = 0; turn < 24; turn++) {
      assertThat(state.isFinished()).isFalse();

      Bot activeBot = state.activePlayer() == Player.BLUE
          ? blueBot
          : orangeBot;

      Optional<Move> selectedMove = activeBot.chooseMove(state);

      assertThat(selectedMove).isPresent();

      Move move = selectedMove.orElseThrow();

      assertThat(move.player()).isEqualTo(state.activePlayer());
      assertThat(MoveValidator.validate(state, move)).isEmpty();

      state = ruleEngine.apply(state, move);

      assertThat(state.moveNumber()).isEqualTo(turn + 1);
    }

    // Assert
    assertThat(state.isFinished()).isTrue();
    assertThat(state.moveNumber()).isEqualTo(24);
    assertThat(state.blue().remainingStones()).isZero();
    assertThat(state.orange().remainingStones()).isZero();

    assertThat(state.blue().score()).isPositive();
    assertThat(state.orange().score()).isPositive();

    assertThat(blueBot.chooseMove(state)).isEmpty();
    assertThat(orangeBot.chooseMove(state)).isEmpty();
  }

  // Test helpers

  /**
   * Creates a game state in which the diamond at (3, 3)
   * provides the highest immediate score gain for Blue.
   */
  private GameState createStateWithBestDiamondMove() {
    GameState state = GameState.initial();

    state = ruleEngine.apply(
        state,
        new Move(Player.BLUE, new Position(3, 2))
    );

    state = ruleEngine.apply(
        state,
        new Move(Player.ORANGE, new Position(0, 0))
    );

    state = ruleEngine.apply(
        state,
        new Move(Player.BLUE, new Position(2, 3))
    );

    state = ruleEngine.apply(
        state,
        new Move(Player.ORANGE, new Position(0, 1))
    );

    return state;
  }

  /**
   * Executes a specified number of moves in row-major order,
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
}