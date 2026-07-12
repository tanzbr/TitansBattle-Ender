package me.roinujnosde.titansbattle.managers;

import me.roinujnosde.titansbattle.TitansBattle;
import me.roinujnosde.titansbattle.clans.RemoteClanRef;
import me.roinujnosde.titansbattle.clans.SelectedClanRepository;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class JdbcSelectedClanRepository implements SelectedClanRepository {

    private static final String CREATE_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS tb_selected_clan ("
                    + "uuid VARCHAR(36) NOT NULL PRIMARY KEY,"
                    + "group_id VARCHAR(64) NOT NULL,"
                    + "clan_id BIGINT NOT NULL,"
                    + "clan_tag VARCHAR(25) NOT NULL,"
                    + "clan_name VARCHAR(100) NOT NULL,"
                    + "color_tag VARCHAR(255) NOT NULL,"
                    + "updated_at BIGINT NOT NULL);";

    private final TitansBattle plugin;
    private final DatabaseManager databaseManager;

    public JdbcSelectedClanRepository(@NotNull TitansBattle plugin, @NotNull DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
    }

    @Override
    public void createTable() {
        try (Statement statement = getConnection().createStatement()) {
            statement.execute(CREATE_TABLE_SQL);
        } catch (SQLException ex) {
            plugin.debug("Error while creating tb_selected_clan table: " + ex.getMessage(), false);
        }
    }

    @Override
    public @NotNull Map<UUID, RemoteClanRef> loadAll() {
        Map<UUID, RemoteClanRef> loaded = new HashMap<>();
        String sql = "SELECT uuid, group_id, clan_id, clan_tag, clan_name, color_tag FROM tb_selected_clan;";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            ResultSet rs = statement.executeQuery();
            while (rs.next()) {
                UUID uuid = UUID.fromString(rs.getString("uuid"));
                loaded.put(uuid, mapRow(rs));
            }
        } catch (SQLException ex) {
            plugin.debug("Error while loading selected clans: " + ex.getMessage(), false);
        }
        return loaded;
    }

    @Override
    public @NotNull Optional<RemoteClanRef> find(@NotNull UUID playerUuid) {
        String sql = "SELECT group_id, clan_id, clan_tag, clan_name, color_tag FROM tb_selected_clan WHERE uuid = ?;";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, playerUuid.toString());
            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
        } catch (SQLException ex) {
            plugin.debug("Error while finding selected clan: " + ex.getMessage(), false);
        }
        return Optional.empty();
    }

    @Override
    public void save(@NotNull UUID playerUuid, @NotNull RemoteClanRef ref) {
        long updatedAt = System.currentTimeMillis();
        String update = "UPDATE tb_selected_clan SET group_id = ?, clan_id = ?, clan_tag = ?,"
                + " clan_name = ?, color_tag = ?, updated_at = ? WHERE uuid = ?;";
        try (PreparedStatement statement = getConnection().prepareStatement(update)) {
            statement.setString(1, ref.getGroupId());
            statement.setLong(2, ref.getClanId());
            statement.setString(3, ref.getTag());
            statement.setString(4, ref.getName());
            statement.setString(5, ref.getColorTag());
            statement.setLong(6, updatedAt);
            statement.setString(7, playerUuid.toString());
            if (statement.executeUpdate() > 0) {
                return;
            }
        } catch (SQLException ex) {
            plugin.debug("Error while updating selected clan: " + ex.getMessage(), false);
        }

        String insert = "INSERT INTO tb_selected_clan"
                + " (uuid, group_id, clan_id, clan_tag, clan_name, color_tag, updated_at)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?);";
        try (PreparedStatement statement = getConnection().prepareStatement(insert)) {
            bindRow(statement, playerUuid, ref, updatedAt);
            statement.executeUpdate();
        } catch (SQLException ex) {
            plugin.debug("Error while inserting selected clan: " + ex.getMessage(), false);
        }
    }

    @Override
    public void delete(@NotNull UUID playerUuid) {
        String sql = "DELETE FROM tb_selected_clan WHERE uuid = ?;";
        try (PreparedStatement statement = getConnection().prepareStatement(sql)) {
            statement.setString(1, playerUuid.toString());
            statement.executeUpdate();
        } catch (SQLException ex) {
            plugin.debug("Error while deleting selected clan: " + ex.getMessage(), false);
        }
    }

    private static void bindRow(PreparedStatement statement, UUID playerUuid, RemoteClanRef ref, long updatedAt)
            throws SQLException {
        statement.setString(1, playerUuid.toString());
        statement.setString(2, ref.getGroupId());
        statement.setLong(3, ref.getClanId());
        statement.setString(4, ref.getTag());
        statement.setString(5, ref.getName());
        statement.setString(6, ref.getColorTag());
        statement.setLong(7, updatedAt);
    }

    private static @NotNull RemoteClanRef mapRow(ResultSet rs) throws SQLException {
        String groupId = rs.getString("group_id");
        return new RemoteClanRef(
                groupId,
                rs.getLong("clan_id"),
                rs.getString("clan_tag"),
                rs.getString("color_tag"),
                rs.getString("clan_name"),
                groupId);
    }

    private Connection getConnection() throws SQLException {
        return databaseManager.getConnection();
    }
}
