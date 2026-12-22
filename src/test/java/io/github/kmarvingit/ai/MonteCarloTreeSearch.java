package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.RuleEngine;
import io.github.kmarvingit.model.GameState;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertSame;

class MonteCarloTreeSearchTest {

  private final MonteCarloTreeSearch search =
      new MonteCarloTreeSearch();

  private final RuleEngine ruleEngine = new RuleEngine();
  private final Random random = new Random(42);

  @Test
  void shouldReturnUnexpandedRoot() {
    MonteCarloNode root =
        new MonteCarloNode(GameState.initial());

    MonteCarloNode selected = search.select(root);

    assertSame(root, selected);
  }

  @Test
  void shouldTraverseFullyExpandedRoot() {
    MonteCarloNode root =
        new MonteCarloNode(GameState.initial());

    MonteCarloNode firstChild =
        root.expand(ruleEngine, random);

    while (!root.isFullyExpanded()) {
      root.expand(ruleEngine, random);
    }

    MonteCarloNode selected = search.select(root);

    assertSame(firstChild, selected);
  }

  @Test
  void shouldTraverseMultipleLevels() {
    MonteCarloNode root =
        new MonteCarloNode(GameState.initial());

    MonteCarloNode child = root.expand(ruleEngine, random);

    while (!root.isFullyExpanded()) {
      root.expand(ruleEngine, random);
    }

    MonteCarloNode grandchild =
        child.expand(ruleEngine, random);

    while (!child.isFullyExpanded()) {
      child.expand(ruleEngine, random);
    }

    MonteCarloNode selected = search.select(root);

    assertSame(grandchild, selected);
  }
}
