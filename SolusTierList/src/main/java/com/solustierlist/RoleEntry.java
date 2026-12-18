package com.solustierlist;

import java.util.ArrayList;
import java.util.List;

/**
 * One tier in roles.json. Field names match the JSON keys.
 * The four visual fields are optional, so older files still load.
 */
public class RoleEntry {
    public String username = "";
    public String roleName = "Member";
    public String color = "#FFFFFF";
    public List<String> permissions = new ArrayList<>();

    // ---- visual style (all optional) ----
    /** Second color. If set, the tier text is a gradient from color -> color2. */
    public String color2 = "";
    /** Symbol shown before the tier name, e.g. a crown or star. */
    public String icon = "";
    public boolean bold = false;
    /** If true (and color2 is set) the gradient ripples. Overhead and tab list only. */
    public boolean animated = false;

    public RoleEntry() {}

    public RoleEntry(String username, String roleName, String color, List<String> permissions) {
        this.username = username;
        this.roleName = roleName;
        this.color = color;
        this.permissions = new ArrayList<>(permissions);
    }

    public RoleEntry copy() {
        RoleEntry e = new RoleEntry(username, roleName, color, permissions);
        e.color2 = color2;
        e.icon = icon;
        e.bold = bold;
        e.animated = animated;
        return e;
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
