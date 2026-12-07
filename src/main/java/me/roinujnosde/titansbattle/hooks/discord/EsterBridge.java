package me.roinujnosde.titansbattle.hooks.discord;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import me.roinujnosde.titansbattle.TitansBattle;
import org.bukkit.configuration.file.FileConfiguration;
import redis.clients.jedis.JedisPooled;
import redis.clients.jedis.params.XAddParams;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.GZIPOutputStream;

/**
 * Ponte com a ester.bot: o TitansBattle nao fala mais com o Discord (sem JDA). Os anuncios saem como
 * eventos no stream Redis {@code ec:discord:events}, o mesmo contrato do proxy
 * (esterbot: docs/network/discord-bridge.md). A ester.bot monta os embeds, posta no canal de eventos,
 * cria a thread com o registro e trata os botoes de cargo.
 */
public final class EsterBridge {

    public static final String EVENT_STREAM = "ec:discord:events";
    public static final String TITANS_STARTING = "titans.starting";
    public static final String TITANS_STARTED = "titans.started";
    public static final String TITANS_ENDED = "titans.ended";

    private static final long STREAM_MAX_LENGTH = 10_000;
    private static final int MAX_ATTEMPTS = 5;
    /** Teto do registro anexado (gzip + base64) para nao encher o Redis. */
    private static final int MAX_LOG_BASE64 = 700_000;

    private static final Gson GSON = new Gson();
    private static JedisPooled redis;
    private static ExecutorService executor;

    private EsterBridge() {
    }

    public static synchronized void setup(TitansBattle plugin) {
        shutdown();
        Logger log = plugin.getLogger();
        FileConfiguration config = plugin.getConfig();
        if (!config.getBoolean("ester_bridge.enabled", false)) {
            log.info("[EsterBridge] Desativado (ester_bridge.enabled=false): sem anuncios no Discord.");
            return;
        }
        String url = config.getString("ester_bridge.redis_url", "");
        if (url == null || url.isBlank()) {
            log.warning("[EsterBridge] ester_bridge.redis_url vazio: sem anuncios no Discord.");
            return;
        }
        try {
            redis = new JedisPooled(URI.create(url));
            redis.ping();
        } catch (RuntimeException e) {
            log.log(Level.WARNING, "[EsterBridge] Redis indisponivel agora; os envios tentarao de novo: " + e.getMessage());
            if (redis == null) {
                return;
            }
        }
        executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "TitansBattle EsterBridge");
            t.setDaemon(true);
            return t;
        });
        log.info("[EsterBridge] Pronto: anuncios via ester.bot (" + EVENT_STREAM + ").");
    }

    public static synchronized void shutdown() {
        if (executor != null) {
            executor.shutdown();
            executor = null;
        }
        if (redis != null) {
            try {
                redis.close();
            } catch (RuntimeException ignored) {
            }
            redis = null;
        }
    }

    public static void announceStart(String name, int minutes) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("game", name);
        data.put("minutes", minutes);
        publish(TITANS_STARTING, data);
    }

    public static void announceStarted(String name, String clans, String players) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("game", name);
        data.put("clans", clans);
        data.put("players", players);
        publish(TITANS_STARTED, data);
    }

    public static void announceEnded(String name, String winnerName, int winnerPoints, int winnerPlayersCount,
            int winnerKillsCount, int winnerKillsPoints, String secondPlaceName, int secondPlacePoints,
            int secondPlacePlayersCount, int secondPlaceKillsCount, int secondPlaceKillsPoints, String thirdPlaceName,
            int thirdPlacePoints, int thirdPlacePlayersCount, int thirdPlaceKillsCount, int thirdPlaceKillsPoints,
            long duration, String killerName, int killerKillsCount, File logFile) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("game", name);
        data.put("first", place(winnerName, winnerPoints, winnerPlayersCount, winnerKillsCount, winnerKillsPoints));
        data.put("second", place(secondPlaceName, secondPlacePoints, secondPlacePlayersCount, secondPlaceKillsCount,
                secondPlaceKillsPoints));
        data.put("third", place(thirdPlaceName, thirdPlacePoints, thirdPlacePlayersCount, thirdPlaceKillsCount,
                thirdPlaceKillsPoints));
        data.put("duration", duration);
        data.put("killer", killerName);
        data.put("killerKills", killerKillsCount);
        String log = encodeLog(logFile);
        if (log != null) {
            data.put("log", log);
            data.put("logName", logFile.getName());
        }
        publish(TITANS_ENDED, data);
    }

    private static Map<String, Object> place(String name, int points, int players, int kills, int killsPoints) {
        Map<String, Object> place = new LinkedHashMap<>();
        place.put("name", name);
        place.put("points", points);
        place.put("players", players);
        place.put("kills", kills);
        place.put("killsPoints", killsPoints);
        return place;
    }

    /** gzip + base64 do registro do evento; null se nao existe ou passa do teto. */
    static String encodeLog(File file) {
        if (file == null || !file.isFile()) {
            return null;
        }
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            try (GZIPOutputStream gzip = new GZIPOutputStream(buffer)) {
                gzip.write(Files.readAllBytes(file.toPath()));
            }
            String encoded = Base64.getEncoder().encodeToString(buffer.toByteArray());
            return encoded.length() <= MAX_LOG_BASE64 ? encoded : null;
        } catch (Exception e) {
            return null;
        }
    }

    static String toJson(Map<String, Object> data) {
        JsonObject json = GSON.toJsonTree(data).getAsJsonObject();
        return json.toString();
    }

    private static synchronized void publish(String type, Map<String, Object> data) {
        ExecutorService exec = executor;
        JedisPooled client = redis;
        if (exec == null || client == null) {
            return;
        }
        String json = toJson(data);
        Logger log = TitansBattle.getInstance().getLogger();
        exec.execute(() -> {
            for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
                try {
                    client.xadd(EVENT_STREAM, XAddParams.xAddParams().maxLen(STREAM_MAX_LENGTH),
                            Map.of("type", type, "data", json));
                    log.info("[EsterBridge] Evento enviado: " + type);
                    return;
                } catch (RuntimeException e) {
                    log.warning("[EsterBridge] Falha ao enviar " + type + " (tentativa " + attempt + "): " + e.getMessage());
                    try {
                        Thread.sleep(2_000L * attempt);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
            log.severe("[EsterBridge] Evento " + type + " perdido apos " + MAX_ATTEMPTS + " tentativas.");
        });
    }
}
