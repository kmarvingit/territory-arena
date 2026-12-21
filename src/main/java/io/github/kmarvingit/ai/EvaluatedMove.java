package io.github.kmarvingit.ai;

import io.github.kmarvingit.model.Move;
import io.github.kmarvingit.model.ScoreBreakdown;

import java.util.Objects;

/**
 * Represents a legal move and its evaluation.
 *
 * @param move the evaluated move
 * @param breakdown the individual scoring components
 * @param scoreGain the actual score gained, including any endgame bonus
 */
public record EvaluatedMove(
    Move move,
    ScoreBreakdown breakdown,
    int scoreGain
) {

  public EvaluatedMove {
    Objects.requireNonNull(move, "Move must not be null");
    Objects.requireNonNull(breakdown, "Score breakdown must not be null");

    if (scoreGain < 0) {
      throw new IllegalArgumentException("Score gain must not be negative");
    }
  }
}