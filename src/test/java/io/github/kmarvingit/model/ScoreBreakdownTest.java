package io.github.kmarvingit.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScoreBreakdownTest {

  @Test
  void shouldStoreScoringComponentsCorrectly() {
    // Arrange & Act
    ScoreBreakdown score = new ScoreBreakdown(1, 2, 3);

    // Assert
    assertThat(score.placementPoints()).isEqualTo(1);
    assertThat(score.fieldBonus()).isEqualTo(2);
    assertThat(score.adjacencyBonus()).isEqualTo(3);
  }

  @Test
  void shouldCalculateTotalScore() {
    // Arrange
    ScoreBreakdown score = new ScoreBreakdown(1, 2, 2);

    // Act
    int total = score.total();

    // Assert
    assertThat(total).isEqualTo(5);
  }

  @Test
  void shouldReturnOnlyPlacementPointsWhenNoBonusesApply() {
    // Arrange
    ScoreBreakdown score = new ScoreBreakdown(1, 0, 0);

    // Act & Assert
    assertThat(score.total()).isEqualTo(1);
  }

  @Test
  void shouldReturnZeroWhenAllComponentsAreZero() {
    // Arrange
    ScoreBreakdown score = new ScoreBreakdown(0, 0, 0);

    // Act & Assert
    assertThat(score.total()).isZero();
  }

  @Test
  void shouldIncludeFieldBonusInTotalScore() {
    // Arrange
    ScoreBreakdown score = new ScoreBreakdown(1, 2, 0);

    // Act & Assert
    assertThat(score.total()).isEqualTo(3);
  }

  @Test
  void shouldIncludeAdjacencyBonusInTotalScore() {
    // Arrange
    ScoreBreakdown score = new ScoreBreakdown(1, 0, 3);

    // Act & Assert
    assertThat(score.total()).isEqualTo(4);
  }

  @Test
  void shouldRejectNegativePlacementPoints() {
    // Act & Assert
    assertThatThrownBy(() -> new ScoreBreakdown(-1, 0, 0))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectNegativeFieldBonus() {
    // Act & Assert
    assertThatThrownBy(() -> new ScoreBreakdown(1, -1, 0))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectNegativeAdjacencyBonus() {
    // Act & Assert
    assertThatThrownBy(() -> new ScoreBreakdown(1, 0, -1))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
