package com.solustierlist;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One person in roles.json. Everything except "username" is optional:
 *  - staff role (roleName/color/permissions...) for people who run the list
 *  - tiers: gamemode key -> "HT1".."LT5" for tested players
 */
public class RoleEntry {
    public String username = "";
    public String roleName = "";
    public String color = "#FFFFFF";
    public List<String> permissions = new ArrayList<>();

    // ---- staff role look (all optional) ----
    public String color2 = "";
    public String icon = "";
    public boolean bold = false;
    public boolean animated = false;

    // ---- tier list data ----
    public String region = "";
    public Map<String, String> tiers = new LinkedHashMap<>();

    public RoleEntry() {}

    public RoleEntry(String username, String roleName, String color, List<String> permissions) {
        this.username = username;
        this.roleName = roleName;
        this.color = color;
        this.permissions = new ArrayList<>(permissions);
    }

    public RoleEntry copy() {
        RoleEntry e = new RoleEntry(username, roleName, color, permissions);
        e.color2 = color2; e.icon = icon; e.bold = bold; e.animated = animated;
        e.region = region;
        e.tiers = tiers == null ? new LinkedHashMap<>() : new LinkedHashMap<>(tiers);
        return e;
    }

    /** Repairs nulls that can appear when a hand-edited file leaves fields out. */
    public void normalize() {
        if (roleName == null) roleName = "";
        if (color == null) color = "#FFFFFF";
        if (permissions == null) permissions = new ArrayList<>();
        if (color2 == null) color2 = "";
        if (icon == null) icon = "";
        if (region == null) region = "";
        if (tiers == null) tiers = new LinkedHashMap<>();
        tiers.values().removeIf(v -> Tiers.rank(v) == 0);
    }

    public boolean hasRole() { return roleName != null && !roleName.isBlank(); }

    /** Gamemode key of the highest tier (first mode wins ties), or null. */
    public String bestMode() {
        String best = null; int bestRank = 0;
        for (Tiers.Mode m : Tiers.MODES) {
            int r = Tiers.rank(tiers.get(m.key()));
            if (r > bestRank) { bestRank = r; best = m.key(); }
        }
        return best;
    }

    public int points() {
        int sum = 0;
        for (String code : tiers.values()) sum += Tiers.POINTS.getOrDefault(code.toUpperCase(), 0);
        return sum;
    }

    public int rgb() { return parseColor(color); }

    public static int parseColor(String hex) {
        try {
            String h = hex == null ? "" : hex.trim().replace("#", "");
            if (h.length() != 6) return 0xFFFFFF;
            return Integer.parseInt(h, 16);
        } catch (NumberFormatException e) {
            return 0xFFFFFF;
        }
    }

    public static boolean isValidColor(String hex) {
        return hex != null && hex.trim().matches("#?[0-9a-fA-F]{6}");
    }

    public static int lerp(int a, int b, double t) {
        int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }
}
