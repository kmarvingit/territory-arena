package io.github.kmarvingit.ai;

import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.Position;
import io.github.kmarvingit.model.ScoreBreakdown;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EvaluatedMoveTest {

  private Move move;
  private ScoreBreakdown breakdown;

  @BeforeEach
  void setUp() {
    move = new Move(Player.BLUE, new Position(1, 1));
    breakdown = new ScoreBreakdown(1, 2, 2);
  }

  @Test
  void shouldCreateValidEvaluatedMove() {
    // Arrange & Act
    EvaluatedMove evaluatedMove = new EvaluatedMove(move, breakdown, 5);

    // Assert
    assertThat(evaluatedMove.move()).isEqualTo(move);
    assertThat(evaluatedMove.breakdown()).isEqualTo(breakdown);
    assertThat(evaluatedMove.scoreGain()).isEqualTo(5);
  }

  @Test
  void shouldAllowScoreGainEqualToBreakdownTotal() {
    // Arrange & Act
    EvaluatedMove evaluatedMove = new EvaluatedMove(
        move,
        breakdown,
        breakdown.total()
    );

    // Assert
    assertThat(evaluatedMove.scoreGain())
        .isEqualTo(evaluatedMove.breakdown().total());
  }

  @Test
  void shouldAllowScoreGainIncludingCastleBonus() {
    // Arrange
    int scoreGain = breakdown.total() + 3;

    // Act
    EvaluatedMove evaluatedMove = new EvaluatedMove(
        move,
        breakdown,
        scoreGain
    );

    // Assert
    assertThat(evaluatedMove.breakdown().total()).isEqualTo(5);
    assertThat(evaluatedMove.scoreGain()).isEqualTo(8);
  }

  @Test
  void shouldAllowZeroScoreGain() {
    // Arrange
    ScoreBreakdown emptyBreakdown = new ScoreBreakdown(0, 0, 0);

    // Act
    EvaluatedMove evaluatedMove = new EvaluatedMove(
        move,
        emptyBreakdown,
        0
    );

    // Assert
    assertThat(evaluatedMove.scoreGain()).isZero();
  }

  @Test
  void shouldRejectNullMove() {
    // Act & Assert
    assertThatThrownBy(() -> new EvaluatedMove(null, breakdown, 5))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullScoreBreakdown() {
    // Act & Assert
    assertThatThrownBy(() -> new EvaluatedMove(move, null, 5))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNegativeScoreGain() {
    // Act & Assert
    assertThatThrownBy(() -> new EvaluatedMove(move, breakdown, -1))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldConsiderIdenticalEvaluatedMovesEqual() {
    // Arrange
    EvaluatedMove first = new EvaluatedMove(move, breakdown, 5);

    EvaluatedMove second = new EvaluatedMove(
        new Move(Player.BLUE, new Position(1, 1)),
        new ScoreBreakdown(1, 2, 2),
        5
    );

    // Assert
    assertThat(first).isEqualTo(second);
    assertThat(first.hashCode()).isEqualTo(second.hashCode());
  }
}
