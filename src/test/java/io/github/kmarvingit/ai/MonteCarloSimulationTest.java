package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.RuleEngine;
import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MonteCarloSimulationTest {

  private static final long SEED = 42L;

  private RuleEngine ruleEngine;
  private Bot randomBot;
  private MonteCarloSimulation simulation;
  private GameState gameState;

  @BeforeEach
  void setUp() {
    ruleEngine = new RuleEngine();
    randomBot = new RandomBot(new Random(SEED));
    simulation = new MonteCarloSimulation(randomBot, ruleEngine);
    gameState = GameState.initial();
  }

  // Simulation execution

  @Test
  void shouldSimulateUntilGameIsFinished() {
    // Act
    GameState result = simulation.simulate(gameState);

    // Assert
    assertThat(result.isFinished()).isTrue();
    assertThat(result.moveNumber()).isEqualTo(24);
    assertThat(result.blue().remainingStones()).isZero();
    assertThat(result.orange().remainingStones()).isZero();
    assertThat(result.blue().score()).isPositive();
    assertThat(result.orange().score()).isPositive();
  }

  @Test
  void shouldSimulateFromIntermediateState() {
    // Arrange
    GameState intermediateState = playMoves(10);

    assertThat(intermediateState.moveNumber()).isEqualTo(10);
    assertThat(intermediateState.isFinished()).isFalse();

    // Act
    GameState result = simulation.simulate(intermediateState);

    // Assert
    assertThat(result.isFinished()).isTrue();
    assertThat(result.moveNumber()).isEqualTo(24);
    assertThat(result.blue().remainingStones()).isZero();
    assertThat(result.orange().remainingStones()).isZero();

    assertThat(result.blue().score())
        .isGreaterThan(intermediateState.blue().score());

    assertThat(result.orange().score())
        .isGreaterThan(intermediateState.orange().score());
  }

  @Test
  void shouldSimulateLastRemainingMove() {
    // Arrange
    GameState state = playMoves(23);

    assertThat(state.activePlayer()).isEqualTo(Player.ORANGE);
    assertThat(state.orange().remainingStones()).isEqualTo(1);

    // Act
    GameState result = simulation.simulate(state);

    // Assert
    assertThat(result.isFinished()).isTrue();
    assertThat(result.moveNumber()).isEqualTo(24);
    assertThat(result.orange().remainingStones()).isZero();

    assertThat(result.board().playerAt(new Position(4, 4)))
        .contains(Player.ORANGE);
  }

  @Test
  void shouldReturnFinishedStateUnchanged() {
    // Arrange
    GameState finishedState = playMoves(24);

    // Act
    GameState result = simulation.simulate(finishedState);

    // Assert
    assertThat(result).isSameAs(finishedState);
    assertThat(result.isFinished()).isTrue();
    assertThat(result.moveNumber()).isEqualTo(24);
  }

  @Test
  void shouldFillAllPlayablePositions() {
    // Act
    GameState result = simulation.simulate(gameState);

    // Assert
    for (int row = 0; row < Board.SIZE; row++) {
      for (int col = 0; col < Board.SIZE; col++) {
        Position position = new Position(row, col);

        if (position.equals(Board.CASTLE_POSITION)) {
          assertThat(result.board().playerAt(position)).isEmpty();
          continue;
        }

        assertThat(result.board().playerAt(position))
            .as("Position %s should be occupied", position)
            .isPresent();
      }
    }
  }

  @Test
  void shouldPreserveAlreadyPlacedStones() {
    // Arrange
    Position bluePosition = new Position(1, 1);
    Position orangePosition = new Position(3, 3);

    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, bluePosition)
    );

    state = ruleEngine.apply(
        state,
        new Move(Player.ORANGE, orangePosition)
    );

    // Act
    GameState result = simulation.simulate(state);

    // Assert
    assertThat(result.board().playerAt(bluePosition))
        .contains(Player.BLUE);

    assertThat(result.board().playerAt(orangePosition))
        .contains(Player.ORANGE);
  }

  // Immutability

  @Test
  void shouldNotModifyOriginalGameState() {
    // Act
    GameState result = simulation.simulate(gameState);

    // Assert
    assertThat(result).isNotSameAs(gameState);

    assertThat(gameState.moveNumber()).isZero();
    assertThat(gameState.activePlayer()).isEqualTo(Player.BLUE);
    assertThat(gameState.isFinished()).isFalse();

    assertThat(gameState.blue().score()).isZero();
    assertThat(gameState.orange().score()).isZero();

    assertThat(gameState.blue().remainingStones()).isEqualTo(12);
    assertThat(gameState.orange().remainingStones()).isEqualTo(12);

    for (int row = 0; row < Board.SIZE; row++) {
      for (int col = 0; col < Board.SIZE; col++) {
        Position position = new Position(row, col);

        assertThat(gameState.board().playerAt(position)).isEmpty();
      }
    }
  }

  @Test
  void shouldAllowMultipleSimulationsFromSameStartingState() {
    // Arrange
    GameState state = playMoves(8);

    // Act
    GameState first = simulation.simulate(state);
    GameState second = simulation.simulate(state);
    GameState third = simulation.simulate(state);

    // Assert
    assertThat(first.isFinished()).isTrue();
    assertThat(second.isFinished()).isTrue();
    assertThat(third.isFinished()).isTrue();

    assertThat(first.moveNumber()).isEqualTo(24);
    assertThat(second.moveNumber()).isEqualTo(24);
    assertThat(third.moveNumber()).isEqualTo(24);

    assertThat(state.moveNumber()).isEqualTo(8);
    assertThat(state.isFinished()).isFalse();
  }

  // Reproducibility

  @Test
  void shouldProduceIdenticalResultsWithSameSeed() {
    // Arrange
    MonteCarloSimulation firstSimulation = new MonteCarloSimulation(
        new RandomBot(new Random(SEED)),
        ruleEngine
    );

    MonteCarloSimulation secondSimulation = new MonteCarloSimulation(
        new RandomBot(new Random(SEED)),
        ruleEngine
    );

    // Act
    GameState first = firstSimulation.simulate(gameState);
    GameState second = secondSimulation.simulate(gameState);

    // Assert
    assertThat(first.blue()).isEqualTo(second.blue());
    assertThat(first.orange()).isEqualTo(second.orange());
    assertThat(first.moveNumber()).isEqualTo(second.moveNumber());
    assertThat(first.activePlayer()).isEqualTo(second.activePlayer());

    for (int row = 0; row < Board.SIZE; row++) {
      for (int col = 0; col < Board.SIZE; col++) {
        Position position = new Position(row, col);

        assertThat(first.board().playerAt(position))
            .isEqualTo(second.board().playerAt(position));
      }
    }
  }

  // Configurable rollout strategy

  @Test
  void shouldSupportGreedyBotAsRolloutStrategy() {
    // Arrange
    Bot greedyBot = new GreedyBot(new MoveEvaluator(ruleEngine));

    MonteCarloSimulation greedySimulation =
        new MonteCarloSimulation(greedyBot, ruleEngine);

    // Act
    GameState result = greedySimulation.simulate(gameState);

    // Assert
    assertThat(result.isFinished()).isTrue();
    assertThat(result.moveNumber()).isEqualTo(24);
    assertThat(result.blue().remainingStones()).isZero();
    assertThat(result.orange().remainingStones()).isZero();
  }

  // Invalid states and arguments

  @Test
  void shouldThrowWhenBotReturnsNoMoveInUnfinishedGame() {
    // Arrange
    Bot invalidBot = state -> Optional.empty();

    MonteCarloSimulation invalidSimulation =
        new MonteCarloSimulation(invalidBot, ruleEngine);

    // Act & Assert
    assertThatThrownBy(() -> invalidSimulation.simulate(gameState))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("No legal move available");
  }

  @Test
  void shouldNotRequestMoveWhenGameIsAlreadyFinished() {
    // Arrange
    GameState finishedState = playMoves(24);

    Bot failingBot = state -> {
      throw new AssertionError("Bot should not be called");
    };

    MonteCarloSimulation finishedSimulation =
        new MonteCarloSimulation(failingBot, ruleEngine);

    // Act
    GameState result = finishedSimulation.simulate(finishedState);

    // Assert
    assertThat(result).isSameAs(finishedState);
  }

  @Test
  void shouldRejectNullBot() {
    // Act & Assert
    assertThatThrownBy(() -> new MonteCarloSimulation(null, ruleEngine))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullRuleEngine() {
    // Act & Assert
    assertThatThrownBy(() -> new MonteCarloSimulation(randomBot, null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullGameState() {
    // Act & Assert
    assertThatThrownBy(() -> simulation.simulate(null))
        .isInstanceOf(NullPointerException.class);
  }

  // Test helpers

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
