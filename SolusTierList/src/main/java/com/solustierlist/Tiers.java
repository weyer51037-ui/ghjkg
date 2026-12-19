package com.solustierlist;

import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

/** Gamemodes, tier codes (LT5 lowest ... HT1 highest), their colors and points. */
public final class Tiers {
    private Tiers() {}

    /** key is what roles.json uses; glyph is the in-game symbol (the website uses pixel icons). */
    public record Mode(String key, String name, String glyph) {}

    public static final List<Mode> MODES = List.of(
            new Mode("crystal",   "Crystal",    "\u25C6"),  // ender crystal
            new Mode("sword",     "Sword",      "\u2694"),  // diamond sword
            new Mode("uhc",       "UHC",        "\u2665"),  // shield / uhc
            new Mode("spearmace", "Spear Mace", "\u2692")   // netherite spear
    );

    /** Lowest first. Index + 1 is the rank used for "highest tier". */
    public static final List<String> ORDER =
            List.of("LT5", "HT5", "LT4", "HT4", "LT3", "HT3", "LT2", "HT2", "LT1", "HT1");

    private static final Map<String, Integer> COLORS = Map.of(
            "HT1", 0xFFD24A, "LT1", 0xF0B429,
            "HT2", 0xFF8A4C, "LT2", 0xE86A3C,
            "HT3", 0xC77DFF, "LT3", 0x9D6BFF,
            "HT4", 0x4DA3FF, "LT4", 0x3B82D6,
            "HT5", 0x8E9AAF, "LT5", 0x6B7280);

    public static final Map<String, Integer> POINTS = Map.of(
            "HT1", 60, "LT1", 45, "HT2", 30, "LT2", 20, "HT3", 10,
            "LT3", 6, "HT4", 4, "LT4", 3, "HT5", 2, "LT5", 1);

    public static Mode mode(String key) {
        for (Mode m : MODES) if (m.key().equals(key)) return m;
        return null;
    }

    /** 0 = no tier, 1 = LT5 ... 10 = HT1. */
    public static int rank(String code) {
        return code == null ? 0 : ORDER.indexOf(code.toUpperCase()) + 1;
    }

    public static int color(String code) {
        return COLORS.getOrDefault(code == null ? "" : code.toUpperCase(), 0xFFFFFF);
    }

    /** Next code when clicking a button: none -> LT5 -> HT5 -> ... -> HT1 -> none. */
    public static String next(String code) {
        int r = rank(code);
        return r >= ORDER.size() ? "" : ORDER.get(r);
    }

    /** Colored "glyph CODE" text, e.g. "◆ HT1". */
    public static Component tag(String modeKey, String code) {
        Mode m = mode(modeKey);
        String glyph = m == null ? "" : m.glyph() + " ";
        return Component.literal(glyph + code.toUpperCase())
                .setStyle(Style.EMPTY.withColor(color(code)).withBold(true));
    }
}
