package me.roinujnosde.titansbattle.managers;

import me.roinujnosde.titansbattle.TitansBattle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

/**
 * Manages clan-lock logic: prevents players from participating in events
 * under a different clan within 72 hours of their last participation.
 */
public class ClanLockManager {

    private static final long LOCK_DURATION_MS = 72L * 60 * 60 * 1000; // 72 hours

    private final TitansBattle plugin;
    private final DatabaseManager databaseManager;

    public ClanLockManager(@NotNull TitansBattle plugin, @NotNull DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
    }

    /**
     * Creates the tb_clan_history table if it does not exist.
     * Must be called from {@link DatabaseManager#setup()}.
     */
    public void setup() {
        String sql = "CREATE TABLE IF NOT EXISTS tb_clan_history ("
                + "uuid VARCHAR(255) NOT NULL,"
                + " clan_id VARCHAR(255) NOT NULL,"
                + " timestamp BIGINT NOT NULL);";
        try (Statement statement = getConnection().createStatement()) {
            statement.execute(sql);
        } catch (SQLException ex) {
            plugin.debug("Error while creating tb_clan_history table: " + ex.getMessage(), false);
        }
    }

    /**
     * Records that the player participated in an event with the given clan.
     *
     * @param playerUuid UUID of the player
     * @param clanId     unique ID of the clan
     */
    public void recordParticipation(@NotNull UUID playerUuid, @NotNull String clanId) {
        String sql = "INSERT INTO tb_clan_history (uuid, clan_id, timestamp) VALUES (?, ?, ?);";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, playerUuid.toString());
            statement.setString(2, clanId);
            statement.setLong(3, System.currentTimeMillis());
            statement.execute();
        } catch (SQLException ex) {
            plugin.debug("Error while recording clan participation: " + ex.getMessage(), false);
        }
    }

    /**
     * Returns {@code true} if the player has participated in an event under a
     * different clan within the last 72 hours.
     *
     * @param playerUuid    UUID of the player
     * @param currentClanId the clan the player currently belongs to
     * @return true if the player is blocked from joining under a different clan
     */
    public boolean isBlocked(@NotNull UUID playerUuid, @NotNull String currentClanId) {
        String lastClanId = getLastClanId(playerUuid);
        if (lastClanId == null) {
            return false;
        }
        // Same clan – never blocked
        if (lastClanId.equalsIgnoreCase(currentClanId)) {
            return false;
        }
        // Different clan – blocked if still inside the 72-hour window
        return getHoursRemaining(playerUuid, currentClanId) > 0;
    }

    /**
     * Returns how many hours remain in the cooldown for the player.
     * Returns 0 if there is no active lock.
     *
     * @param playerUuid    UUID of the player
     * @param currentClanId the clan the player currently belongs to
     * @return remaining hours (rounded up), or 0 if no lock is active
     */
    public long getHoursRemaining(@NotNull UUID playerUuid, @NotNull String currentClanId) {
        long cutoff = System.currentTimeMillis() - LOCK_DURATION_MS;
        String sql = "SELECT timestamp FROM tb_clan_history"
                + " WHERE uuid = ? AND clan_id != ? AND timestamp > ?"
                + " ORDER BY timestamp DESC LIMIT 1;";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, playerUuid.toString());
            statement.setString(2, currentClanId);
            statement.setLong(3, cutoff);
            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                long participationTime = rs.getLong("timestamp");
                long lockExpiry = participationTime + LOCK_DURATION_MS;
                long remainingMs = lockExpiry - System.currentTimeMillis();
                if (remainingMs <= 0) {
                    return 0;
                }
                // Round up to the next full hour
                return (remainingMs + 3_599_999L) / 3_600_000L;
            }
        } catch (SQLException ex) {
            plugin.debug("Error while getting hours remaining: " + ex.getMessage(), false);
        }
        return 0;
    }

    /**
     * Returns the clan ID of the most recent participation within the 72-hour window,
     * or {@code null} if there is no recent record.
     *
     * @param playerUuid UUID of the player
     * @return the last clan ID, or null
     */
    public @Nullable String getLastClanId(@NotNull UUID playerUuid) {
        long cutoff = System.currentTimeMillis() - LOCK_DURATION_MS;
        String sql = "SELECT clan_id FROM tb_clan_history"
                + " WHERE uuid = ? AND timestamp > ?"
                + " ORDER BY timestamp DESC LIMIT 1;";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, playerUuid.toString());
            statement.setLong(2, cutoff);
            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                return rs.getString("clan_id");
            }
        } catch (SQLException ex) {
            plugin.debug("Error while getting last clan ID: " + ex.getMessage(), false);
        }
        return null;
    }

    /**
     * Clears all clan history for the given player (admin command).
     *
     * @param playerUuid UUID of the player
     */
    public void clearHistory(@NotNull UUID playerUuid) {
        String sql = "DELETE FROM tb_clan_history WHERE uuid = ?;";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, playerUuid.toString());
            statement.execute();
        } catch (SQLException ex) {
            plugin.debug("Error while clearing clan history: " + ex.getMessage(), false);
        }
    }

    private Connection getConnection() throws SQLException {
        return databaseManager.getConnection();
    }
}
