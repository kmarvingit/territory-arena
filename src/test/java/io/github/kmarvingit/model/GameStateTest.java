package io.github.kmarvingit.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GameStateTest {

  private GameState gameState;

  @BeforeEach
  void setUp() {
    gameState = GameState.initial();
  }

  @Test
  void shouldCreateInitialGameState() {
    // Assert
    assertThat(gameState.board()).isNotNull();
    assertThat(gameState.activePlayer()).isEqualTo(Player.BLUE);
    assertThat(gameState.moveNumber()).isZero();
    assertThat(gameState.isFinished()).isFalse();
  }

  @Test
  void shouldInitializeBothPlayersCorrectly() {
    // Assert
    assertThat(gameState.blue()).isEqualTo(
        new PlayerState(Player.BLUE, 0, 12)
    );
    assertThat(gameState.orange()).isEqualTo(
        new PlayerState(Player.ORANGE, 0, 12)
    );
  }

  @Test
  void shouldInitializeEmptyBoard() {
    // Assert
    for (int row = 0; row < Board.SIZE; row++) {
      for (int col = 0; col < Board.SIZE; col++) {
        Position position = new Position(row, col);

        assertThat(gameState.board().playerAt(position))
            .as("Position %s should be empty", position)
            .isEmpty();
      }
    }
  }

  @Test
  void shouldReturnBluePlayerState() {
    // Act
    PlayerState result = gameState.playerState(Player.BLUE);

    // Assert
    assertThat(result).isEqualTo(gameState.blue());
  }

  @Test
  void shouldReturnOrangePlayerState() {
    // Act
    PlayerState result = gameState.playerState(Player.ORANGE);

    // Assert
    assertThat(result).isEqualTo(gameState.orange());
  }

  @Test
  void shouldReturnActivePlayerState() {
    // Act
    PlayerState result = gameState.activePlayerState();

    // Assert
    assertThat(result).isEqualTo(gameState.blue());
  }

  @Test
  void shouldReturnOrangeStateWhenOrangeIsActive() {
    // Arrange
    Board board = gameState.board()
        .withStone(new Position(0, 0), Player.BLUE);

    GameState state = new GameState(
        board,
        gameState.blue().useStone().addPoints(1),
        gameState.orange(),
        Player.ORANGE,
        1
    );

    // Act
    PlayerState result = state.activePlayerState();

    // Assert
    assertThat(result).isEqualTo(state.orange());
    assertThat(result.player()).isEqualTo(Player.ORANGE);
  }

  @Test
  void shouldNotBeFinishedWhenOnlyOnePlayerHasStonesLeft() {
    // Arrange
    GameState state = new GameState(
        gameState.board(),
        new PlayerState(Player.BLUE, 15, 0),
        new PlayerState(Player.ORANGE, 12, 1),
        Player.ORANGE,
        23
    );

    // Act & Assert
    assertThat(state.isFinished()).isFalse();
  }

  @Test
  void shouldBeFinishedWhenBothPlayersHaveNoStonesLeft() {
    // Arrange
    GameState state = new GameState(
        gameState.board(),
        new PlayerState(Player.BLUE, 15, 0),
        new PlayerState(Player.ORANGE, 18, 0),
        Player.BLUE,
        24
    );

    // Act & Assert
    assertThat(state.isFinished()).isTrue();
  }

  @Test
  void shouldRejectNullBoard() {
    // Act & Assert
    assertThatThrownBy(() -> new GameState(
        null,
        gameState.blue(),
        gameState.orange(),
        Player.BLUE,
        0
    )).isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullBluePlayerState() {
    // Act & Assert
    assertThatThrownBy(() -> new GameState(
        gameState.board(),
        null,
        gameState.orange(),
        Player.BLUE,
        0
    )).isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullOrangePlayerState() {
    // Act & Assert
    assertThatThrownBy(() -> new GameState(
        gameState.board(),
        gameState.blue(),
        null,
        Player.BLUE,
        0
    )).isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullActivePlayer() {
    // Act & Assert
    assertThatThrownBy(() -> new GameState(
        gameState.board(),
        gameState.blue(),
        gameState.orange(),
        null,
        0
    )).isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNullPlayerLookup() {
    // Act & Assert
    assertThatThrownBy(() -> gameState.playerState(null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldRejectNegativeMoveNumber() {
    // Act & Assert
    assertThatThrownBy(() -> new GameState(
        gameState.board(),
        gameState.blue(),
        gameState.orange(),
        Player.BLUE,
        -1
    )).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectMoveNumberExceedingMaximum() {
    // Act & Assert
    assertThatThrownBy(() -> new GameState(
        gameState.board(),
        gameState.blue(),
        gameState.orange(),
        Player.BLUE,
        25
    )).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectInvalidBluePlayerAssignment() {
    // Act & Assert
    assertThatThrownBy(() -> new GameState(
        gameState.board(),
        gameState.orange(),
        gameState.orange(),
        Player.BLUE,
        0
    )).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectInvalidOrangePlayerAssignment() {
    // Act & Assert
    assertThatThrownBy(() -> new GameState(
        gameState.board(),
        gameState.blue(),
        gameState.blue(),
        Player.BLUE,
        0
    )).isInstanceOf(IllegalArgumentException.class);
  }
}
