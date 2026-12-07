package me.roinujnosde.titansbattle.clans;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

final class ClanInstanceQuery {

    private ClanInstanceQuery() {
    }

    static @NotNull String jdbcUrl(@NotNull ClanInstanceDefinition def) {
        return "jdbc:mysql://" + def.getHost() + ":" + def.getPort() + "/" + def.getDatabase()
               + "?useSSL=false&allowPublicKeyRetrieval=true";
    }

    static @NotNull String findByClanIdSql(@NotNull String tablePrefix) {
        return "SELECT c.id, c.tag, c.color_tag, c.name"
               + " FROM `" + tablePrefix + "clans` c"
               + " WHERE c.id = ?";
    }

    static @NotNull String sql(@NotNull String tablePrefix, boolean filterByClanId) {
        String query = "SELECT c.id, c.tag, c.color_tag, c.name"
                       + " FROM `" + tablePrefix + "players` p"
                       + " INNER JOIN `" + tablePrefix + "clans` c ON p.tag = c.tag"
                       + " WHERE (p.uuid = ? OR p.uuid = ?)"
                       + " AND p.tag IS NOT NULL"
                       + " AND p.tag <> ''";
        if (filterByClanId) {
            query += " AND c.id = ?";
        }
        return query;
    }

    static @NotNull String uuidWithoutDashes(@NotNull UUID playerUuid) {
        return playerUuid.toString().replace("-", "");
    }

    static @NotNull Optional<RemoteClanRef> findByClanId(@NotNull ClanInstanceDefinition def,
                                                         long clanId) throws SQLException {
        String url = jdbcUrl(def);
        try (Connection connection = DriverManager.getConnection(url, def.getUsername(), def.getPassword());
             PreparedStatement statement = connection.prepareStatement(findByClanIdSql(def.getTablePrefix()))) {
            statement.setLong(1, clanId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapRow(resultSet, def));
                }
            }
        }
        return Optional.empty();
    }

    static @NotNull List<RemoteClanRef> query(@NotNull ClanInstanceDefinition def,
                                              @NotNull UUID playerUuid,
                                              @Nullable Long clanId) throws SQLException {
        boolean filterByClanId = clanId != null;
        String url = jdbcUrl(def);
        List<RemoteClanRef> clans = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(url, def.getUsername(), def.getPassword());
             PreparedStatement statement = connection.prepareStatement(sql(def.getTablePrefix(), filterByClanId))) {
            statement.setString(1, playerUuid.toString());
            statement.setString(2, uuidWithoutDashes(playerUuid));
            if (filterByClanId) {
                statement.setLong(3, clanId);
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    clans.add(mapRow(resultSet, def));
                }
            }
        }
        return clans;
    }

    static @NotNull RemoteClanRef mapRow(@NotNull ResultSet resultSet,
                                         @NotNull ClanInstanceDefinition def) throws SQLException {
        return new RemoteClanRef(
                def.getGroupId(),
                resultSet.getLong("id"),
                resultSet.getString("tag"),
                resultSet.getString("color_tag"),
                resultSet.getString("name"),
                def.getDisplayName()
        );
    }
}
