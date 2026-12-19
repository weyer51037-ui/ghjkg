package com.solustierlist.gui;

import com.solustierlist.RoleEntry;
import com.solustierlist.RemoteSync;
import com.solustierlist.RoleManager;
import com.solustierlist.RolePresets;
import com.solustierlist.Tiers;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Admin panel (Minecraft 26.x API: extractRenderState / GuiGraphicsExtractor).
 * Left: everyone in the list. Right: editor. Edits a private copy until Save.
 * Each gamemode button cycles: -- -> LT5 -> HT5 -> ... -> HT1 -> --
 * NOTE: in 26.x text colors are ARGB, so every text color needs the 0xFF alpha byte.
 */
public class AdminPanelScreen extends Screen {
    private static final int PW = 380, PH = 296;
    private static final int ROW_H = 18, VISIBLE_ROWS = 12;
    private static final int LIST_W = 134;
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFFAAAAAA;

    private final List<RoleEntry> working = new ArrayList<>();
    private int selected = -1, scroll = 0, presetIndex = 0;
    private boolean boldState, animState;
    private final String[] modeTier = new String[Tiers.MODES.size()];
    private String status = "";
    private int statusColor = 0xFFAAAAAA;

    private EditBox userField, roleField, colorField, color2Field, iconField, permField, regionField;
    private Button saveBtn, addBtn, removeBtn, boldBtn, animBtn, presetBtn;
    private final List<Button> modeBtns = new ArrayList<>();
    private int px, py;

    public AdminPanelScreen() {
        super(Component.literal("Solus Tier List - Admin Panel"));
        Arrays.fill(modeTier, "");
        reloadWorkingCopy();
    }

    private void reloadWorkingCopy() {
        working.clear();
        for (RoleEntry e : RoleManager.all()) working.add(e.copy());
        selected = working.isEmpty() ? -1 : 0;
        scroll = 0;
    }

    @Override
    protected void init() {
        px = (width - PW) / 2;
        py = (height - PH) / 2;
        int fx = px + 150, fw = 222;

        userField   = field(fx, py + 38,  fw,  "username", 16);
        roleField   = field(fx, py + 70,  fw,  "staff role (optional)", 24);
        colorField  = field(fx, py + 102, 108, "#RRGGBB", 7);
        color2Field = field(fx + 114, py + 102, 108, "gradient end (optional)", 7);
        iconField   = field(fx, py + 134, 36,  "icon", 2);
        permField   = field(fx, py + 166, fw,  "admin,edit_roles,open_panel", 200);
        regionField = field(fx, py + 198, 40,  "NA", 4);

        boldBtn = addRenderableWidget(Button.builder(Component.literal("Bold: off"), b -> {
            boldState = !boldState; refreshToggles();
        }).bounds(fx + 42, py + 133, 86, 20).build());
        animBtn = addRenderableWidget(Button.builder(Component.literal("Animated: off"), b -> {
            animState = !animState; refreshToggles();
        }).bounds(fx + 134, py + 133, 88, 20).build());

        modeBtns.clear();
        for (int i = 0; i < Tiers.MODES.size(); i++) {
            final int idx = i;
            Button b = addRenderableWidget(Button.builder(Component.literal(""), btn -> {
                modeTier[idx] = Tiers.next(modeTier[idx]); refreshToggles();
            }).bounds(fx + 46 + i * 44, py + 197, 42, 20).build());
            modeBtns.add(b);
        }

        presetBtn = addRenderableWidget(Button.builder(Component.literal("Preset >"), b -> applyPreset())
                .bounds(px + PW - 70, py + 4, 64, 16).build());

        int by = py + PH - 26, bw = 86;
        saveBtn   = addRenderableWidget(Button.builder(Component.literal("Save"), b -> save())
                .bounds(px + 8, by, bw, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reload"), b -> reload())
                .bounds(px + 8 + (bw + 6), by, bw, 20).build());
        addBtn    = addRenderableWidget(Button.builder(Component.literal("Add Role"), b -> addRole())
                .bounds(px + 8 + (bw + 6) * 2, by, bw, 20).build());
        removeBtn = addRenderableWidget(Button.builder(Component.literal("Remove Role"), b -> removeRole())
                .bounds(px + 8 + (bw + 6) * 3, by, bw, 20).build());

        boolean canEdit = RoleManager.canEdit() && !RemoteSync.enabled();
        saveBtn.active = addBtn.active = removeBtn.active = canEdit;
        boldBtn.active = animBtn.active = presetBtn.active = canEdit;
        modeBtns.forEach(b -> b.active = canEdit);
        for (EditBox f : List.of(userField, roleField, colorField, color2Field, iconField, permField, regionField))
            f.setEditable(canEdit);

        loadFieldsFromSelection();
        if (RemoteSync.enabled()) setStatus("Tiers are managed in Discord (/tier set). This panel is view-only.", 0xFFFFAA00);
        else if (!canEdit) setStatus("View only: you need the edit_roles permission to change anything.", 0xFFFFAA00);
    }

    private EditBox field(int x, int y, int w, String hint, int max) {
        EditBox f = new EditBox(this.font, x, y, w, 18, Component.literal(hint));
        f.setMaxLength(max);
        f.setHint(Component.literal(hint));
        addRenderableWidget(f);
        return f;
    }

    private void refreshToggles() {
        boldBtn.setMessage(Component.literal("Bold: " + (boldState ? "on" : "off")));
        animBtn.setMessage(Component.literal("Animated: " + (animState ? "on" : "off")));
        for (int i = 0; i < modeBtns.size(); i++) {
            Tiers.Mode m = Tiers.MODES.get(i);
            String code = modeTier[i];
            MutableComponent t = Component.literal(m.glyph() + " ");
            if (code.isEmpty()) t.append(Component.literal("--").withStyle(s -> s.withColor(0x777777)));
            else t.append(Component.literal(code).withStyle(s -> s.withColor(Tiers.color(code))));
            modeBtns.get(i).setMessage(t);
        }
    }

    // ---------- actions ----------

    private RoleEntry current() {
        return selected >= 0 && selected < working.size() ? working.get(selected) : null;
    }

    private void loadFieldsFromSelection() {
        RoleEntry e = current();
        boolean has = e != null;
        userField.setValue(has ? e.username : "");
        roleField.setValue(has ? e.roleName : "");
        colorField.setValue(has ? e.color : "");
        color2Field.setValue(has ? e.color2 : "");
        iconField.setValue(has ? e.icon : "");
        permField.setValue(has ? String.join(",", e.permissions) : "");
        regionField.setValue(has ? e.region : "");
        boldState = has && e.bold;
        animState = has && e.animated;
        for (int i = 0; i < modeTier.length; i++)
            modeTier[i] = has ? e.tiers.getOrDefault(Tiers.MODES.get(i).key(), "") : "";
        refreshToggles();
    }

    private static String normHex(String c) {
        String t = c.trim();
        return (t.startsWith("#") ? t : "#" + t).toUpperCase(Locale.ROOT);
    }

    /** Builds an entry from the current field values (used for commit and live preview). */
    private RoleEntry fromFields() {
        RoleEntry e = new RoleEntry();
        e.username = userField.getValue().trim();
        e.roleName = roleField.getValue().trim();
        e.color = RoleEntry.isValidColor(colorField.getValue()) ? normHex(colorField.getValue()) : "#FFFFFF";
        e.color2 = RoleEntry.isValidColor(color2Field.getValue()) ? normHex(color2Field.getValue()) : "";
        e.icon = iconField.getValue().trim();
        e.bold = boldState;
        e.animated = animState;
        e.region = regionField.getValue().trim().toUpperCase(Locale.ROOT);
        e.permissions = Arrays.stream(permField.getValue().split(","))
                .map(s -> s.trim().toLowerCase(Locale.ROOT)).filter(s -> !s.isEmpty())
                .distinct().collect(Collectors.toCollection(ArrayList::new));
        Map<String, String> t = new LinkedHashMap<>();
        for (int i = 0; i < modeTier.length; i++)
            if (!modeTier[i].isEmpty()) t.put(Tiers.MODES.get(i).key(), modeTier[i]);
        e.tiers = t;
        return e;
    }

    private boolean commitFields() {
        RoleEntry e = current();
        if (e == null || !RoleManager.canEdit()) return true;
        if (!userField.getValue().trim().matches("[A-Za-z0-9_]{1,16}")) { setStatus("Invalid username (1-16 letters/digits/_).", 0xFFFF5555); return false; }
        String c = colorField.getValue().trim();
        if (!c.isEmpty() && !RoleEntry.isValidColor(c)) { setStatus("Invalid color. Use #RRGGBB.", 0xFFFF5555); return false; }
        String c2 = color2Field.getValue().trim();
        if (!c2.isEmpty() && !RoleEntry.isValidColor(c2)) { setStatus("Invalid gradient color. Use #RRGGBB or leave empty.", 0xFFFF5555); return false; }
        RoleEntry n = fromFields();
        e.username = n.username; e.roleName = n.roleName; e.color = n.color; e.color2 = n.color2;
        e.icon = n.icon; e.bold = n.bold; e.animated = n.animated; e.permissions = n.permissions;
        e.region = n.region; e.tiers = n.tiers;
        return true;
    }

    private void select(int index) {
        if (!commitFields()) return;
        selected = index;
        loadFieldsFromSelection();
    }

    private void applyPreset() {
        if (current() == null) return;
        RolePresets.Preset p = RolePresets.ALL.get(presetIndex % RolePresets.ALL.size());
        presetIndex++;
        roleField.setValue(p.roleName());
        colorField.setValue(p.color());
        color2Field.setValue(p.color2());
        iconField.setValue(p.icon());
        boldState = p.bold();
        animState = p.animated();
        refreshToggles();
        setStatus("Applied staff role look: " + p.roleName() + ". Press Save to keep it.", 0xFF55FF55);
    }

    private void addRole() {
        if (!RoleManager.canEdit() || !commitFields()) return;
        working.add(new RoleEntry("new_user", "", "#BBBBBB", List.of()));
        selected = working.size() - 1;
        scroll = Math.max(0, working.size() - VISIBLE_ROWS);
        loadFieldsFromSelection();
        setStatus("New player added. Set a username and tiers, then Save.", 0xFF55FF55);
    }

    private void removeRole() {
        if (!RoleManager.canEdit() || current() == null) return;
        working.remove(selected);
        selected = Math.min(selected, working.size() - 1);
        loadFieldsFromSelection();
        setStatus("Removed. Press Save to apply.", 0xFFFFAA00);
    }

    private void save() {
        if (!RoleManager.canEdit() || !commitFields()) return;
        boolean someoneCanEdit = working.stream().anyMatch(e ->
                e.permissions.contains(RoleManager.PERM_ADMIN) || e.permissions.contains(RoleManager.PERM_EDIT));
        if (!someoneCanEdit) { setStatus("Refused: at least one person must keep edit_roles/admin.", 0xFFFF5555); return; }
        RoleManager.setAll(working);
        RoleManager.save();
        reloadWorkingCopy();
        loadFieldsFromSelection();
        setStatus("Saved " + working.size() + " players to roles.json.", 0xFF55FF55);
    }

    private void reload() {
        RoleManager.load();
        reloadWorkingCopy();
        loadFieldsFromSelection();
        setStatus("Reloaded from disk.", 0xFF55FF55);
    }

    private void setStatus(String s, int argb) { status = s; statusColor = argb; }

    // ---------- input ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int lx = px + 8, ly = py + 26;
        if (mx >= lx && mx < lx + LIST_W && my >= ly && my < ly + ROW_H * VISIBLE_ROWS) {
            int idx = scroll + (int) ((my - ly) / ROW_H);
            if (idx < working.size()) { select(idx); return true; }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        scroll = Math.max(0, Math.min(Math.max(0, working.size() - VISIBLE_ROWS), scroll - (int) Math.signum(vAmount)));
        return true;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    // ---------- drawing ----------

    /** Our own panel instead of the vanilla blurred background. */
    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xA0000000);
        g.fill(px - 1, py - 1, px + PW + 1, py + PH + 1, 0xFF555555);
        g.fill(px, py, px + PW, py + PH, 0xFF1E1E24);
        g.fill(px, py, px + PW, py + 22, 0xFF272733);
        g.fill(px + 6, py + 24, px + 144, py + 26 + ROW_H * VISIBLE_ROWS + 2, 0xFF121216);
        g.fill(px + 146, py + 26, px + 147, py + PH - 32, 0xFF3A3A44);
        g.fill(px + 150, py + 230, px + PW - 8, py + 254, 0xFF121216);   // preview box
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);

        g.text(this.font, "Solus Tier List", px + 8, py + 7, WHITE, true);

        // left: everyone, showing staff role or best tier
        int lx = px + 8, ly = py + 26;
        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int idx = scroll + i;
            if (idx >= working.size()) break;
            RoleEntry e = working.get(idx);
            int y = ly + i * ROW_H;
            if (idx == selected) g.fill(lx - 2, y, lx + LIST_W, y + ROW_H - 1, 0xFF33384A);
            else if (mouseX >= lx && mouseX < lx + LIST_W && mouseY >= y && mouseY < y + ROW_H)
                g.fill(lx - 2, y, lx + LIST_W, y + ROW_H - 1, 0xFF262A36);
            g.text(this.font, this.font.plainSubstrByWidth(e.username, 60), lx, y + 5, WHITE, false);
            Component right = e.hasRole() ? RoleManager.coloredRole(e, "%s") : RoleManager.tierTag(e);
            if (right != null && 66 + this.font.width(right) <= LIST_W)
                g.text(this.font, right, lx + 66, y + 5, WHITE, false);
        }

        int fx = px + 150;
        g.text(this.font, "Username", fx, py + 28, GREY, false);
        g.text(this.font, "Staff role (leave empty for none)", fx, py + 60, GREY, false);
        g.text(this.font, "Color", fx, py + 92, GREY, false);
        g.text(this.font, "Gradient end", fx + 114, py + 92, GREY, false);
        g.text(this.font, "Icon / style", fx, py + 124, GREY, false);
        g.text(this.font, "Permissions (comma separated)", fx, py + 156, GREY, false);
        g.text(this.font, "Region", fx, py + 188, GREY, false);
        g.text(this.font, "Tiers (click to cycle)", fx + 46, py + 188, GREY, false);

        // live preview of the nametag and tab list
        RoleEntry p = fromFields();
        String name = p.username.isEmpty() ? "player" : p.username;
        g.text(this.font, "Preview", fx, py + 220, GREY, false);
        MutableComponent over = Component.empty();
        if (p.hasRole()) over.append(RoleManager.coloredRole(p, "%s")).append(Component.literal(" \u2022 ").withStyle(s -> s.withColor(0xAAAAAA)));
        Component tag = RoleManager.tierTag(p);
        if (tag != null) over.append(tag).append(Component.literal(" | ").withStyle(s -> s.withColor(0x666666)));
        over.append(Component.literal(name));
        g.text(this.font, over, fx + 6, py + 234, WHITE, true);
        MutableComponent tab = Component.literal(name);
        if (tag != null) tab.append(" ").append(tag);
        if (p.hasRole()) tab.append(" ").append(RoleManager.coloredRole(p, "[%s]"));
        g.text(this.font, tab, fx + 6, py + 244, WHITE, true);

        g.text(this.font, this.font.plainSubstrByWidth(status, PW - 16), px + 8, py + PH - 40, statusColor, false);
    }
}
