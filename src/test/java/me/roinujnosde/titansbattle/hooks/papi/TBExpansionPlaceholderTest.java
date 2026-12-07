package me.roinujnosde.titansbattle.hooks.papi;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import me.roinujnosde.titansbattle.clans.SelectedClanStore;
import me.roinujnosde.titansbattle.games.Game;
import me.roinujnosde.titansbattle.managers.ConfigManager;
import me.roinujnosde.titansbattle.managers.DatabaseManager;
import me.roinujnosde.titansbattle.managers.GameManager;
import me.roinujnosde.titansbattle.types.Event;
import me.roinujnosde.titansbattle.types.Group;
import me.roinujnosde.titansbattle.types.Warrior;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TBExpansionPlaceholderTest {

    @Test
    void gladiadorPlaceholdersShowRunningEventState() {
        Game game = mock(Game.class);
        when(game.getParticipants()).thenReturn(Collections.nCopies(3, mock(Warrior.class)));
        when(game.isBattle()).thenReturn(true);

        TBExpansion expansion = expansionWith(Optional.of(game), Collections.emptyList());

        assertEquals("<yellow>3 jogadores", expansion.onRequest(null, "gladiador_next"));
        assertEquals("\u1d07\u1d0d \u1d00\u0274\u1d05\u1d00\u1d0d\u1d07\u0274\u1d1b\u1d0f",
                expansion.onRequest(null, "gladiador_status"));
    }

    @Test
    void gladiadorStatusIsEmptyWithoutRunningEvent() {
        TBExpansion expansion = expansionWith(Optional.empty(), Collections.emptyList());

        assertEquals("", expansion.onRequest(null, "gladiador_status"));
    }

    @Test
    void gladiadorStatusShowsStartingWhenBattleIsNotActive() {
        Game game = mock(Game.class);

        assertEquals("\u026a\u0274\u026a\u1d04\u026a\u1d00\u0274\u1d05\u1d0f", TBExpansion.getGladiadorStatus(game));
    }

    @Test
    void gladiadorStatusShowsInProgressWhenBattleIsActive() {
        Game game = mock(Game.class);
        when(game.isBattle()).thenReturn(true);

        assertEquals("\u1d07\u1d0d \u1d00\u0274\u1d05\u1d00\u1d0d\u1d07\u0274\u1d1b\u1d0f", TBExpansion.getGladiadorStatus(game));
    }

    @Test
    void gladiadorNextUsesNearestScheduledEventAndFormatsDuration() {
        TBExpansion expansion = expansionWith(Optional.empty(), List.of(
                event("MiniGlad-Nethpot", 10_930_000L),
                event("Gladiador-Nethpot", 10_930_000L),
                event("gladiador-cpvp", 18_000_000L)));

        assertEquals("<gray>Próximo em 3h 2m 10s", expansion.onRequest(null, "gladiador_next"));
    }

    @Test
    void gladiadorNextUsesMiniGladWhenItIsTheNextScheduledEvent() {
        TBExpansion expansion = expansionWith(Optional.empty(), List.of(
                event("MiniGlad-Maces", 10_000L),
                event("Gladiador-SMP", 97L * 60L * 60L * 1000L)));

        assertEquals("<gray>Próximo em 10s", expansion.onRequest(null, "gladiador_next"));
    }

    @Test
    void gladiadorNextOmitsZeroHourAndMinuteButKeepsSeconds() {
        TBExpansion expansion = expansionWith(Optional.empty(), List.of(event("gladiador", 10_000L)));

        assertEquals("<gray>Próximo em 10s", expansion.onRequest(null, "gladiador_next"));
    }

    @Test
    void gladiadorNextIsEmptyWhenNoEventIsScheduled() {
        TBExpansion expansion = expansionWith(Optional.empty(), Collections.emptyList());

        assertEquals("", expansion.onRequest(null, "gladiador_next"));
    }

    @Test
    void selectedClanPlaceholdersReturnValidatedRefFields() {
        UUID uuid = UUID.randomUUID();
        OfflinePlayer player = mock(OfflinePlayer.class);
        when(player.getUniqueId()).thenReturn(uuid);

        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "svTag", "&6sv", "SurvClan", "Survival");
        SelectedClanStore store = mock(SelectedClanStore.class);
        when(store.getValidated(uuid)).thenReturn(Optional.of(ref));

        TBExpansion expansion = expansionWith(Optional.empty(), Collections.emptyList(), Optional.of(store));

        assertEquals("SurvClan", expansion.onRequest(player, "selected_clan_name"));
        assertEquals("svTag", expansion.onRequest(player, "selected_clan_tag"));
        assertEquals("&6sv", expansion.onRequest(player, "selected_clan_color_tag"));
        assertEquals("Survival", expansion.onRequest(player, "selected_clan_group"));
    }

    @Test
    void selectedClanPlaceholdersAreEmptyWithoutValidatedSelection() {
        UUID uuid = UUID.randomUUID();
        OfflinePlayer player = mock(OfflinePlayer.class);
        when(player.getUniqueId()).thenReturn(uuid);

        SelectedClanStore store = mock(SelectedClanStore.class);
        when(store.getValidated(uuid)).thenReturn(Optional.empty());

        TBExpansion expansion = expansionWith(Optional.empty(), Collections.emptyList(), Optional.of(store));

        assertEquals("", expansion.onRequest(player, "selected_clan_name"));
        assertEquals("", expansion.onRequest(player, "selected_clan_tag"));
        assertEquals("", expansion.onRequest(player, "selected_clan_color_tag"));
        assertEquals("", expansion.onRequest(player, "selected_clan_group"));
    }

    @Test
    void selectedClanPlaceholdersAreEmptyWhenStoreUnavailable() {
        OfflinePlayer player = mock(OfflinePlayer.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());

        TBExpansion expansion = expansionWith(Optional.empty(), Collections.emptyList(), Optional.empty());

        assertEquals("", expansion.onRequest(player, "selected_clan_name"));
    }

    @Test
    void playerGroupNamePrefersSelectedClanName() {
        UUID uuid = UUID.randomUUID();
        OfflinePlayer player = mock(OfflinePlayer.class);
        when(player.getUniqueId()).thenReturn(uuid);

        RemoteClanRef ref = new RemoteClanRef("survival", 1L, "sv", "sv", "SelectedName", "Survival");
        SelectedClanStore store = mock(SelectedClanStore.class);
        when(store.getValidated(uuid)).thenReturn(Optional.of(ref));

        Group warriorGroup = mock(Group.class);
        when(warriorGroup.getName()).thenReturn("WarriorGroupName");

        Warrior warrior = mock(Warrior.class);
        when(warrior.getGroup()).thenReturn(warriorGroup);

        DatabaseManager databaseManager = mock(DatabaseManager.class);
        when(databaseManager.getWarrior(player)).thenReturn(warrior);

        Game game = mock(Game.class);
        when(game.isParticipant(warrior)).thenReturn(true);
        when(game.getCasualties()).thenReturn(Collections.emptyList());
        when(game.getCasualtiesWatching()).thenReturn(Collections.emptySet());

        TBExpansion expansion = expansionWith(Optional.of(game), Collections.emptyList(), Optional.of(store),
                databaseManager);

        assertEquals("SelectedName", expansion.onRequest(player, "player_group_name"));
    }

    @Test
    void playerGroupNameFallsBackToWarriorGroupWithoutStore() {
        UUID uuid = UUID.randomUUID();
        OfflinePlayer player = mock(OfflinePlayer.class);
        when(player.getUniqueId()).thenReturn(uuid);

        Group warriorGroup = mock(Group.class);
        when(warriorGroup.getName()).thenReturn("WarriorGroupName");

        Warrior warrior = mock(Warrior.class);
        when(warrior.getGroup()).thenReturn(warriorGroup);

        DatabaseManager databaseManager = mock(DatabaseManager.class);
        when(databaseManager.getWarrior(player)).thenReturn(warrior);

        Game game = mock(Game.class);
        when(game.isParticipant(warrior)).thenReturn(true);
        when(game.getCasualties()).thenReturn(Collections.emptyList());
        when(game.getCasualtiesWatching()).thenReturn(Collections.emptySet());

        TBExpansion expansion = expansionWith(Optional.of(game), Collections.emptyList(), Optional.empty(),
                databaseManager);

        assertEquals("WarriorGroupName", expansion.onRequest(player, "player_group_name"));
    }

    private static TBExpansion expansionWith(Optional<Game> currentGame, List<Event> events) {
        return expansionWith(currentGame, events, Optional.empty());
    }

    private static TBExpansion expansionWith(Optional<Game> currentGame, List<Event> events,
                                             Optional<SelectedClanStore> store) {
        return expansionWith(currentGame, events, store, null);
    }

    private static TBExpansion expansionWith(Optional<Game> currentGame, List<Event> events,
                                             Optional<SelectedClanStore> store,
                                             DatabaseManager databaseManager) {
        TitansBattle plugin = mock(TitansBattle.class);
        GameManager gameManager = mock(GameManager.class);
        ConfigManager configManager = new ConfigManager();
        configManager.getEvents().addAll(events);

        when(plugin.getGameManager()).thenReturn(gameManager);
        when(plugin.getConfigManager()).thenReturn(configManager);
        when(plugin.getSelectedClanStore()).thenReturn(store);
        when(gameManager.getCurrentGame()).thenReturn(currentGame);
        DatabaseManager db = databaseManager != null ? databaseManager : mock(DatabaseManager.class);
        if (databaseManager == null) {
            when(db.getWarrior(org.mockito.ArgumentMatchers.<OfflinePlayer>any())).thenReturn(mock(Warrior.class));
        }
        when(plugin.getDatabaseManager()).thenReturn(db);

        return new TBExpansion(plugin);
    }

    private static Event event(String gameName, long delay) {
        return new Event(gameName, Event.Frequency.DAILY, 0, 0, 0) {
            @Override
            public long getDelay() {
                return delay;
            }
        };
    }
}
