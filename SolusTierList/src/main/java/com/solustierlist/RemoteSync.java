package com.solustierlist;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

/**
 * READ-ONLY sync: downloads the tier list from the Google Sheet link and never sends anything back.
 * There is no token or secret anywhere in this class, so nothing can leak from the jar.
 * Staff change tiers in the Google Sheet; this class pulls them.
 *
 * Settings: config/solustierlist/settings.json
 * Last good copy (used when offline): config/solustierlist/remote-cache.json
 */
public final class RemoteSync {
    public static final String DEFAULT_URL =
            "https://script.google.com/macros/s/AKfycbzOzYB0T4LVStSR3xj_c7Vq_wTicw6xjYVJe-UFICe4eAZinykpVN3yJ051avaBLmEmbg/exec";
    /** Old address from earlier versions; settings files that still hold it are moved to DEFAULT_URL. */
    private static final String OLD_URL = "https://www.vantaclient.cfd/api/roles.json";
    private static final int MAX_BYTES = 2_000_000;

    public static class Settings {
        public boolean remoteEnabled = true;
        public String remoteUrl = DEFAULT_URL;
        public int intervalMinutes = 5;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("solustierlist");
    private static final Path SETTINGS = DIR.resolve("settings.json");
    private static final Path CACHE = DIR.resolve("remote-cache.json");

    private static Settings settings = new Settings();
    private static HttpClient http;
    private static ScheduledExecutorService pool;

    private RemoteSync() {}

    public static boolean enabled() { return settings.remoteEnabled && pool != null; }

    public static void init() {
        loadSettings();
        if (!settings.remoteEnabled) return;

        // show the last downloaded list immediately, even before the network answers
        try {
            if (Files.exists(CACHE)) RoleManager.replaceFromJson(Files.readString(CACHE, StandardCharsets.UTF_8));
        } catch (IOException ignored) {}

        // Google Apps Script answers with a redirect, so redirects must be followed.
        http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        pool = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "SolusTierList-sync");
            t.setDaemon(true);
            return t;
        });
        int every = Math.max(1, Math.min(60, settings.intervalMinutes));
        pool.scheduleAtFixedRate(RemoteSync::fetchOnce, 0, every, TimeUnit.MINUTES);
    }

    /** Fetches now on the sync thread; the callback gets the player count, -1 on failure, -2 if sync is off. */
    public static void refreshAsync(IntConsumer callback) {
        if (!enabled()) { callback.accept(-2); return; }
        pool.execute(() -> callback.accept(fetchOnce()));
    }

    private static int fetchOnce() {
        try {
            URI uri = URI.create(settings.remoteUrl);
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                SolusTierListClient.LOGGER.warn("remoteUrl must be https, ignoring: {}", settings.remoteUrl);
                return -1;
            }
            HttpRequest req = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(10))
                    .header("User-Agent", "SolusTierList-Mod")
                    .GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200 || res.body().length() > MAX_BYTES) {
                SolusTierListClient.LOGGER.warn("Tier sync failed: HTTP {}", res.statusCode());
                return -1;
            }
            int n = RoleManager.replaceFromJson(res.body());
            if (n > 0) {
                Files.createDirectories(DIR);
                Files.writeString(CACHE, res.body(), StandardCharsets.UTF_8);
            }
            return n;
        } catch (Exception e) {
            SolusTierListClient.LOGGER.warn("Tier sync failed: {}", e.toString());
            return -1;   // keep whatever list we already have
        }
    }

    private static void loadSettings() {
        try {
            Files.createDirectories(DIR);
            if (Files.exists(SETTINGS)) {
                Settings s = GSON.fromJson(Files.readString(SETTINGS, StandardCharsets.UTF_8), Settings.class);
                if (s != null) settings = s;
                if (settings.remoteUrl == null || settings.remoteUrl.isBlank()
                        || OLD_URL.equals(settings.remoteUrl)) {
                    settings.remoteUrl = DEFAULT_URL;
                    Files.writeString(SETTINGS, GSON.toJson(settings), StandardCharsets.UTF_8);
                }
            } else {
                Files.writeString(SETTINGS, GSON.toJson(settings), StandardCharsets.UTF_8);
            }
        } catch (IOException | RuntimeException e) {
            SolusTierListClient.LOGGER.warn("Could not read settings.json, using defaults", e);
        }
    }
}
