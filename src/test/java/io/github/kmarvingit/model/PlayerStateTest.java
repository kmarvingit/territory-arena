package io.github.kmarvingit.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlayerStateTest {

  private PlayerState playerState;

  @BeforeEach
  void setUp() {
    playerState = PlayerState.initial(Player.BLUE);
  }

  @Test
  void shouldCreateInitialPlayerState() {
    // Assert
    assertThat(playerState.player()).isEqualTo(Player.BLUE);
    assertThat(playerState.score()).isZero();
    assertThat(playerState.remainingStones()).isEqualTo(12);
  }

  @Test
  void shouldAddPoints() {
    // Act
    PlayerState result = playerState.addPoints(5);

    // Assert
    assertThat(result.score()).isEqualTo(5);
    assertThat(result.remainingStones()).isEqualTo(12);
    assertThat(result.player()).isEqualTo(Player.BLUE);
  }

  @Test
  void shouldAccumulatePoints() {
    // Act
    PlayerState result = playerState.addPoints(3).addPoints(5);

    // Assert
    assertThat(result.score()).isEqualTo(8);
  }

  @Test
  void shouldUseStone() {
    // Act
    PlayerState result = playerState.useStone();

    // Assert
    assertThat(result.remainingStones()).isEqualTo(11);
    assertThat(result.score()).isZero();
    assertThat(result.player()).isEqualTo(Player.BLUE);
  }

  @Test
  void shouldHaveStonesLeftInitially() {
    // Assert
    assertThat(playerState.hasStonesLeft()).isTrue();
  }

  @Test
  void shouldHaveNoStonesLeftWhenEmpty() {
    // Arrange
    PlayerState empty = new PlayerState(Player.BLUE, 0, 0);

    // Act & Assert
    assertThat(empty.hasStonesLeft()).isFalse();
  }

  @Test
  void shouldRejectUsingStoneWhenNoStonesAreLeft() {
    // Arrange
    PlayerState empty = new PlayerState(Player.BLUE, 0, 0);

    // Act & Assert
    assertThatThrownBy(empty::useStone)
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void shouldRejectNegativePoints() {
    // Act & Assert
    assertThatThrownBy(() -> playerState.addPoints(-1))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectNegativeScore() {
    // Act & Assert
    assertThatThrownBy(() -> new PlayerState(Player.BLUE, -1, 12))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectNegativeRemainingStones() {
    // Act & Assert
    assertThatThrownBy(() -> new PlayerState(Player.BLUE, 0, -1))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectTooManyStones() {
    // Act & Assert
    assertThatThrownBy(() -> new PlayerState(Player.BLUE, 0, 13))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldRejectNullPlayer() {
    // Act & Assert
    assertThatThrownBy(() -> new PlayerState(null, 0, 12))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void shouldNotModifyOriginalStateWhenAddingPoints() {
    // Act
    PlayerState result = playerState.addPoints(5);

    // Assert
    assertThat(playerState.score()).isZero();
    assertThat(result.score()).isEqualTo(5);
    assertThat(result).isNotSameAs(playerState);
  }

  @Test
  void shouldNotModifyOriginalStateWhenUsingStone() {
    // Act
    PlayerState result = playerState.useStone();

    // Assert
    assertThat(playerState.remainingStones()).isEqualTo(12);
    assertThat(result.remainingStones()).isEqualTo(11);
    assertThat(result).isNotSameAs(playerState);
  }
}
