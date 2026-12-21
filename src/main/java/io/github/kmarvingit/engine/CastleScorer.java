package io.github.kmarvingit.engine;


import io.github.kmarvingit.model.Board;
import io.github.kmarvingit.model.Player;
import io.github.kmarvingit.model.Position;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;

public final class CastleScorer {

  public static final int CASTLE_BONUS = 3;

  private CastleScorer() {
  }

  public static Optional<Player> determineOwner(Board board) {
    Map<Player, Integer> playerAroundCastle = new EnumMap<>(Player.class);

    for (Position position : board.neighbours(Board.CASTLE_POSITION)) {
      board.playerAt(position).ifPresent(player ->
          playerAroundCastle.merge(player, 1, Integer::sum)
      );
    }

    int blueCount = playerAroundCastle.getOrDefault(Player.BLUE, 0);
    int orangeCount = playerAroundCastle.getOrDefault(Player.ORANGE, 0);

    if (blueCount == orangeCount) return Optional.empty();
    return blueCount > orangeCount ? Optional.of(Player.BLUE) : Optional.of(Player.ORANGE);
  }
}
