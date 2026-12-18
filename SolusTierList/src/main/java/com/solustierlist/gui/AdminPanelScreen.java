package com.solustierlist.gui;

import com.solustierlist.RoleEntry;
import com.solustierlist.RoleManager;
import com.solustierlist.RolePresets;
import com.solustierlist.Tiers;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Admin panel. Left: everyone in the list. Right: editor.
 * Edits a private copy; nothing is live until Save.
 * Each gamemode button cycles: -- -> LT5 -> HT5 -> ... -> HT1 -> --
 */
public class AdminPanelScreen extends Screen {
    private static final int PW = 380, PH = 296;
    private static final int ROW_H = 18, VISIBLE_ROWS = 12;
    private static final int LIST_W = 134;

    private final List<RoleEntry> working = new ArrayList<>();
    private int selected = -1, scroll = 0, presetIndex = 0;
    private boolean boldState, animState;
    private final String[] modeTier = new String[Tiers.MODES.size()];
    private String status = "";
    private int statusColor = 0xAAAAAA;

    private TextFieldWidget userField, roleField, colorField, color2Field, iconField, permField, regionField;
    private ButtonWidget saveBtn, addBtn, removeBtn, boldBtn, animBtn, presetBtn;
    private final List<ButtonWidget> modeBtns = new ArrayList<>();
    private int px, py;

    public AdminPanelScreen() {
        super(Text.literal("Solus Tier List - Admin Panel"));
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

        boldBtn = addDrawableChild(ButtonWidget.builder(Text.literal("Bold: off"), b -> {
            boldState = !boldState; refreshToggles();
        }).dimensions(fx + 42, py + 133, 86, 20).build());
        animBtn = addDrawableChild(ButtonWidget.builder(Text.literal("Animated: off"), b -> {
            animState = !animState; refreshToggles();
        }).dimensions(fx + 134, py + 133, 88, 20).build());

        // one button per gamemode; click cycles the tier
        modeBtns.clear();
        for (int i = 0; i < Tiers.MODES.size(); i++) {
            final int idx = i;
            ButtonWidget b = addDrawableChild(ButtonWidget.builder(Text.literal(""), btn -> {
                modeTier[idx] = Tiers.next(modeTier[idx]); refreshToggles();
            }).dimensions(fx + 46 + i * 44, py + 197, 42, 20).build());
            modeBtns.add(b);
        }

        presetBtn = addDrawableChild(ButtonWidget.builder(Text.literal("Preset >"), b -> applyPreset())
                .dimensions(px + PW - 70, py + 4, 64, 16).build());

        int by = py + PH - 26, bw = 86;
        saveBtn   = addDrawableChild(ButtonWidget.builder(Text.literal("Save"), b -> save())
                .dimensions(px + 8, by, bw, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reload"), b -> reload())
                .dimensions(px + 8 + (bw + 6), by, bw, 20).build());
        addBtn    = addDrawableChild(ButtonWidget.builder(Text.literal("Add Role"), b -> addRole())
                .dimensions(px + 8 + (bw + 6) * 2, by, bw, 20).build());
        removeBtn = addDrawableChild(ButtonWidget.builder(Text.literal("Remove Role"), b -> removeRole())
                .dimensions(px + 8 + (bw + 6) * 3, by, bw, 20).build());

        boolean canEdit = RoleManager.canEdit();
        saveBtn.active = addBtn.active = removeBtn.active = canEdit;
        boldBtn.active = animBtn.active = presetBtn.active = canEdit;
        modeBtns.forEach(b -> b.active = canEdit);
        for (TextFieldWidget f : List.of(userField, roleField, colorField, color2Field, iconField, permField, regionField))
            f.setEditable(canEdit);

        loadFieldsFromSelection();
        if (!canEdit) setStatus("View only: you need the edit_roles permission to change anything.", 0xFFAA00);
    }

    private TextFieldWidget field(int x, int y, int w, String hint, int max) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 18, Text.literal(hint));
        f.setMaxLength(max);
        f.setPlaceholder(Text.literal(hint));
        addDrawableChild(f);
        return f;
    }

    private void refreshToggles() {
        boldBtn.setMessage(Text.literal("Bold: " + (boldState ? "on" : "off")));
        animBtn.setMessage(Text.literal("Animated: " + (animState ? "on" : "off")));
        for (int i = 0; i < modeBtns.size(); i++) {
            Tiers.Mode m = Tiers.MODES.get(i);
            String code = modeTier[i];
            MutableText t = Text.literal(m.glyph() + " ");
            if (code.isEmpty()) t.append(Text.literal("--").styled(s -> s.withColor(0x777777)));
            else t.append(Text.literal(code).styled(s -> s.withColor(Tiers.color(code))));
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
        userField.setText(has ? e.username : "");
        roleField.setText(has ? e.roleName : "");
        colorField.setText(has ? e.color : "");
        color2Field.setText(has ? e.color2 : "");
        iconField.setText(has ? e.icon : "");
        permField.setText(has ? String.join(",", e.permissions) : "");
        regionField.setText(has ? e.region : "");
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
        e.username = userField.getText().trim();
        e.roleName = roleField.getText().trim();
        e.color = RoleEntry.isValidColor(colorField.getText()) ? normHex(colorField.getText()) : "#FFFFFF";
        e.color2 = RoleEntry.isValidColor(color2Field.getText()) ? normHex(color2Field.getText()) : "";
        e.icon = iconField.getText().trim();
        e.bold = boldState;
        e.animated = animState;
        e.region = regionField.getText().trim().toUpperCase(Locale.ROOT);
        e.permissions = Arrays.stream(permField.getText().split(","))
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
        if (!userField.getText().trim().matches("[A-Za-z0-9_]{1,16}")) { setStatus("Invalid username (1-16 letters/digits/_).", 0xFF5555); return false; }
        String c = colorField.getText().trim();
        if (!c.isEmpty() && !RoleEntry.isValidColor(c)) { setStatus("Invalid color. Use #RRGGBB.", 0xFF5555); return false; }
        String c2 = color2Field.getText().trim();
        if (!c2.isEmpty() && !RoleEntry.isValidColor(c2)) { setStatus("Invalid gradient color. Use #RRGGBB or leave empty.", 0xFF5555); return false; }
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
        roleField.setText(p.roleName());
        colorField.setText(p.color());
        color2Field.setText(p.color2());
        iconField.setText(p.icon());
        boldState = p.bold();
        animState = p.animated();
        refreshToggles();
        setStatus("Applied staff role look: " + p.roleName() + ". Press Save to keep it.", 0x55FF55);
    }

    private void addRole() {
        if (!RoleManager.canEdit() || !commitFields()) return;
        working.add(new RoleEntry("new_user", "", "#BBBBBB", List.of()));
        selected = working.size() - 1;
        scroll = Math.max(0, working.size() - VISIBLE_ROWS);
        loadFieldsFromSelection();
        setStatus("New player added. Set a username and tiers, then Save.", 0x55FF55);
    }

    private void removeRole() {
        if (!RoleManager.canEdit() || current() == null) return;
        working.remove(selected);
        selected = Math.min(selected, working.size() - 1);
        loadFieldsFromSelection();
        setStatus("Removed. Press Save to apply.", 0xFFAA00);
    }

    private void save() {
        if (!RoleManager.canEdit() || !commitFields()) return;
        boolean someoneCanEdit = working.stream().anyMatch(e ->
                e.permissions.contains(RoleManager.PERM_ADMIN) || e.permissions.contains(RoleManager.PERM_EDIT));
        if (!someoneCanEdit) { setStatus("Refused: at least one person must keep edit_roles/admin.", 0xFF5555); return; }
        RoleManager.setAll(working);
        RoleManager.save();
        reloadWorkingCopy();
        loadFieldsFromSelection();
        setStatus("Saved " + working.size() + " players to roles.json.", 0x55FF55);
    }

    private void reload() {
        RoleManager.load();
        reloadWorkingCopy();
        loadFieldsFromSelection();
        setStatus("Reloaded from disk.", 0x55FF55);
    }

    private void setStatus(String s, int color) { status = s; statusColor = color; }

    // ---------- input ----------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int lx = px + 8, ly = py + 26;
        if (mx >= lx && mx < lx + LIST_W && my >= ly && my < ly + ROW_H * VISIBLE_ROWS) {
            int idx = scroll + (int) ((my - ly) / ROW_H);
            if (idx < working.size()) { select(idx); return true; }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        scroll = Math.max(0, Math.min(Math.max(0, working.size() - VISIBLE_ROWS), scroll - (int) Math.signum(vAmount)));
        return true;
    }

    // ---------- drawing ----------

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xA0000000);
        ctx.fill(px - 1, py - 1, px + PW + 1, py + PH + 1, 0xFF555555);
        ctx.fill(px, py, px + PW, py + PH, 0xFF1E1E24);
        ctx.fill(px, py, px + PW, py + 22, 0xFF272733);
        ctx.fill(px + 6, py + 24, px + 144, py + 26 + ROW_H * VISIBLE_ROWS + 2, 0xFF121216);
        ctx.fill(px + 146, py + 26, px + 147, py + PH - 32, 0xFF3A3A44);
        ctx.fill(px + 150, py + 230, px + PW - 8, py + 254, 0xFF121216);   // preview box
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        ctx.drawText(textRenderer, "Solus Tier List", px + 8, py + 7, 0xFFFFFF, true);

        // left: everyone, showing staff role or best tier
        int lx = px + 8, ly = py + 26;
        ctx.enableScissor(lx - 2, ly, lx + LIST_W, ly + ROW_H * VISIBLE_ROWS);
        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int idx = scroll + i;
            if (idx >= working.size()) break;
            RoleEntry e = working.get(idx);
            int y = ly + i * ROW_H;
            if (idx == selected) ctx.fill(lx - 2, y, lx + LIST_W, y + ROW_H - 1, 0xFF33384A);
            else if (mouseX >= lx && mouseX < lx + LIST_W && mouseY >= y && mouseY < y + ROW_H)
                ctx.fill(lx - 2, y, lx + LIST_W, y + ROW_H - 1, 0xFF262A36);
            ctx.drawText(textRenderer, e.username, lx, y + 5, 0xFFFFFF, false);
            Text right = e.hasRole() ? RoleManager.coloredRole(e, "%s") : RoleManager.tierTag(e);
            if (right != null) ctx.drawText(textRenderer, right, lx + 66, y + 5, 0xFFFFFF, false);
        }
        ctx.disableScissor();

        int fx = px + 150, lc = 0xAAAAAA;
        ctx.drawText(textRenderer, "Username", fx, py + 28, lc, false);
        ctx.drawText(textRenderer, "Staff role (leave empty for none)", fx, py + 60, lc, false);
        ctx.drawText(textRenderer, "Color", fx, py + 92, lc, false);
        ctx.drawText(textRenderer, "Gradient end", fx + 114, py + 92, lc, false);
        ctx.drawText(textRenderer, "Icon / style", fx, py + 124, lc, false);
        ctx.drawText(textRenderer, "Permissions (comma separated)", fx, py + 156, lc, false);
        ctx.drawText(textRenderer, "Region", fx, py + 188, lc, false);
        ctx.drawText(textRenderer, "Tiers (click to cycle)", fx + 46, py + 188, lc, false);

        // live preview of the nametag and tab list
        RoleEntry p = fromFields();
        String name = p.username.isEmpty() ? "player" : p.username;
        ctx.drawText(textRenderer, "Preview", fx, py + 220, lc, false);
        MutableText over = Text.empty();
        if (p.hasRole()) over.append(RoleManager.coloredRole(p, "%s")).append(Text.literal(" \u2022 ").styled(s -> s.withColor(0xAAAAAA)));
        Text tag = RoleManager.tierTag(p);
        if (tag != null) over.append(tag).append(Text.literal(" | ").styled(s -> s.withColor(0x666666)));
        over.append(Text.literal(name));
        ctx.drawText(textRenderer, over, fx + 6, py + 234, 0xFFFFFF, true);
        MutableText tab = Text.literal(name);
        if (tag != null) tab.append(" ").append(tag);
        if (p.hasRole()) tab.append(" ").append(RoleManager.coloredRole(p, "[%s]"));
        ctx.drawText(textRenderer, tab, fx + 6, py + 244, 0xFFFFFF, true);

        ctx.drawText(textRenderer, textRenderer.trimToWidth(status, PW - 16), px + 8, py + PH - 40, 0xFF000000 | statusColor, false);
    }

    @Override
    public boolean shouldPause() { return false; }
}
