package com.solustierlist;

import java.util.List;

/** Ready-made tier looks for the panel's "Preset" button. */
public final class RolePresets {
    private RolePresets() {}

    public record Preset(String roleName, String color, String color2, String icon, boolean bold, boolean animated) {}

    public static final List<Preset> ALL = List.of(
            new Preset("Owner",  "#FF3B3B", "#FFB000", "\u265B", true,  true),
            new Preset("Admin",  "#FF5555", "#AA0000", "\u2726", true,  false),
            new Preset("Mod",    "#55AAFF", "#7B5CFF", "\u2727", true,  false),
            new Preset("Helper", "#55FF99", "#00AA66", "\u271A", false, false),
            new Preset("VIP",    "#FFD700", "#FF9F1A", "\u2605", true,  true),
            new Preset("Member", "#BBBBBB", "",        "",       false, false)
    );
}
