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

class MonteCarloNodeTest {

  private static final long SEED = 42L;

  private MonteCarloNode root;
  private GameState gameState;
  private RuleEngine ruleEngine;
  private RandomGenerator random;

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
}
