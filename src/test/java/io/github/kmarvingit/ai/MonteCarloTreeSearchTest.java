package io.github.kmarvingit.ai;

import io.github.kmarvingit.engine.RuleEngine;
import io.github.kmarvingit.model.GameState;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertSame;

class MonteCarloTreeSearchTest {

  private static final long SEED = 42L;

  private MonteCarloTreeSearch search;
  private MonteCarloNode root;
  private RuleEngine ruleEngine;
  private Random random;

  @BeforeEach
  void setUp() {
    ruleEngine = new RuleEngine();
    random = new Random(SEED);
    search = new MonteCarloTreeSearch(ruleEngine, random);
    root = new MonteCarloNode(GameState.initial());
  }

  @Test
  void shouldReturnUnexpandedRoot() {
    MonteCarloNode selected = search.select(root);

    assertSame(root, selected);
  }

  @Test
  void shouldTraverseFullyExpandedRoot() {
    expandAll(root);

    MonteCarloNode expected = root.getChildren().getFirst();

    MonteCarloNode selected = search.select(root);

    assertSame(expected, selected);
  }

  @Test
  void shouldTraverseMultipleLevels() {
    expandAll(root);

    MonteCarloNode child = root.getChildren().getFirst();
    expandAll(child);

    MonteCarloNode expected = child.getChildren().getFirst();

    MonteCarloNode selected = search.select(root);

    assertSame(expected, selected);
  }

  private void expandAll(MonteCarloNode node) {
    while (!node.isFullyExpanded()) {
      node.expand(ruleEngine, random);
    }
  }
}
