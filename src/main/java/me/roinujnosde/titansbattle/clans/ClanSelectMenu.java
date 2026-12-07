package me.roinujnosde.titansbattle.clans;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.types.Group;
import me.roinujnosde.titansbattle.types.SelectedClanGroup;
import me.roinujnosde.titansbattle.util.MessageUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class ClanSelectMenu {

    public static final int INVENTORY_SIZE = 27;

    private final TitansBattle plugin;
    private final @Nullable ClanInstanceRegistry injectedRegistry;
    private final SelectedClanStore store;

    public ClanSelectMenu(@NotNull TitansBattle plugin,
                          @Nullable ClanInstanceRegistry registry,
                          @NotNull SelectedClanStore store) {
        this.plugin = plugin;
        this.injectedRegistry = registry;
        this.store = store;
    }

    public static @NotNull Map<Integer, RemoteClanRef> mapSlots(@NotNull List<RemoteClanRef> clans) {
        Map<Integer, RemoteClanRef> slots = new LinkedHashMap<>();
        int slot = 0;
        for (RemoteClanRef clan : clans) {
            if (slot >= INVENTORY_SIZE) {
                break;
            }
            slots.put(slot++, clan);
        }
        return slots;
    }

    public static @NotNull String buildPlainLabel(@NotNull RemoteClanRef ref) {
        String tag = stripTag(ref);
        return "[" + ref.getInstanceDisplayName() + "] " + tag;
    }

    public static @NotNull String buildPlainLabel(@NotNull Group group) {
        if (group instanceof SelectedClanGroup selectedClanGroup) {
            return buildPlainLabel(selectedClanGroup.getRemoteClanRef());
        }
        return group.getUniqueName();
    }

    public static @NotNull String buildDisplayName(@NotNull RemoteClanRef ref) {
        String tag = stripTag(ref);
        return ChatColor.translateAlternateColorCodes('&',
                "&a[" + ref.getInstanceDisplayName() + "] &f" + tag);
    }

    private static @NotNull String stripTag(@NotNull RemoteClanRef ref) {
        return ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', ref.getColorTag()));
    }

    public void open(@NotNull Player player) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            ClanInstanceRegistry registry = resolveRegistry();
            if (registry == null) {
                Bukkit.getScheduler().runTask(plugin,
                        () -> player.sendMessage(plugin.getLangComponent("clan-select-unavailable")));
                return;
            }
            List<RemoteClanRef> clans = registry.listClans(player.getUniqueId());
            Bukkit.getScheduler().runTask(plugin, () -> openInventory(player, clans));
        });
    }

    public @NotNull SelectedClanStore getStore() {
        return store;
    }

    private void openInventory(@NotNull Player player, @NotNull List<RemoteClanRef> clans) {
        if (!player.isOnline()) {
            return;
        }
        if (clans.isEmpty()) {
            player.sendMessage(plugin.getLangComponent("clan-select-empty"));
            return;
        }
        if (clans.size() == 1) {
            RemoteClanRef clan = clans.get(0);
            Optional<RemoteClanRef> current = store.get(player.getUniqueId());
            if (current.filter(clan::equals).isEmpty()) {
                store.set(player.getUniqueId(), clan);
                player.sendMessage(plugin.getLangComponent("clan-select-selected", clan.getName(), clan.getTag()));
            }
            ClanJoinContinuationService.tryCompleteJoin(plugin, player);
            return;
        }
        Optional<RemoteClanRef> selected = store.getValidated(player.getUniqueId());
        Map<Integer, RemoteClanRef> slotMap = mapSlots(clans);
        Holder holder = new Holder(player.getUniqueId(), slotMap);
        Inventory inventory = Bukkit.createInventory(holder, INVENTORY_SIZE,
                plugin.getLangComponent("clan-select-title"));
        holder.setInventory(inventory);
        for (Map.Entry<Integer, RemoteClanRef> entry : slotMap.entrySet()) {
            inventory.setItem(entry.getKey(), createClanItem(entry.getValue(), selected));
        }
        player.openInventory(inventory);
    }

    private @Nullable ClanInstanceRegistry resolveRegistry() {
        if (injectedRegistry != null) {
            return injectedRegistry;
        }
        if (plugin.getConfigManager().getClanInstances().isEmpty()) {
            return null;
        }
        return ClanInstanceRegistry.create(plugin.getConfigManager().getClanInstances(), plugin.getLogger());
    }

    private @NotNull ItemStack createClanItem(@NotNull RemoteClanRef ref,
                                              @NotNull Optional<RemoteClanRef> selected) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.displayName(MessageUtil.parse(buildDisplayName(ref)));
        List<Component> lore = new ArrayList<>();
        lore.add(MessageUtil.parse("&7" + ref.getName()));
        lore.add(MessageUtil.parse("&8" + ref.getGroupId()));
        if (selected.isPresent() && selected.get().equals(ref)) {
            lore.add(plugin.getLangComponent("clan-select-selected-marker"));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public static final class Holder implements InventoryHolder {

        private final UUID playerUuid;
        private final Map<Integer, RemoteClanRef> slotMap;
        private Inventory inventory;

        Holder(@NotNull UUID playerUuid, @NotNull Map<Integer, RemoteClanRef> slotMap) {
            this.playerUuid = playerUuid;
            this.slotMap = slotMap;
        }

        void setInventory(@NotNull Inventory inventory) {
            this.inventory = inventory;
        }

        public @NotNull UUID getPlayerUuid() {
            return playerUuid;
        }

        public @Nullable RemoteClanRef getClanAt(int slot) {
            return slotMap.get(slot);
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }
}
