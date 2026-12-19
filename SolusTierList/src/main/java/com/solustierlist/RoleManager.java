package com.solustierlist;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads/saves roles.json and caches it in memory (keyed by lowercase username)
 * so the renderers never touch the disk.
 */
public final class RoleManager {
    public static final String PERM_ADMIN = "admin";
    public static final String PERM_EDIT = "edit_roles";
    public static final String PERM_PANEL = "open_panel";
    public static final String DEFAULT_OWNER = "venzilmc";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<RoleEntry>>() {}.getType();
    private static final Path FILE =
            FabricLoader.getInstance().getConfigDir().resolve("solustierlist").resolve("roles.json");

    /** The cache. Concurrent because the render thread reads while the GUI writes. */
    private static final Map<String, RoleEntry> CACHE = new ConcurrentHashMap<>();

    private RoleManager() {}

    public static Path file() { return FILE; }

    // ---------- load / save ----------

    /** (Re)loads roles.json. Creates it with the default owner if missing or empty. */
    public static synchronized void load() {
        CACHE.clear();
        try {
            if (!Files.exists(FILE)) {
                Files.createDirectories(FILE.getParent());
                CACHE.put(DEFAULT_OWNER, defaultOwner());
                save();
                return;
            }
            try (Reader r = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                List<RoleEntry> list = GSON.fromJson(r, LIST_TYPE);
                if (list != null) {
                    for (RoleEntry e : list) {
                        if (e == null || e.username == null || e.username.isBlank()) continue;
                        e.normalize();
                        CACHE.put(e.username.toLowerCase(Locale.ROOT), e);
                    }
                }
            }
            if (CACHE.isEmpty()) { // never leave the system without an owner
                CACHE.put(DEFAULT_OWNER, defaultOwner());
                save();
            }
        } catch (IOException | RuntimeException ex) {
            SolusTierListClient.LOGGER.error("Failed to load roles.json", ex);
            if (CACHE.isEmpty()) CACHE.put(DEFAULT_OWNER, defaultOwner());
        }
    }

    public static synchronized void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(all(), LIST_TYPE, w);
            }
        } catch (IOException ex) {
            SolusTierListClient.LOGGER.error("Failed to save roles.json", ex);
        }
    }

    private static RoleEntry defaultOwner() {
        RoleEntry e = new RoleEntry(DEFAULT_OWNER, "Owner", "#FF3B3B",
                List.of(PERM_ADMIN, PERM_EDIT, PERM_PANEL));
        e.color2 = "#FFB000";   // red -> gold gradient
        e.icon = "\u265B";      // crown
        e.bold = true;
        e.animated = true;
        return e;
    }

    // ---------- queries ----------

    public static RoleEntry get(String username) {
        return username == null ? null : CACHE.get(username.toLowerCase(Locale.ROOT));
    }

    /** All entries, sorted by username (stable order for the GUI and the file). */
    public static List<RoleEntry> all() {
        List<RoleEntry> list = new ArrayList<>(CACHE.values());
        list.sort(Comparator.comparing(e -> e.username.toLowerCase(Locale.ROOT)));
        return list;
    }

    /** Replaces the whole cache (used by the admin panel's Save). */
    public static synchronized void setAll(Collection<RoleEntry> entries) {
        CACHE.clear();
        for (RoleEntry e : entries) {
            if (e.username == null || e.username.isBlank()) continue;
            CACHE.put(e.username.toLowerCase(Locale.ROOT), e.copy());
        }
    }

    /**
     * Replaces the whole list from a JSON string (used by the site sync).
     * Returns how many players were loaded, or -1 if the text was unusable.
     * An empty result is rejected so a bad response can never wipe the list.
     */
    public static synchronized int replaceFromJson(String json) {
        try {
            List<RoleEntry> list = GSON.fromJson(json, LIST_TYPE);
            if (list == null) return -1;
            List<RoleEntry> ok = new ArrayList<>();
            for (RoleEntry e : list) {
                if (e == null || e.username == null || e.username.isBlank()) continue;
                e.normalize();
                ok.add(e);
            }
            if (ok.isEmpty()) return -1;
            CACHE.clear();
            for (RoleEntry e : ok) CACHE.put(e.username.toLowerCase(Locale.ROOT), e);
            return ok.size();
        } catch (RuntimeException ex) {
            return -1;
        }
    }

    // ---------- permissions ----------

    public static boolean has(String username, String perm) {
        RoleEntry e = get(username);
        if (e == null) return false;
        return e.permissions.contains(PERM_ADMIN) || e.permissions.contains(perm);
    }

    public static String localUsername() {
        return Minecraft.getInstance().getUser().getName();
    }

    public static boolean canOpenPanel() { return has(localUsername(), PERM_PANEL); }
    public static boolean canEdit()      { return has(localUsername(), PERM_EDIT); }

    // ---------- text helpers ----------

    /**
     * Builds the styled tier label. {@code format} wraps the label, e.g. "%s", "[%s]" or "[%s] ".
     * Applies icon, bold, and a per-character gradient (optionally animated).
     */
    public static Component coloredRole(RoleEntry e, String format) {
        String label = (e.icon == null || e.icon.isBlank() ? "" : e.icon.trim() + " ") + e.roleName;
        String full = String.format(format, label);

        int c1 = e.rgb();
        boolean gradient = RoleEntry.isValidColor(e.color2);
        int c2 = gradient ? RoleEntry.parseColor(e.color2) : c1;
        boolean animate = e.animated && gradient;
        double phase = animate ? (System.currentTimeMillis() % 3000L) / 3000.0 * Math.PI * 2 : 0;

        MutableComponent out = Component.empty();
        int n = Math.max(1, full.length() - 1);
        for (int i = 0; i < full.length(); i++) {
            double t = gradient ? (double) i / n : 0;
            if (animate) t = 0.5 + 0.5 * Math.sin(t * Math.PI * 2 - phase); // rippling wave
            int rgb = RoleEntry.lerp(c1, c2, t);
            out.append(Component.literal(String.valueOf(full.charAt(i)))
                    .setStyle(Style.EMPTY.withColor(rgb).withBold(e.bold)));
        }
        return out;
    }

    /** "◆ HT1" for the player's highest tier, or null if they have no tiers. */
    public static Component tierTag(RoleEntry e) {
        String key = e.bestMode();
        return key == null ? null : Tiers.tag(key, e.tiers.get(key));
    }

    /** Finds a role entry for a rendered name string (handles team prefixes etc.). */
    public static RoleEntry findInName(String rendered) {
        if (rendered == null) return null;
        for (String token : rendered.split("[^A-Za-z0-9_]+")) {
            if (token.isEmpty()) continue;
            RoleEntry e = get(token);
            if (e != null) return e;
        }
        return null;
    }
}
