package io.github.kmarvingit.ai;

import io.github.kmarvingit.model.GameState;
import io.github.kmarvingit.model.Move;

import java.util.Optional;

public interface Bot {

  Optional<Move> chooseMove(GameState state);
}
