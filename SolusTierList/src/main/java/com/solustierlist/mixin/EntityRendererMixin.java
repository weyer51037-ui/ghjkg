package com.solustierlist.mixin;

import com.solustierlist.RoleEntry;
import com.solustierlist.RoleManager;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Rewrites every nametag label before it is drawn.
 * Result: "Owner • venzilmc" with the role in its configured color.
 * Non-player labels (mobs, armor stands) are untouched because only
 * names found in roles.json match.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @ModifyVariable(method = "renderLabelIfPresent", at = @At("HEAD"), argsOnly = true)
    private Text solustierlist$addRole(Text original) {
        if (original == null) return null;
        String plain = original.getString();
        if (plain.contains("\u2022")) return original; // already decorated
        RoleEntry role = RoleManager.findInName(plain);
        if (role == null) return original;
        return Text.empty()
                .append(RoleManager.coloredRole(role, "%s"))
                .append(Text.literal(" \u2022 ").formatted(Formatting.GRAY))
                .append(original);
    }
}
