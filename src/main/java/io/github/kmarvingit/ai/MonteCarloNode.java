package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.LegalMoveGenerator;
import io.github.kmarvingit.engine.RuleEngine;
import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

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
   * @param state the game state represented by this node
   * @param move the move leading to this node, or null for the root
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

    GameState newGameState  = ruleEngine.apply(state, untriedMoves.get(randomIndex));

    MonteCarloNode newNode = new MonteCarloNode(this, newGameState, untriedMoves.get(randomIndex));
    untriedMoves.remove(randomIndex);

    children.add(newNode);
    return newNode;
  }

}
