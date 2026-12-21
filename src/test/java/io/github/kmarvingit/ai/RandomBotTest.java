package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.LegalMoveGenerator;
import io.github.kmarvingit.engine.MoveValidator;
import io.github.kmarvingit.engine.RuleEngine;
import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RandomBotTest {

  private static final long SEED = 42L;

  private RuleEngine ruleEngine;
  private Bot randomBot;
  private GameState gameState;

  @BeforeEach
  void setUp() {
    ruleEngine = new RuleEngine();
    randomBot = new RandomBot(new Random(SEED));
    gameState = GameState.initial();
  }

  // Move selection

  @Test
  void shouldChooseMoveOnInitialBoard() {
    // Act
    Optional<Move> result = randomBot.chooseMove(gameState);

    // Assert
    assertThat(result).isPresent();
    assertThat(result.orElseThrow().player()).isEqualTo(Player.BLUE);
  }

  @Test
  void shouldChooseOnlyLegalMoves() {
    // Arrange
    GameState state = playMoves(6);

    // Act & Assert
    for (int i = 0; i < 100; i++) {
      Optional<Move> result = randomBot.chooseMove(state);

      assertThat(result).isPresent();
      assertThat(MoveValidator.validate(state, result.orElseThrow()))
          .isEmpty();
    }
  }

  @Test
  void shouldChooseMoveFromGeneratedLegalMoves() {
    // Arrange
    List<Move> legalMoves = LegalMoveGenerator.generate(gameState);

    // Act
    Optional<Move> result = randomBot.chooseMove(gameState);

    // Assert
    assertThat(result).isPresent();
    assertThat(legalMoves).contains(result.orElseThrow());
  }

  @Test
  void shouldChooseMoveForActivePlayer() {
    // Arrange
    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, new Position(0, 0))
    );

    // Act
    Optional<Move> result = randomBot.chooseMove(state);

    // Assert
    assertThat(result).isPresent();
    assertThat(result.orElseThrow().player()).isEqualTo(Player.ORANGE);
  }

  @Test
  void shouldNeverChooseCastlePosition() {
    // Act & Assert
    for (int i = 0; i < 100; i++) {
      Move move = randomBot.chooseMove(gameState).orElseThrow();

      assertThat(move.position()).isNotEqualTo(Board.CASTLE_POSITION);
    }
  }

  @Test
  void shouldNeverChooseOccupiedPosition() {
    // Arrange
    Position occupiedPosition = new Position(1, 1);

    GameState state = ruleEngine.apply(
        gameState,
        new Move(Player.BLUE, occupiedPosition)
    );

    // Act & Assert
    for (int i = 0; i < 100; i++) {
      Move move = randomBot.chooseMove(state).orElseThrow();

      assertThat(move.position()).isNotEqualTo(occupiedPosition);
    }
  }

  // Randomness and reproducibility

  @Test
  void shouldProduceDifferentMovesAcrossRepeatedSelections() {
    // Arrange
    Set<Move> selectedMoves = new HashSet<>();

    // Act
    for (int i = 0; i < 100; i++) {
      selectedMoves.add(
          randomBot.chooseMove(gameState).orElseThrow()
      );
    }

    // Assert
    assertThat(selectedMoves.size()).isGreaterThan(1);
  }

  @Test
  void shouldProduceIdenticalSequencesWithSameSeed() {
    // Arrange
    Bot firstBot = new RandomBot(new Random(SEED));
    Bot secondBot = new RandomBot(new Random(SEED));

    // Act & Assert
    for (int i = 0; i < 100; i++) {
      Optional<Move> firstMove = firstBot.chooseMove(gameState);
      Optional<Move> secondMove = secondBot.chooseMove(gameState);

      assertThat(firstMove).isPresent();
      assertThat(firstMove).isEqualTo(secondMove);
    }
  }

  @Test
  void shouldSelectMoveUsingProvidedRandomGenerator() {
    // Arrange
    Random referenceRandom = new Random(SEED);
    List<Move> legalMoves = LegalMoveGenerator.generate(gameState);

    // Act & Assert
    for (int i = 0; i < 100; i++) {
      int expectedIndex = referenceRandom.nextInt(legalMoves.size());
      Move expectedMove = legalMoves.get(expectedIndex);

      assertThat(randomBot.chooseMove(gameState))
          .contains(expectedMove);
    }
  }

  // Game completion

  @Test
  void shouldChooseLastRemainingMove() {
    // Arrange
    GameState state = playMoves(23);

    // Act
    Optional<Move> result = randomBot.chooseMove(state);

    // Assert
    assertThat(result).contains(
        new Move(Player.ORANGE, new Position(4, 4))
    );
  }

  @Test
  void shouldReturnEmptyWhenGameIsFinished() {
    // Arrange
    GameState state = playMoves(24);

    // Act
    Optional<Move> result = randomBot.chooseMove(state);

    // Assert
    assertThat(state.isFinished()).isTrue();
    assertThat(result).isEmpty();
  }

  // Immutability

  @Test
  void shouldNotModifyGameState() {
    // Arrange
    GameState state = playMoves(6);

    int blueScore = state.blue().score();
    int orangeScore = state.orange().score();
    int moveNumber = state.moveNumber();

    List<Move> legalMovesBefore = LegalMoveGenerator.generate(state);

    // Act
    Optional<Move> result = randomBot.chooseMove(state);

    // Assert
    assertThat(result).isPresent();
    assertThat(state.blue().score()).isEqualTo(blueScore);
    assertThat(state.orange().score()).isEqualTo(orangeScore);
    assertThat(state.moveNumber()).isEqualTo(moveNumber);
    assertThat(state.activePlayer()).isEqualTo(Player.BLUE);
    assertThat(state.blue().remainingStones()).isEqualTo(9);
    assertThat(state.orange().remainingStones()).isEqualTo(9);

    assertThat(LegalMoveGenerator.generate(state))
        .containsExactlyElementsOf(legalMovesBefore);

    assertThat(state.board().playerAt(result.orElseThrow().position()))
        .isEmpty();
  }

  // Null validation

  @Test
  void shouldRejectNullRandomGenerator() {
    // Act & Assert
    assertThatThrownBy(() -> new RandomBot(null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullGameState() {
    // Act & Assert
    assertThatThrownBy(() -> randomBot.chooseMove(null))
        .isInstanceOf(NullPointerException.class);
  }

  // Complete bot-vs-bot games

  @Test
  void shouldCompleteGameAgainstItself() {
    // Arrange
    Bot blueBot = new RandomBot(new Random(42L));
    Bot orangeBot = new RandomBot(new Random(123L));

    GameState state = GameState.initial();

    // Act
    for (int turn = 0; turn < 24; turn++) {
      assertThat(state.isFinished()).isFalse();

      Bot activeBot = state.activePlayer() == Player.BLUE
          ? blueBot
          : orangeBot;

      Move move = activeBot.chooseMove(state).orElseThrow();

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

  @Test
  void shouldCompleteGameAgainstGreedyBot() {
    // Arrange
    Bot greedyBot = new GreedyBot(new MoveEvaluator(ruleEngine));
    GameState state = GameState.initial();

    // Act
    for (int turn = 0; turn < 24; turn++) {
      Bot activeBot = state.activePlayer() == Player.BLUE
          ? greedyBot
          : randomBot;

      Move move = activeBot.chooseMove(state).orElseThrow();

      assertThat(MoveValidator.validate(state, move)).isEmpty();

      state = ruleEngine.apply(state, move);
    }

    // Assert
    assertThat(state.isFinished()).isTrue();
    assertThat(state.moveNumber()).isEqualTo(24);
    assertThat(state.blue().remainingStones()).isZero();
    assertThat(state.orange().remainingStones()).isZero();
    assertThat(state.blue().score()).isPositive();
    assertThat(state.orange().score()).isPositive();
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
