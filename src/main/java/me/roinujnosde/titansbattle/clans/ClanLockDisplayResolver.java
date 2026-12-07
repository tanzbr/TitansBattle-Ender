package me.roinujnosde.titansbattle.clans;

import me.roinujnosde.titansbattle.TitansBattle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Resolves clan-lock keys ({@code groupId:clanId}) to player-facing labels.
 */
public final class ClanLockDisplayResolver {

    private ClanLockDisplayResolver() {
    }

    public static @NotNull String resolve(@NotNull TitansBattle plugin,
                                          @Nullable String storedDisplay,
                                          @Nullable String clanId) {
        if (storedDisplay != null && !storedDisplay.isBlank()) {
            return storedDisplay;
        }
        if (clanId == null || clanId.isBlank()) {
            return "";
        }
        if (!clanId.contains(":")) {
            return clanId;
        }
        int colon = clanId.lastIndexOf(':');
        String groupId = clanId.substring(0, colon);
        String clanIdPart = clanId.substring(colon + 1);
        long remoteClanId;
        try {
            remoteClanId = Long.parseLong(clanIdPart);
        } catch (NumberFormatException ex) {
            return clanId;
        }
        List<ClanInstanceDefinition> instances = plugin.getConfigManager().getClanInstances();
        Optional<ClanInstanceDefinition> definition = instances.stream()
                .filter(instance -> instance.getGroupId().equals(groupId))
                .findFirst();
        if (definition.isEmpty()) {
            return clanId;
        }
        ClanInstanceDefinition instance = definition.get();
        try {
            Optional<RemoteClanRef> ref = ClanInstanceQuery.findByClanId(instance, remoteClanId);
            if (ref.isPresent()) {
                return ClanSelectMenu.buildPlainLabel(ref.get());
            }
        } catch (SQLException ex) {
            plugin.debug("Failed to resolve clan-lock display for '" + clanId + "': "
                    + ex.getMessage(), false);
        }
        return "[" + instance.getDisplayName() + "]";
    }
}
