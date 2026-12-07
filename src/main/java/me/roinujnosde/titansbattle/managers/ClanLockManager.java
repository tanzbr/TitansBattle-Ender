package me.roinujnosde.titansbattle.managers;

import me.roinujnosde.titansbattle.TitansBattle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Manages clan-lock logic: prevents players from participating in events
 * under a different clan within 72 hours of their last participation.
 * When enabled, the same rule also applies per IP address.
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
                + " clan_display VARCHAR(255),"
                + " ip_address VARCHAR(45),"
                + " timestamp BIGINT NOT NULL);";
        try (Statement statement = getConnection().createStatement()) {
            statement.execute(sql);
            try {
                statement.execute("ALTER TABLE tb_clan_history ADD COLUMN clan_display VARCHAR(255);");
            } catch (SQLException ignored) {
                // Column already exists
            }
            try {
                statement.execute("ALTER TABLE tb_clan_history ADD COLUMN ip_address VARCHAR(45);");
            } catch (SQLException ignored) {
                // Column already exists
            }
        } catch (SQLException ex) {
            plugin.debug("Error while creating tb_clan_history table: " + ex.getMessage(), false);
        }
    }

    /**
     * Records that the player participated in an event with the given clan.
     *
     * @param playerUuid   UUID of the player
     * @param clanId       unique ID of the clan (lock key)
     * @param clanDisplay  player-facing label for the clan
     * @param ipAddress    player IP at join time, or null if unavailable
     */
    public void recordParticipation(@NotNull UUID playerUuid, @NotNull String clanId,
                                    @NotNull String clanDisplay, @Nullable String ipAddress) {
        String sql = "INSERT INTO tb_clan_history (uuid, clan_id, clan_display, ip_address, timestamp)"
                + " VALUES (?, ?, ?, ?, ?);";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, playerUuid.toString());
            statement.setString(2, clanId);
            statement.setString(3, clanDisplay);
            statement.setString(4, ipAddress);
            statement.setLong(5, System.currentTimeMillis());
            statement.execute();
        } catch (SQLException ex) {
            plugin.debug("Error while recording clan participation: " + ex.getMessage(), false);
        }
    }

    /**
     * Returns {@code true} if the player has participated in an event under a
     * different clan within the last 72 hours (by UUID or IP when enabled).
     *
     * @param playerUuid    UUID of the player
     * @param currentClanId the clan the player currently belongs to
     * @return true if the player is blocked from joining under a different clan
     */
    public boolean isBlocked(@NotNull UUID playerUuid, @NotNull String currentClanId) {
        return isBlocked(playerUuid, currentClanId, null);
    }

    /**
     * Returns {@code true} if the player or their IP has participated in an event
     * under a different clan within the last 72 hours.
     *
     * @param playerUuid    UUID of the player
     * @param currentClanId the clan the player currently belongs to
     * @param ipAddress     player IP, or null to skip IP check
     * @return true if blocked from joining under a different clan
     */
    public boolean isBlocked(@NotNull UUID playerUuid, @NotNull String currentClanId,
                             @Nullable String ipAddress) {
        if (isBlockedByUuid(playerUuid, currentClanId)) {
            return true;
        }
        if (isIpLockEnabled() && ipAddress != null && !ipAddress.isEmpty()) {
            return isBlockedByIp(ipAddress, currentClanId);
        }
        return false;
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
        return getHoursRemaining(playerUuid, currentClanId, null);
    }

    /**
     * Returns how many hours remain in the cooldown (UUID or IP lock).
     *
     * @param playerUuid    UUID of the player
     * @param currentClanId the clan the player currently belongs to
     * @param ipAddress     player IP, or null to skip IP check
     * @return remaining hours (rounded up), or 0 if no lock is active
     */
    public long getHoursRemaining(@NotNull UUID playerUuid, @NotNull String currentClanId,
                                  @Nullable String ipAddress) {
        long uuidHours = getHoursRemainingByUuid(playerUuid, currentClanId);
        if (!isIpLockEnabled() || ipAddress == null || ipAddress.isEmpty()) {
            return uuidHours;
        }
        return Math.max(uuidHours, getHoursRemainingByIp(ipAddress, currentClanId));
    }

    /**
     * Returns the player-facing clan label of the most recent participation within
     * the 72-hour window, or {@code null} if there is no recent record or label stored.
     *
     * @param playerUuid UUID of the player
     * @return the last clan display label, or null
     */
    public @Nullable String getLastClanDisplay(@NotNull UUID playerUuid) {
        return getLastClanDisplay(playerUuid, null, null);
    }

    /**
     * Returns the clan display label for the active lock source (UUID or IP).
     *
     * @param playerUuid    UUID of the player
     * @param ipAddress     player IP, or null
     * @param currentClanId current clan id for lock comparison
     * @return display label of the blocking clan, or null
     */
    public @Nullable String getLastClanDisplay(@NotNull UUID playerUuid, @Nullable String ipAddress,
                                               @Nullable String currentClanId) {
        if (currentClanId == null) {
            return getLastClanDisplayByUuid(playerUuid);
        }
        long uuidHours = getHoursRemainingByUuid(playerUuid, currentClanId);
        long ipHours = isIpLockEnabled() && ipAddress != null && !ipAddress.isEmpty()
                ? getHoursRemainingByIp(ipAddress, currentClanId) : 0;
        if (ipHours > uuidHours) {
            return getLastClanDisplayByIp(ipAddress);
        }
        if (uuidHours > 0) {
            return getLastClanDisplayByUuid(playerUuid);
        }
        return null;
    }

    /**
     * Returns the clan ID of the most recent participation within the 72-hour window,
     * or {@code null} if there is no recent record.
     *
     * @param playerUuid UUID of the player
     * @return the last clan ID, or null
     */
    public @Nullable String getLastClanId(@NotNull UUID playerUuid) {
        return getLastClanId(playerUuid, null, null);
    }

    /**
     * Returns the clan ID for the active lock source (UUID or IP).
     *
     * @param playerUuid    UUID of the player
     * @param ipAddress     player IP, or null
     * @param currentClanId current clan id for lock comparison
     * @return clan ID of the blocking clan, or null
     */
    public @Nullable String getLastClanId(@NotNull UUID playerUuid, @Nullable String ipAddress,
                                          @Nullable String currentClanId) {
        if (currentClanId == null) {
            return getLastClanIdByUuid(playerUuid);
        }
        long uuidHours = getHoursRemainingByUuid(playerUuid, currentClanId);
        long ipHours = isIpLockEnabled() && ipAddress != null && !ipAddress.isEmpty()
                ? getHoursRemainingByIp(ipAddress, currentClanId) : 0;
        if (ipHours > uuidHours) {
            return getLastClanIdByIp(ipAddress);
        }
        if (uuidHours > 0) {
            return getLastClanIdByUuid(playerUuid);
        }
        return null;
    }

    /**
     * Clears all clan history for the given player (admin command), including
     * records tied to IPs used by that player.
     *
     * @param playerUuid UUID of the player
     */
    public void clearHistory(@NotNull UUID playerUuid) {
        List<String> ips = findIpAddressesForUuid(playerUuid);
        String deleteByUuid = "DELETE FROM tb_clan_history WHERE uuid = ?;";
        try (PreparedStatement statement = getConnection().prepareStatement(deleteByUuid)) {
            statement.setString(1, playerUuid.toString());
            statement.execute();
        } catch (SQLException ex) {
            plugin.debug("Error while clearing clan history by uuid: " + ex.getMessage(), false);
        }
        if (!ips.isEmpty()) {
            deleteByIpAddresses(ips);
        }
    }

    private boolean isBlockedByUuid(@NotNull UUID playerUuid, @NotNull String currentClanId) {
        String lastClanId = getLastClanIdByUuid(playerUuid);
        if (lastClanId == null) {
            return false;
        }
        if (lastClanId.equalsIgnoreCase(currentClanId)) {
            return false;
        }
        return getHoursRemainingByUuid(playerUuid, currentClanId) > 0;
    }

    private boolean isBlockedByIp(@NotNull String ipAddress, @NotNull String currentClanId) {
        String lastClanId = getLastClanIdByIp(ipAddress);
        if (lastClanId == null) {
            return false;
        }
        if (lastClanId.equalsIgnoreCase(currentClanId)) {
            return false;
        }
        return getHoursRemainingByIp(ipAddress, currentClanId) > 0;
    }

    private long getHoursRemainingByUuid(@NotNull UUID playerUuid, @NotNull String currentClanId) {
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
                return hoursFromParticipation(rs.getLong("timestamp"));
            }
        } catch (SQLException ex) {
            plugin.debug("Error while getting hours remaining by uuid: " + ex.getMessage(), false);
        }
        return 0;
    }

    private long getHoursRemainingByIp(@NotNull String ipAddress, @NotNull String currentClanId) {
        long cutoff = System.currentTimeMillis() - LOCK_DURATION_MS;
        String sql = "SELECT timestamp FROM tb_clan_history"
                + " WHERE ip_address = ? AND clan_id != ? AND timestamp > ?"
                + " ORDER BY timestamp DESC LIMIT 1;";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, ipAddress);
            statement.setString(2, currentClanId);
            statement.setLong(3, cutoff);
            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                return hoursFromParticipation(rs.getLong("timestamp"));
            }
        } catch (SQLException ex) {
            plugin.debug("Error while getting hours remaining by ip: " + ex.getMessage(), false);
        }
        return 0;
    }

    private @Nullable String getLastClanDisplayByUuid(@NotNull UUID playerUuid) {
        long cutoff = System.currentTimeMillis() - LOCK_DURATION_MS;
        String sql = "SELECT clan_display FROM tb_clan_history"
                + " WHERE uuid = ? AND timestamp > ?"
                + " ORDER BY timestamp DESC LIMIT 1;";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, playerUuid.toString());
            statement.setLong(2, cutoff);
            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                return rs.getString("clan_display");
            }
        } catch (SQLException ex) {
            plugin.debug("Error while getting last clan display by uuid: " + ex.getMessage(), false);
        }
        return null;
    }

    private @Nullable String getLastClanDisplayByIp(@NotNull String ipAddress) {
        long cutoff = System.currentTimeMillis() - LOCK_DURATION_MS;
        String sql = "SELECT clan_display FROM tb_clan_history"
                + " WHERE ip_address = ? AND timestamp > ?"
                + " ORDER BY timestamp DESC LIMIT 1;";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, ipAddress);
            statement.setLong(2, cutoff);
            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                return rs.getString("clan_display");
            }
        } catch (SQLException ex) {
            plugin.debug("Error while getting last clan display by ip: " + ex.getMessage(), false);
        }
        return null;
    }

    private @Nullable String getLastClanIdByUuid(@NotNull UUID playerUuid) {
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
            plugin.debug("Error while getting last clan ID by uuid: " + ex.getMessage(), false);
        }
        return null;
    }

    private @Nullable String getLastClanIdByIp(@NotNull String ipAddress) {
        long cutoff = System.currentTimeMillis() - LOCK_DURATION_MS;
        String sql = "SELECT clan_id FROM tb_clan_history"
                + " WHERE ip_address = ? AND timestamp > ?"
                + " ORDER BY timestamp DESC LIMIT 1;";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, ipAddress);
            statement.setLong(2, cutoff);
            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                return rs.getString("clan_id");
            }
        } catch (SQLException ex) {
            plugin.debug("Error while getting last clan ID by ip: " + ex.getMessage(), false);
        }
        return null;
    }

    private List<String> findIpAddressesForUuid(@NotNull UUID playerUuid) {
        List<String> ips = new ArrayList<>();
        String sql = "SELECT DISTINCT ip_address FROM tb_clan_history"
                + " WHERE uuid = ? AND ip_address IS NOT NULL;";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, playerUuid.toString());
            ResultSet rs = statement.executeQuery();
            while (rs.next()) {
                String ip = rs.getString("ip_address");
                if (ip != null && !ip.isEmpty()) {
                    ips.add(ip);
                }
            }
        } catch (SQLException ex) {
            plugin.debug("Error while finding IPs for uuid: " + ex.getMessage(), false);
        }
        return ips;
    }

    private void deleteByIpAddresses(@NotNull List<String> ips) {
        String sql = "DELETE FROM tb_clan_history WHERE ip_address = ?;";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            for (String ip : ips) {
                statement.setString(1, ip);
                statement.execute();
            }
        } catch (SQLException ex) {
            plugin.debug("Error while clearing clan history by ip: " + ex.getMessage(), false);
        }
    }

    private long hoursFromParticipation(long participationTime) {
        long lockExpiry = participationTime + LOCK_DURATION_MS;
        long remainingMs = lockExpiry - System.currentTimeMillis();
        if (remainingMs <= 0) {
            return 0;
        }
        return (remainingMs + 3_599_999L) / 3_600_000L;
    }

    private boolean isIpLockEnabled() {
        return plugin.getConfig().getBoolean("clan-lock-by-ip", true);
    }

    private Connection getConnection() throws SQLException {
        return databaseManager.getConnection();
    }
}
