package io.github.kmarvingit.ai;

public class MonteCarloTreeSearch {
  /**
   * Traverses the search tree until a terminal or
   * not fully expanded node is reached.
   */
  MonteCarloNode select(MonteCarloNode root) {
    MonteCarloNode current = root;

    while (!current.isTerminal() && current.isFullyExpanded()) {
      current = current.selectBestChild();
    }

    return current;
  }
}

