package me.roinujnosde.titansbattle.utils;

import me.roinujnosde.titansbattle.types.Warrior;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

public class SoundUtils {

    private static final Logger LOGGER = Logger.getLogger("TitansBattle");

    /**
     * Sounds removed from newer Minecraft versions, mapped to the closest available replacement.
     */
    private static final Map<String, String> REMOVED_SOUND_ALIASES = Map.of(
            "ENTITY_WOLF_HOWL", "ENTITY_WOLF_WHINE"
    );

    private SoundUtils() {
    }

    @SafeVarargs
    public static void playSound(@NotNull Type type,
                                 @NotNull FileConfiguration config,
                                 @Nullable Collection<Warrior>... args) {
        if (args != null) {
            for (Collection<Warrior> warriors : args) {
                if (warriors == null) continue;
                warriors.stream().map(Warrior::toOnlinePlayer).forEach(player -> playSound(type, config, player));
            }
        }
    }

    public static void playSound(@NotNull Type type, @NotNull FileConfiguration config, @Nullable Player player) {
        if (player == null) {
            return;
        }
        String soundName = config.getString("sounds." + type.name().toLowerCase(Locale.ROOT), "");
        if (soundName.isEmpty()) return;
        Sound sound = getSound(soundName.toUpperCase(Locale.ROOT));
        if (sound == null) {
            return;
        }
        player.playSound(player.getLocation(), sound, 1F, 1F);
    }

    private static Sound getSound(String name) {
        String resolved = REMOVED_SOUND_ALIASES.getOrDefault(name, name);
        try {
            return Sound.valueOf(resolved);
        } catch (IllegalArgumentException ex) {
            LOGGER.warning(String.format("Invalid sound: %s", name));
            return null;
        }
    }

    public enum Type {
        JOIN_GAME, LEAVE_GAME, ALLY_DEATH, ENEMY_DEATH, WATCH, TELEPORT, VICTORY, BORDER
    }
}
