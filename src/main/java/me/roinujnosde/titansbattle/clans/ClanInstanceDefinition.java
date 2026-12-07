package me.roinujnosde.titansbattle.clans;

import org.jetbrains.annotations.NotNull;

public final class ClanInstanceDefinition {
    private final String groupId;
    private final String displayName;
    private final String tablePrefix;
    private final String host;
    private final int port;
    private final String database;
    private final String username;
    private final String password;

    public ClanInstanceDefinition(@NotNull String groupId, @NotNull String displayName,
                                  @NotNull String tablePrefix, @NotNull String host, int port,
                                  @NotNull String database, @NotNull String username,
                                  @NotNull String password) {
        this.groupId = groupId;
        this.displayName = displayName;
        this.tablePrefix = tablePrefix;
        this.host = host;
        this.port = port;
        this.database = database;
        this.username = username;
        this.password = password;
    }

    public @NotNull String getGroupId() { return groupId; }
    public @NotNull String getDisplayName() { return displayName; }
    public @NotNull String getTablePrefix() { return tablePrefix; }
    public @NotNull String getHost() { return host; }
    public int getPort() { return port; }
    public @NotNull String getDatabase() { return database; }
    public @NotNull String getUsername() { return username; }
    public @NotNull String getPassword() { return password; }
}
