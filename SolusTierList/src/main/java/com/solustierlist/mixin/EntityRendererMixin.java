package com.solustierlist.mixin;

import com.solustierlist.RoleEntry;
import com.solustierlist.RoleManager;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Nametag: "♛ Owner • ◆ HT1 | venzilmc".
 * The staff role part only appears for staff, the tier part only for tested players.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @ModifyVariable(method = "renderLabelIfPresent", at = @At("HEAD"), argsOnly = true)
    private Text solustierlist$decorate(Text original) {
        if (original == null) return null;
        String plain = original.getString();
        if (plain.contains("\u2022") || plain.contains(" | ")) return original; // already decorated
        RoleEntry e = RoleManager.findInName(plain);
        if (e == null) return original;

        MutableText out = Text.empty();
        boolean changed = false;
        if (e.hasRole()) {
            out.append(RoleManager.coloredRole(e, "%s")).append(Text.literal(" \u2022 ").formatted(Formatting.GRAY));
            changed = true;
        }
        Text tag = RoleManager.tierTag(e);
        if (tag != null) {
            out.append(tag).append(Text.literal(" | ").formatted(Formatting.DARK_GRAY));
            changed = true;
        }
        return changed ? out.append(original) : original;
    }
}
