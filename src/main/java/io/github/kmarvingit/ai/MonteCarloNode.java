package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.LegalMoveGenerator;
import io.github.kmarvingit.engine.MoveError;
import io.github.kmarvingit.engine.MoveValidator;
import io.github.kmarvingit.engine.RuleEngine;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import static io.github.kmarvingit.engine.MoveValidator.validate;

/**
 * Represents a single node in a Monte Carlo search tree.
 * Each node stores a game state, its relationship to other nodes
 * and the statistics collected during simulations.
 */
public final class MonteCarloNode {

  private final MonteCarloNode parent;
  private final List<MonteCarloNode> children;

  private final GameState state;
  private final Move move;
  private final List<Move> untriedMoves;

  private int visits;
  private double totalReward;

  /**
   * Creates the root node of a search tree.
   *
   * @param state the current game state
   */
  public MonteCarloNode(GameState state) {
    this(null, state, null);
  }

  /**
   * Creates a node representing the state after a move.
   *
   * @param parent the parent node, or null for the root
   * @param state  the game state represented by this node
   * @param move   the move leading to this node, or null for the root
   */
  public MonteCarloNode(MonteCarloNode parent, GameState state, Move move) {
    this.state = Objects.requireNonNull(state, "Game state must not be null");

    if ((parent == null) != (move == null)) {
      throw new IllegalArgumentException(
          "Parent and move must either both be null or both be present"
      );
    }

    this.parent = parent;
    this.move = move;
    this.children = new ArrayList<>();
    this.untriedMoves = new ArrayList<>(LegalMoveGenerator.generate(state));

    this.visits = 0;
    this.totalReward = 0.0;
  }

  public MonteCarloNode getParent() {
    return parent;
  }

  public List<MonteCarloNode> getChildren() {
    return List.copyOf(children);
  }

  public GameState getState() {
    return state;
  }

  public Move getMove() {
    return move;
  }

  public List<Move> getUntriedMoves() {
    return List.copyOf(untriedMoves);
  }

  public int getVisits() {
    return visits;
  }

  public double getTotalReward() {
    return totalReward;
  }

  /**
   * Checks whether this node is the root of the search tree.
   */
  public boolean isRoot() {
    return parent == null;
  }

  /**
   * Checks whether the represented game has finished.
   */
  public boolean isTerminal() {
    return state.isFinished();
  }

  /**
   * Checks whether all legal moves have been expanded.
   */
  public boolean isFullyExpanded() {
    return untriedMoves.isEmpty();
  }

  public MonteCarloNode expand(RuleEngine ruleEngine, RandomGenerator random) {
    if (isFullyExpanded()) {
      throw new IllegalStateException("Node is already fully expanded");
    }

    Objects.requireNonNull(ruleEngine, "Rule engine must not be null.");
    Objects.requireNonNull(random, "Random generator must not be null.");
    int randomIndex = random.nextInt(untriedMoves.size());

    GameState newGameState = ruleEngine.apply(state, untriedMoves.get(randomIndex));

    MonteCarloNode newNode = new MonteCarloNode(this, newGameState, untriedMoves.get(randomIndex));
    untriedMoves.remove(randomIndex);

    children.add(newNode);
    return newNode;
  }

  /**
   * Propagates the simulation result from this node up to the root.
   * Each node receives a reward from the perspective of the player
   * who performed the move leading to that node.
   * <p>
   * A win awards 1.0, a draw awards 0.5 and a loss awards 0.0.
   * The root node only tracks the number of visits.
   *
   * @param finalState the final game state of the simulation
   * @throws NullPointerException     if the final state is null
   * @throws IllegalArgumentException if the game is not finished
   */
  public void backpropagate(GameState finalState) {
    Objects.requireNonNull(finalState, "Final state must not be null");

    if (!finalState.isFinished()) {
      throw new IllegalArgumentException("Game must be finished");
    }

    visits++;

    // Stop recursion at the root, which has no incoming move.
    if (isRoot()) {
      return;
    }

    // Determine the scores from the perspective of the player
    // who performed the move leading to this node.
    Player player = move.player();
    Player opponent = player == Player.BLUE ? Player.ORANGE : Player.BLUE;

    int ownScore = finalState.playerState(player).score();
    int opponentScore = finalState.playerState(opponent).score();

    // Accumulate the reward based on the simulation outcome.
    if (ownScore > opponentScore) {
      totalReward += 1.0;
    } else if (ownScore == opponentScore) {
      totalReward += 0.5;
    }

    // Propagate the same simulation result to the parent node.
    parent.backpropagate(finalState);
  }

  /**
   * Calculates the UCT value of this node by balancing
   * exploitation and exploration.
   *
   * @return the UCT value, or positive infinity if unvisited
   * @throws IllegalStateException if this node is the root
   */
  public double calculateUct() {
    if (isRoot()) {
      throw new IllegalStateException(
          "Cannot calculate UCT for the root node"
      );
    }

    if (visits == 0) {
      return Double.POSITIVE_INFINITY;
    }

    double exploitation = totalReward / visits;

    double exploration =
        Math.sqrt(2.0 * Math.log(parent.visits) / visits);

    return exploitation + exploration;
  }

  /**
   * Selects the child with the highest UCT value.
   */
  public MonteCarloNode selectBestChild() {
    if (children.isEmpty()) {
      throw new IllegalStateException("Node has no children");
    }

    MonteCarloNode currentBest = children.getFirst();
    double bestUct = currentBest.calculateUct();

    for (MonteCarloNode child : children) {
      double uct = child.calculateUct();

      if (uct > bestUct) {
        currentBest = child;
        bestUct = uct;
      }
    }

    return currentBest;
  }

}
