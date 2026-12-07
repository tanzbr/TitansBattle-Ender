package me.roinujnosde.titansbattle.listeners;

import me.roinujnosde.titansbattle.BaseGame;
import me.roinujnosde.titansbattle.BaseGameConfiguration;
import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.clans.ClanSelectMenu;
import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import me.roinujnosde.titansbattle.clans.SelectedClanStore;
import me.roinujnosde.titansbattle.events.PlayerJoinGameEvent;
import me.roinujnosde.titansbattle.managers.ConfigManager;
import me.roinujnosde.titansbattle.types.Group;
import me.roinujnosde.titansbattle.types.GroupData;
import me.roinujnosde.titansbattle.types.SelectedClanGroup;
import me.roinujnosde.titansbattle.types.Warrior;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JoinGameListenerTest {

    private TitansBattle previousInstance;

    @AfterEach
    void restorePluginInstance() {
        setPluginInstance(previousInstance);
    }

    @Test
    void allowsPlayerWithItemsWhenWorldSkipsEmptyInventoryCheck() {
        JoinGameListener listener = new JoinGameListener(pluginWithSkippedWorlds(List.of("spawn")));
        PlayerJoinGameEvent event = joinEvent(true, "spawn", true);

        listener.inventoryCheck(event);

        assertFalse(event.isCancelled());
    }

    @Test
    void cancelsPlayerWithItemsWhenWorldIsNotConfiguredToSkipEmptyInventoryCheck() {
        JoinGameListener listener = new JoinGameListener(pluginWithSkippedWorlds(List.of("spawn")));
        PlayerJoinGameEvent event = joinEvent(true, "world", true);

        listener.inventoryCheck(event);

        assertTrue(event.isCancelled());
    }

    @Test
    void emptySkippedWorldListPreservesInventoryCheck() {
        JoinGameListener listener = new JoinGameListener(pluginWithSkippedWorlds(Collections.emptyList()));
        PlayerJoinGameEvent event = joinEvent(true, "spawn", true);

        listener.inventoryCheck(event);

        assertTrue(event.isCancelled());
    }

    @Test
    void groupModeCancelsJoinWhenWarriorHasNoGroup() {
        JoinGameListener listener = new JoinGameListener(pluginWithSkippedWorlds(Collections.emptyList()));
        PlayerJoinGameEvent event = groupModeJoinEvent(null);

        listener.groupMode(event);

        assertTrue(event.isCancelled());
    }

    @Test
    void groupModeOpensClanSelectMenuWhenWarriorHasNoGroup() {
        ClanSelectMenu menu = mock(ClanSelectMenu.class);
        TitansBattle plugin = pluginWithClanMenu(menu);
        JoinGameListener listener = new JoinGameListener(plugin);
        Player player = mock(Player.class);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.isOnline()).thenReturn(true);
        PlayerJoinGameEvent event = groupModeJoinEvent(null, player);

        listener.groupMode(event);

        assertTrue(event.isCancelled());
        verify(player).closeInventory();
        verify(menu).open(player);
    }

    @Test
    void groupModeAllowsJoinWhenWarriorHasGroup() {
        JoinGameListener listener = new JoinGameListener(pluginWithSkippedWorlds(Collections.emptyList()));
        Group group = mock(Group.class);
        PlayerJoinGameEvent event = groupModeJoinEvent(group);

        listener.groupMode(event);

        assertFalse(event.isCancelled());
    }

    @Test
    void duplicateClanTagCancelsJoinForSameTagAcrossInstances() {
        JoinGameListener listener = new JoinGameListener(pluginWithSkippedWorlds(Collections.emptyList()));
        SelectedClanGroup survival = selectedClanGroup("survival", 1L, "sv");
        SelectedClanGroup oneblock = selectedClanGroup("oneblock", 1L, "sv");
        PlayerJoinGameEvent event = groupModeJoinEvent(oneblock, Map.of(survival, 1));

        listener.duplicateClanTag(event);

        assertTrue(event.isCancelled());
    }

    @Test
    void duplicateClanTagAllowsJoinForSameGroup() {
        JoinGameListener listener = new JoinGameListener(pluginWithSkippedWorlds(Collections.emptyList()));
        SelectedClanGroup survival = selectedClanGroup("survival", 1L, "sv");
        PlayerJoinGameEvent event = groupModeJoinEvent(survival, Map.of(survival, 1));

        listener.duplicateClanTag(event);

        assertFalse(event.isCancelled());
    }

    private TitansBattle pluginWithSkippedWorlds(List<String> skippedWorlds) {
        TitansBattle plugin = mock(TitansBattle.class);
        ConfigManager configManager = mock(ConfigManager.class);
        when(configManager.isDebug()).thenReturn(false);
        when(configManager.getSkipEmptyInventoryCheckWorlds()).thenReturn(skippedWorlds);
        when(plugin.getConfigManager()).thenReturn(configManager);
        when(plugin.getClanSelectMenu()).thenReturn(null);
        when(plugin.getLangComponent(eq("not_in_a_group"), any(BaseGame.class)))
                .thenReturn(net.kyori.adventure.text.Component.text("select clan"));
        when(plugin.getLangComponent(eq("duplicate-clan-tag"), any(BaseGame.class), any()))
                .thenReturn(net.kyori.adventure.text.Component.text("duplicate tag"));
        previousInstance = getPluginInstance();
        setPluginInstance(plugin);
        return plugin;
    }

    private TitansBattle pluginWithClanMenu(ClanSelectMenu menu) {
        TitansBattle plugin = pluginWithSkippedWorlds(Collections.emptyList());
        when(plugin.getClanSelectMenu()).thenReturn(menu);
        Server server = mock(Server.class);
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        when(plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(scheduler);
        doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(1);
            runnable.run();
            return null;
        }).when(scheduler).runTask(eq(plugin), any(Runnable.class));
        return plugin;
    }

    private PlayerJoinGameEvent groupModeJoinEvent(Group group) {
        return groupModeJoinEvent(group, player("world", false));
    }

    private PlayerJoinGameEvent groupModeJoinEvent(Group group, Player player) {
        return groupModeJoinEvent(group, player, Collections.emptyMap());
    }

    private PlayerJoinGameEvent groupModeJoinEvent(Group group, Map<Group, Integer> participants) {
        return groupModeJoinEvent(group, player("world", false), participants);
    }

    private PlayerJoinGameEvent groupModeJoinEvent(Group group, Player player, Map<Group, Integer> participants) {
        BaseGame game = mock(BaseGame.class);
        BaseGameConfiguration config = mock(BaseGameConfiguration.class);
        Warrior warrior = mock(Warrior.class);
        when(config.isGroupMode()).thenReturn(true);
        when(game.getConfig()).thenReturn(config);
        when(game.getGroupParticipants()).thenReturn(participants);
        when(warrior.getGroup()).thenReturn(group);
        return new PlayerJoinGameEvent(warrior, player, game);
    }

    private SelectedClanGroup selectedClanGroup(String groupId, long clanId, String tag) {
        RemoteClanRef ref = new RemoteClanRef(groupId, clanId, tag, tag, tag, groupId);
        return new SelectedClanGroup(ref, new GroupData(), mock(SelectedClanStore.class));
    }

    private PlayerJoinGameEvent joinEvent(boolean useKits, String worldName, boolean inventoryHasItems) {
        BaseGame game = mock(BaseGame.class);
        BaseGameConfiguration config = mock(BaseGameConfiguration.class);
        when(config.isUseKits()).thenReturn(useKits);
        when(game.getConfig()).thenReturn(config);
        return new PlayerJoinGameEvent(mock(Warrior.class), player(worldName, inventoryHasItems), game);
    }

    private Player player(String worldName, boolean inventoryHasItems) {
        Player player = mock(Player.class);
        PlayerInventory inventory = mock(PlayerInventory.class);
        World world = mock(World.class);
        when(world.getName()).thenReturn(worldName);
        when(player.getWorld()).thenReturn(world);
        when(player.getInventory()).thenReturn(inventory);
        when(inventory.getArmorContents()).thenReturn(new ItemStack[0]);
        ItemStack[] contents = inventoryHasItems
                ? new ItemStack[] { item(Material.STONE) }
                : new ItemStack[0];
        when(inventory.getContents()).thenReturn(contents);
        return player;
    }

    private ItemStack item(Material material) {
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(material);
        return item;
    }

    private TitansBattle getPluginInstance() {
        try {
            Field field = TitansBattle.class.getDeclaredField("instance");
            field.setAccessible(true);
            return (TitansBattle) field.get(null);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void setPluginInstance(TitansBattle plugin) {
        try {
            Field field = TitansBattle.class.getDeclaredField("instance");
            field.setAccessible(true);
            field.set(null, plugin);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
