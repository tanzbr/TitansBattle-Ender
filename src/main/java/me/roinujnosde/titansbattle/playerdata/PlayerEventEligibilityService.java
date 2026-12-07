package me.roinujnosde.titansbattle.playerdata;

import br.com.endercraft.enderplugin.api.playerdata.PlayerDataApi;
import br.com.endercraft.endercore.player.PlayerGlobalData;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class PlayerEventEligibilityService {

    private static final int MINIMUM_REGISTRATION_DAYS = 3;
    private static final ConcurrentMap<UUID, Boolean> ELIGIBILITY_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentMap<UUID, Boolean> PENDING_LOOKUPS = new ConcurrentHashMap<>();

    private PlayerEventEligibilityService() {
    }

    public static Optional<Boolean> getCachedEligibility(@NotNull UUID uuid) {
        return Optional.ofNullable(ELIGIBILITY_CACHE.get(uuid));
    }

    public static boolean markLookupPending(@NotNull UUID uuid) {
        return PENDING_LOOKUPS.putIfAbsent(uuid, true) == null;
    }

    public static CompletableFuture<Boolean> loadEligibility(@NotNull UUID uuid) {
        if (!PlayerDataApi.isGlobalAvailable()) {
            PENDING_LOOKUPS.remove(uuid);
            return CompletableFuture.completedFuture(false);
        }

        return PlayerDataApi.global(uuid)
                .thenApply(data -> data.map(PlayerEventEligibilityService::isEligible).orElse(false))
                .thenApply(eligible -> {
                    ELIGIBILITY_CACHE.put(uuid, eligible);
                    return eligible;
                })
                .exceptionally(error -> false)
                .whenComplete((eligible, error) -> PENDING_LOOKUPS.remove(uuid));
    }

    static boolean isRegisteredLongEnough(@NotNull Instant firstJoin, @NotNull Instant now) {
        return !firstJoin.isAfter(now.minus(MINIMUM_REGISTRATION_DAYS, ChronoUnit.DAYS));
    }

    private static boolean isEligible(@NotNull PlayerGlobalData data) {
        return isRegisteredLongEnough(data.firstJoin(), Instant.now());
    }
}
