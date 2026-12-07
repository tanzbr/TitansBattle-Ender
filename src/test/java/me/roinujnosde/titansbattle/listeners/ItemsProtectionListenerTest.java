package me.roinujnosde.titansbattle.listeners;

import me.roinujnosde.titansbattle.BaseGame;
import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.games.FreeForAllGame;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ItemsProtectionListenerTest {

    @Test
    void cancelsEnderPearlUseDuringActiveFreeForAllDeathmatchCage() {
        Player player = mock(Player.class);
        ItemsProtectionListener listener = listenerFor(player, gameWithDeathmatchCageActive(true));
        PlayerInteractEvent event = interactEvent(player, Material.ENDER_PEARL);

        listener.on(event);

        assertEquals(Event.Result.DENY, event.useItemInHand());
    }

    @Test
    void cancelsChorusFruitConsumeDuringActiveFreeForAllDeathmatchCage() {
        Player player = mock(Player.class);
        ItemsProtectionListener listener = listenerFor(player, gameWithDeathmatchCageActive(true));
        PlayerItemConsumeEvent event = consumeEvent(player, Material.CHORUS_FRUIT);

        listener.on(event);

        assertTrue(event.isCancelled());
    }

    @Test
    void allowsEnderPearlAndChorusFruitWhenFreeForAllDeathmatchCageIsNotActive() {
        Player player = mock(Player.class);
        ItemsProtectionListener listener = listenerFor(player, gameWithDeathmatchCageActive(false));
        PlayerInteractEvent pearlEvent = interactEvent(player, Material.ENDER_PEARL);
        PlayerItemConsumeEvent chorusEvent = consumeEvent(player, Material.CHORUS_FRUIT);

        listener.on(pearlEvent);
        listener.on(chorusEvent);

        assertEquals(Event.Result.DEFAULT, pearlEvent.useItemInHand());
        assertFalse(chorusEvent.isCancelled());
    }

    @Test
    void cancelsExperienceBottleAndThrowablePotionsDuringLobby() {
        Player player = mock(Player.class);
        ItemsProtectionListener listener = listenerFor(player, lobbyGame(true));
        PlayerInteractEvent experienceBottleEvent = interactEvent(player, Material.EXPERIENCE_BOTTLE);
        PlayerInteractEvent splashPotionEvent = interactEvent(player, Material.SPLASH_POTION);
        PlayerInteractEvent lingeringPotionEvent = interactEvent(player, Material.LINGERING_POTION);

        listener.on(experienceBottleEvent);
        listener.on(splashPotionEvent);
        listener.on(lingeringPotionEvent);

        assertEquals(Event.Result.DENY, experienceBottleEvent.useItemInHand());
        assertEquals(Event.Result.DENY, splashPotionEvent.useItemInHand());
        assertEquals(Event.Result.DENY, lingeringPotionEvent.useItemInHand());
    }

    @Test
    void cancelsDrinkablePotionConsumeDuringLobby() {
        Player player = mock(Player.class);
        ItemsProtectionListener listener = listenerFor(player, lobbyGame(true));
        PlayerItemConsumeEvent event = consumeEvent(player, Material.POTION);

        listener.on(event);

        assertTrue(event.isCancelled());
    }

    private ItemsProtectionListener listenerFor(Player player, FreeForAllGame game) {
        TitansBattle plugin = mock(TitansBattle.class);
        when(plugin.getBaseGameFrom(player)).thenReturn(game);
        return new ItemsProtectionListener(plugin);
    }

    private ItemsProtectionListener listenerFor(Player player, BaseGame game) {
        TitansBattle plugin = mock(TitansBattle.class);
        when(plugin.getBaseGameFrom(player)).thenReturn(game);
        return new ItemsProtectionListener(plugin);
    }

    private FreeForAllGame gameWithDeathmatchCageActive(boolean active) {
        FreeForAllGame game = mock(FreeForAllGame.class);
        when(game.isDeathmatchCageActive()).thenReturn(active);
        return game;
    }

    private BaseGame lobbyGame(boolean active) {
        BaseGame game = mock(BaseGame.class);
        when(game.isLobby()).thenReturn(active);
        return game;
    }

    private PlayerInteractEvent interactEvent(Player player, Material material) {
        return new PlayerInteractEvent(
                player,
                Action.RIGHT_CLICK_AIR,
                item(material),
                null,
                BlockFace.SELF);
    }

    private PlayerItemConsumeEvent consumeEvent(Player player, Material material) {
        return new PlayerItemConsumeEvent(player, item(material));
    }

    private ItemStack item(Material material) {
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(material);
        when(item.clone()).thenReturn(item);
        return item;
    }
}
