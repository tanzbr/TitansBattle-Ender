package me.roinujnosde.titansbattle.events;

import me.roinujnosde.titansbattle.BaseGame;
import me.roinujnosde.titansbattle.types.Group;
import me.roinujnosde.titansbattle.types.Warrior;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class PlayerJoinGameEventTest {

    @Test
    void normalJoinIsNotLateJoin() {
        PlayerJoinGameEvent event = new PlayerJoinGameEvent(
                mock(Warrior.class),
                mock(Player.class),
                mock(BaseGame.class));

        assertFalse(event.isLateJoin());
    }

    @Test
    void lateJoinConstructorMarksEventAsLateJoin() {
        PlayerJoinGameEvent event = new PlayerJoinGameEvent(
                mock(Warrior.class),
                mock(Player.class),
                mock(BaseGame.class),
                true);

        assertTrue(event.isLateJoin());
    }
}
