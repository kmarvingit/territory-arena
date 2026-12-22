package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.LegalMoveGenerator;
import io.github.kmarvingit.engine.RuleEngine;
import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MonteCarloNodeTest {

  private static final long SEED = 42L;

  private MonteCarloNode root;
  private GameState gameState;
  private RuleEngine ruleEngine;
  private RandomGenerator random;

  private final MonteCarloTreeSearch search =
      new MonteCarloTreeSearch(new RuleEngine(), new Random(42));

  @BeforeEach
  void setUp() {
    gameState = GameState.initial();
    root = new MonteCarloNode(gameState);
    ruleEngine = new RuleEngine();
    random = new Random(SEED);
  }

  // Node initialization

  @Test
  void shouldCreateRootNode() {
    // Assert
    assertThat(root.isRoot()).isTrue();
    assertThat(root.getParent()).isNull();
    assertThat(root.getMove()).isNull();
    assertThat(root.getState()).isSameAs(gameState);
  }

  @Test
  void shouldInitializeStatisticsWithZero() {
    // Assert
    assertThat(root.getVisits()).isZero();
    assertThat(root.getTotalReward()).isZero();
  }

  @Test
  void shouldInitializeRootWithoutChildren() {
    // Assert
    assertThat(root.getChildren()).isEmpty();
    assertThat(root.isFullyExpanded()).isFalse();
    assertThat(root.isTerminal()).isFalse();
  }

  @Test
  void shouldInitializeUntriedMovesWithAllLegalMoves() {
    // Arrange
    List<Move> legalMoves = LegalMoveGenerator.generate(gameState);

    // Assert
    assertThat(root.getUntriedMoves())
        .hasSize(24)
        .containsExactlyElementsOf(legalMoves);
  }

  // Expansion

  @Test
  void shouldCreateChildDuringExpansion() {
    // Act
    MonteCarloNode child = root.expand(ruleEngine, random);

    // Assert
    assertThat(child).isNotNull();
    assertThat(child.isRoot()).isFalse();
    assertThat(child.getParent()).isSameAs(root);
    assertThat(child.getMove()).isNotNull();
    assertThat(root.getChildren()).containsExactly(child);
  }

  @Test
  void shouldRemoveExpandedMoveFromUntriedMoves() {
    // Arrange
    List<Move> originalMoves = root.getUntriedMoves();

    // Act
    MonteCarloNode child = root.expand(ruleEngine, random);

    // Assert
    assertThat(originalMoves).hasSize(24);
    assertThat(originalMoves).contains(child.getMove());

    assertThat(root.getUntriedMoves())
        .hasSize(23)
        .doesNotContain(child.getMove());
  }

  @Test
  void shouldCreateChildWithCorrectGameState() {
    // Act
    MonteCarloNode child = root.expand(ruleEngine, random);

    // Assert
    GameState childState = child.getState();
    Move move = child.getMove();

    assertThat(childState.moveNumber()).isEqualTo(1);
    assertThat(childState.activePlayer()).isEqualTo(Player.ORANGE);
    assertThat(childState.blue().remainingStones()).isEqualTo(11);
    assertThat(childState.orange().remainingStones()).isEqualTo(12);

    assertThat(childState.board().playerAt(move.position()))
        .contains(move.player());
  }

  @Test
  void shouldStoreCorrectMoveInChildNode() {
    // Arrange
    Random referenceRandom = new Random(SEED);
    List<Move> untriedMoves = root.getUntriedMoves();

    int expectedIndex = referenceRandom.nextInt(untriedMoves.size());
    Move expectedMove = untriedMoves.get(expectedIndex);

    // Act
    MonteCarloNode child = root.expand(ruleEngine, random);

    // Assert
    assertThat(child.getMove()).isEqualTo(expectedMove);
    assertThat(child.getState().board().playerAt(expectedMove.position()))
        .contains(expectedMove.player());
  }

  @Test
  void shouldInitializeChildWithRemainingLegalMoves() {
    // Act
    MonteCarloNode child = root.expand(ruleEngine, random);

    // Assert
    assertThat(child.getChildren()).isEmpty();
    assertThat(child.getUntriedMoves()).hasSize(23);
    assertThat(child.isFullyExpanded()).isFalse();

    assertThat(child.getUntriedMoves())
        .containsExactlyElementsOf(
            LegalMoveGenerator.generate(child.getState())
        );

    assertThat(child.getUntriedMoves())
        .allSatisfy(move ->
            assertThat(move.player()).isEqualTo(Player.ORANGE)
        );
  }

  @Test
  void shouldNotUpdateStatisticsDuringExpansion() {
    // Act
    MonteCarloNode child = root.expand(ruleEngine, random);

    // Assert
    assertThat(root.getVisits()).isZero();
    assertThat(root.getTotalReward()).isZero();

    assertThat(child.getVisits()).isZero();
    assertThat(child.getTotalReward()).isZero();
  }

  @Test
  void shouldNotModifyParentGameStateDuringExpansion() {
    // Act
    MonteCarloNode child = root.expand(ruleEngine, random);

    // Assert
    assertThat(root.getState()).isSameAs(gameState);
    assertThat(root.getState().moveNumber()).isZero();
    assertThat(root.getState().activePlayer()).isEqualTo(Player.BLUE);

    assertThat(root.getState().board().playerAt(child.getMove().position()))
        .isEmpty();

    assertThat(root.getState().blue().remainingStones()).isEqualTo(12);
    assertThat(root.getState().orange().remainingStones()).isEqualTo(12);
  }

  @Test
  void shouldCreateDistinctChildrenForDifferentExpansions() {
    // Act
    MonteCarloNode first = root.expand(ruleEngine, random);
    MonteCarloNode second = root.expand(ruleEngine, random);

    // Assert
    assertThat(first).isNotSameAs(second);
    assertThat(first.getMove()).isNotEqualTo(second.getMove());

    assertThat(root.getChildren()).containsExactly(first, second);
    assertThat(root.getUntriedMoves()).hasSize(22);
  }

  @Test
  void shouldSupportExpansionAcrossMultipleTreeLevels() {
    // Act
    MonteCarloNode child = root.expand(ruleEngine, random);
    MonteCarloNode grandchild = child.expand(ruleEngine, random);

    // Assert
    assertThat(child.getParent()).isSameAs(root);
    assertThat(grandchild.getParent()).isSameAs(child);

    assertThat(root.getChildren()).containsExactly(child);
    assertThat(child.getChildren()).containsExactly(grandchild);

    assertThat(root.getState().moveNumber()).isZero();
    assertThat(child.getState().moveNumber()).isEqualTo(1);
    assertThat(grandchild.getState().moveNumber()).isEqualTo(2);

    assertThat(child.getMove().player()).isEqualTo(Player.BLUE);
    assertThat(grandchild.getMove().player()).isEqualTo(Player.ORANGE);

    assertThat(grandchild.getUntriedMoves()).hasSize(22);
  }

  // Fully expanded nodes

  @Test
  void shouldBecomeFullyExpandedAfterAllMovesAreExpanded() {
    // Act
    for (int i = 0; i < 24; i++) {
      assertThat(root.isFullyExpanded()).isFalse();

      root.expand(ruleEngine, random);
    }

    // Assert
    assertThat(root.isFullyExpanded()).isTrue();
    assertThat(root.isTerminal()).isFalse();
    assertThat(root.getChildren()).hasSize(24);
    assertThat(root.getUntriedMoves()).isEmpty();
  }

  @Test
  void shouldExpandEveryLegalMoveExactlyOnce() {
    // Arrange
    List<Move> legalMoves = LegalMoveGenerator.generate(gameState);

    // Act
    for (int i = 0; i < legalMoves.size(); i++) {
      root.expand(ruleEngine, random);
    }

    // Assert
    assertThat(root.getChildren())
        .extracting(MonteCarloNode::getMove)
        .containsExactlyInAnyOrderElementsOf(legalMoves)
        .doesNotHaveDuplicates();
  }

  @Test
  void shouldRejectExpansionOfFullyExpandedNode() {
    // Arrange
    for (int i = 0; i < 24; i++) {
      root.expand(ruleEngine, random);
    }

    // Act & Assert
    assertThatThrownBy(() -> root.expand(ruleEngine, random))
        .isInstanceOf(IllegalStateException.class);
  }

  // Terminal nodes

  @Test
  void shouldRecognizeTerminalNode() {
    // Arrange
    GameState finishedState = createFinishedGameState();

    // Act
    MonteCarloNode terminal = new MonteCarloNode(finishedState);

    // Assert
    assertThat(terminal.isTerminal()).isTrue();
    assertThat(terminal.isFullyExpanded()).isTrue();
    assertThat(terminal.getUntriedMoves()).isEmpty();
    assertThat(terminal.getChildren()).isEmpty();
  }

  @Test
  void shouldRejectExpansionOfTerminalNode() {
    // Arrange
    MonteCarloNode terminal = new MonteCarloNode(
        createFinishedGameState()
    );

    // Act & Assert
    assertThatThrownBy(() -> terminal.expand(ruleEngine, random))
        .isInstanceOf(IllegalStateException.class);
  }

  // Reproducibility

  @Test
  void shouldProduceIdenticalExpansionOrderWithSameSeed() {
    // Arrange
    MonteCarloNode firstRoot = new MonteCarloNode(gameState);
    MonteCarloNode secondRoot = new MonteCarloNode(gameState);

    RandomGenerator firstRandom = new Random(SEED);
    RandomGenerator secondRandom = new Random(SEED);

    // Act & Assert
    for (int i = 0; i < 24; i++) {
      MonteCarloNode firstChild =
          firstRoot.expand(ruleEngine, firstRandom);

      MonteCarloNode secondChild =
          secondRoot.expand(ruleEngine, secondRandom);

      assertThat(firstChild.getMove())
          .isEqualTo(secondChild.getMove());
    }
  }

  // Encapsulation

  @Test
  void shouldReturnUnmodifiableChildrenList() {
    // Arrange
    root.expand(ruleEngine, random);

    // Act & Assert
    assertThatThrownBy(() -> root.getChildren().clear())
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void shouldReturnUnmodifiableUntriedMovesList() {
    // Act & Assert
    assertThatThrownBy(() -> root.getUntriedMoves().clear())
        .isInstanceOf(UnsupportedOperationException.class);
  }

  // Invalid constructor arguments

  @Test
  void shouldRejectNullGameState() {
    // Act & Assert
    assertThatThrownBy(() -> new MonteCarloNode(null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectParentWithoutMove() {
    // Act & Assert
    assertThatThrownBy(() ->
        new MonteCarloNode(root, gameState, null)
    ).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectMoveWithoutParent() {
    // Arrange
    Move move = new Move(Player.BLUE, new Position(0, 0));

    // Act & Assert
    assertThatThrownBy(() ->
        new MonteCarloNode(null, gameState, move)
    ).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectNullRuleEngineDuringExpansion() {
    // Act & Assert
    assertThatThrownBy(() -> root.expand(null, random))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullRandomGeneratorDuringExpansion() {
    // Act & Assert
    assertThatThrownBy(() -> root.expand(ruleEngine, null))
        .isInstanceOf(NullPointerException.class);
  }

  // Test helpers

  /**
   * Creates a finished game by executing all playable positions
   * in row-major order.
   */
  private GameState createFinishedGameState() {
    GameState state = GameState.initial();

    for (int row = 0; row < Board.SIZE; row++) {
      for (int col = 0; col < Board.SIZE; col++) {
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


  // Backpropagation

  @Test
  void shouldIncrementVisitsDuringBackpropagation() {
    // Arrange
    MonteCarloNode child = root.expand(ruleEngine, firstMoveRandom());
    GameState finalState = createBlueWinningState();

    // Act
    child.backpropagate(finalState);

    // Assert
    assertThat(child.getVisits()).isEqualTo(1);
    assertThat(root.getVisits()).isEqualTo(1);
  }

  @Test
  void shouldAwardFullRewardForWin() {
    // Arrange
    MonteCarloNode child = root.expand(ruleEngine, firstMoveRandom());
    GameState finalState = createBlueWinningState();

    // Act
    child.backpropagate(finalState);

    // Assert
    assertThat(child.getMove().player()).isEqualTo(Player.BLUE);
    assertThat(child.getVisits()).isEqualTo(1);
    assertThat(child.getTotalReward()).isEqualTo(1.0);
  }

  @Test
  void shouldAwardHalfRewardForDraw() {
    // Arrange
    MonteCarloNode child = root.expand(ruleEngine, firstMoveRandom());
    GameState finalState = createFinishedGameState();

    assertThat(finalState.blue().score())
        .isEqualTo(finalState.orange().score());

    // Act
    child.backpropagate(finalState);

    // Assert
    assertThat(child.getVisits()).isEqualTo(1);
    assertThat(child.getTotalReward()).isEqualTo(0.5);
  }

  @Test
  void shouldAwardNoRewardForLoss() {
    // Arrange
    MonteCarloNode child = root.expand(ruleEngine, firstMoveRandom());
    GameState finalState = createOrangeWinningState();

    // Act
    child.backpropagate(finalState);

    // Assert
    assertThat(child.getMove().player()).isEqualTo(Player.BLUE);
    assertThat(child.getVisits()).isEqualTo(1);
    assertThat(child.getTotalReward()).isZero();
  }

  @Test
  void shouldPropagateResultToAllAncestors() {
    // Arrange
    RandomGenerator generator = firstMoveRandom();

    MonteCarloNode child = root.expand(ruleEngine, generator);
    MonteCarloNode grandchild = child.expand(ruleEngine, generator);
    MonteCarloNode leaf = grandchild.expand(ruleEngine, generator);

    GameState finalState = createBlueWinningState();

    // Act
    leaf.backpropagate(finalState);

    // Assert
    assertThat(leaf.getVisits()).isEqualTo(1);
    assertThat(grandchild.getVisits()).isEqualTo(1);
    assertThat(child.getVisits()).isEqualTo(1);
    assertThat(root.getVisits()).isEqualTo(1);

    // Blue wins, Orange loses.
    assertThat(leaf.getTotalReward()).isEqualTo(1.0);
    assertThat(grandchild.getTotalReward()).isZero();
    assertThat(child.getTotalReward()).isEqualTo(1.0);
    assertThat(root.getTotalReward()).isZero();
  }

  @Test
  void shouldEvaluateRewardFromPerspectiveOfOrangePlayer() {
    // Arrange
    RandomGenerator generator = firstMoveRandom();

    MonteCarloNode blueNode = root.expand(ruleEngine, generator);
    MonteCarloNode orangeNode = blueNode.expand(ruleEngine, generator);

    GameState finalState = createOrangeWinningState();

    // Act
    orangeNode.backpropagate(finalState);

    // Assert
    assertThat(orangeNode.getMove().player()).isEqualTo(Player.ORANGE);
    assertThat(orangeNode.getTotalReward()).isEqualTo(1.0);

    assertThat(blueNode.getMove().player()).isEqualTo(Player.BLUE);
    assertThat(blueNode.getTotalReward()).isZero();

    assertThat(root.getVisits()).isEqualTo(1);
  }

  @Test
  void shouldAccumulateRewardsAcrossSimulations() {
    // Arrange
    MonteCarloNode child = root.expand(ruleEngine, firstMoveRandom());

    GameState blueWin = createBlueWinningState();
    GameState orangeWin = createOrangeWinningState();
    GameState draw = createFinishedGameState();

    // Act
    child.backpropagate(blueWin);
    child.backpropagate(orangeWin);
    child.backpropagate(draw);
    child.backpropagate(blueWin);

    // Assert
    // Two wins, one loss and one draw.
    assertThat(child.getVisits()).isEqualTo(4);
    assertThat(child.getTotalReward()).isEqualTo(2.5);

    assertThat(root.getVisits()).isEqualTo(4);
    assertThat(root.getTotalReward()).isZero();
  }

  @Test
  void shouldNotUpdateUnvisitedBranches() {
    // Arrange
    RandomGenerator generator = firstMoveRandom();

    MonteCarloNode firstChild = root.expand(ruleEngine, generator);
    MonteCarloNode secondChild = root.expand(ruleEngine, generator);

    GameState finalState = createBlueWinningState();

    // Act
    firstChild.backpropagate(finalState);

    // Assert
    assertThat(firstChild.getVisits()).isEqualTo(1);
    assertThat(firstChild.getTotalReward()).isEqualTo(1.0);

    assertThat(secondChild.getVisits()).isZero();
    assertThat(secondChild.getTotalReward()).isZero();

    assertThat(root.getVisits()).isEqualTo(1);
  }

  @Test
  void shouldOnlyIncrementVisitsAtRoot() {
    // Arrange
    GameState finalState = createBlueWinningState();

    // Act
    root.backpropagate(finalState);

    // Assert
    assertThat(root.getVisits()).isEqualTo(1);
    assertThat(root.getTotalReward()).isZero();
  }

  @Test
  void shouldNotModifyNodeGameStateDuringBackpropagation() {
    // Arrange
    MonteCarloNode child = root.expand(ruleEngine, firstMoveRandom());
    GameState originalState = child.getState();
    GameState finalState = createBlueWinningState();

    // Act
    child.backpropagate(finalState);

    // Assert
    assertThat(child.getState()).isSameAs(originalState);
    assertThat(child.getState().moveNumber()).isEqualTo(1);
    assertThat(child.getState().isFinished()).isFalse();
    assertThat(child.getChildren()).isEmpty();
    assertThat(child.getUntriedMoves()).hasSize(23);
  }

  @Test
  void shouldRejectUnfinishedGameStateDuringBackpropagation() {
    // Arrange
    MonteCarloNode child = root.expand(ruleEngine, random);

    // Act & Assert
    assertThatThrownBy(() -> child.backpropagate(gameState))
        .isInstanceOf(IllegalArgumentException.class);

    assertThat(child.getVisits()).isZero();
    assertThat(child.getTotalReward()).isZero();
    assertThat(root.getVisits()).isZero();
  }

  @Test
  void shouldRejectNullFinalStateDuringBackpropagation() {
    // Arrange
    MonteCarloNode child = root.expand(ruleEngine, random);

    // Act & Assert
    assertThatThrownBy(() -> child.backpropagate(null))
        .isInstanceOf(NullPointerException.class);

    assertThat(child.getVisits()).isZero();
    assertThat(root.getVisits()).isZero();
  }

  /**
   * Returns a deterministic generator that always selects
   * the first available move during expansion.
   */
  private RandomGenerator firstMoveRandom() {
    return new Random(42L) {
      @Override
      public int nextInt(int bound) {
        if (bound <= 0) {
          throw new IllegalArgumentException("Bound must be positive");
        }

        return 0;
      }
    };
  }

  /**
   * Creates a completed game in which Blue wins.
   */
  private GameState createBlueWinningState() {
    GameState state = playGameWithSwappedMoves(20);

    assertThat(state.blue().score())
        .isGreaterThan(state.orange().score());

    return state;
  }

  /**
   * Creates a completed game in which Orange wins.
   */
  private GameState createOrangeWinningState() {
    GameState state = playGameWithSwappedMoves(2);

    assertThat(state.orange().score())
        .isGreaterThan(state.blue().score());

    return state;
  }

  /**
   * Plays a complete game in row-major order, swapping two
   * consecutive placements to produce different game outcomes.
   */
  private GameState playGameWithSwappedMoves(int swapIndex) {
    GameState state = GameState.initial();

    for (int turn = 0; turn < 24; turn++) {
      List<Move> legalMoves = LegalMoveGenerator.generate(state);

      int index = turn == swapIndex ? 1 : 0;

      state = ruleEngine.apply(state, legalMoves.get(index));
    }

    return state;
  }

  @Test
  void shouldRejectUctCalculationForRootNode() {
    MonteCarloNode root = new MonteCarloNode(GameState.initial());

    assertThrows(
        IllegalStateException.class,
        root::calculateUct
    );
  }

  @Test
  void shouldReturnPositiveInfinityForUnvisitedNode() {
    MonteCarloNode root = new MonteCarloNode(GameState.initial());
    MonteCarloNode child = root.expand(
        new RuleEngine(), new Random(42)
    );

    assertEquals(
        Double.POSITIVE_INFINITY,
        child.calculateUct()
    );
  }

  @Test
  void shouldCalculateCorrectUctValue() {
    // Arrange
    MonteCarloNode root = new MonteCarloNode(GameState.initial());
    MonteCarloNode child = root.expand(
        new RuleEngine(), new Random(42)
    );

    GameState blueWin = createBlueWinningState();
    GameState orangeWin = createOrangeWinningState();

    child.backpropagate(blueWin);
    child.backpropagate(orangeWin);

    // Increase the parent's visit count to 10.
    for (int i = 0; i < 8; i++) {
      root.backpropagate(blueWin);
    }

    // Act
    double uct = child.calculateUct();

    // Assert
    assertEquals(2.017427129, uct, 0.000001);
  }

  @Test
  void shouldPreferLessVisitedNodeWithEqualAverageReward() {
    // Arrange
    MonteCarloNode root = new MonteCarloNode(GameState.initial());

    RuleEngine ruleEngine = new RuleEngine();
    Random random = new Random(42);

    MonteCarloNode firstChild = root.expand(ruleEngine, random);
    MonteCarloNode secondChild = root.expand(ruleEngine, random);

    GameState finalState = createBlueWinningState();

    firstChild.backpropagate(finalState);

    for (int i = 0; i < 5; i++) {
      secondChild.backpropagate(finalState);
    }

    // Act & Assert
    assertTrue(
        firstChild.calculateUct() > secondChild.calculateUct()
    );
  }

  @Test
  void shouldRejectSelectionWithoutChildren() {
    MonteCarloNode root = new MonteCarloNode(GameState.initial());

    assertThrows(
        IllegalStateException.class,
        root::selectBestChild
    );
  }

  @Test
  void shouldSelectUnvisitedChild() {
    MonteCarloNode root = new MonteCarloNode(GameState.initial());
    RuleEngine ruleEngine = new RuleEngine();
    Random random = new Random(42);

    MonteCarloNode firstChild = root.expand(ruleEngine, random);
    MonteCarloNode secondChild = root.expand(ruleEngine, random);

    firstChild.backpropagate(createBlueWinningState());

    assertSame(secondChild, root.selectBestChild());
  }

  @Test
  void shouldSelectChildWithHighestUctValue() {
    MonteCarloNode root = new MonteCarloNode(GameState.initial());
    RuleEngine ruleEngine = new RuleEngine();
    Random random = new Random(42);

    MonteCarloNode firstChild = root.expand(ruleEngine, random);
    MonteCarloNode secondChild = root.expand(ruleEngine, random);

    GameState finalState = createBlueWinningState();

    for (int i = 0; i < 5; i++) {
      firstChild.backpropagate(finalState);
    }

    secondChild.backpropagate(finalState);

    assertSame(secondChild, root.selectBestChild());
  }

  @Test
  void shouldSimulateUntilGameIsFinished() {
    GameState initialState = GameState.initial();

    GameState finalState = search.simulate(initialState);

    assertTrue(finalState.isFinished());
  }

  @Test
  void shouldNotModifyInitialState() {
    GameState initialState = GameState.initial();
    int initialMoveNumber = initialState.moveNumber();

    search.simulate(initialState);

    assertEquals(initialMoveNumber, initialState.moveNumber());
    assertFalse(initialState.isFinished());
  }

  @Test
  void shouldProduceReproducibleSimulationWithSameSeed() {
    MonteCarloTreeSearch firstSearch =
        new MonteCarloTreeSearch(new RuleEngine(), new Random(42));

    MonteCarloTreeSearch secondSearch =
        new MonteCarloTreeSearch(new RuleEngine(), new Random(42));

    GameState initialState = GameState.initial();

    GameState firstResult = firstSearch.simulate(initialState);
    GameState secondResult = secondSearch.simulate(initialState);

    assertEquals(firstResult.blue().score(), secondResult.blue().score());
    assertEquals(firstResult.orange().score(), secondResult.orange().score());
  }
}
