package com.solustierlist.mixin;

import com.solustierlist.RoleEntry;
import com.solustierlist.RoleManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nametag: "♛ Owner • ◆ HT1 | venzilmc".
 * Runs after the game fills in the render state, and rewrites state.nameTag.
 * Staff role only shows for staff, tier only for tested players.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void solustierlist$decorate(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
        Component original = state.nameTag;
        if (original == null) return;
        String plain = original.getString();
        if (plain.contains("\u2022") || plain.contains(" | ")) return; // already decorated
        RoleEntry e = RoleManager.findInName(plain);
        if (e == null) return;

        MutableComponent out = Component.empty();
        boolean changed = false;
        if (e.hasRole()) {
            out.append(RoleManager.coloredRole(e, "%s"))
               .append(Component.literal(" \u2022 ").withStyle(ChatFormatting.GRAY));
            changed = true;
        }
        Component tag = RoleManager.tierTag(e);
        if (tag != null) {
            out.append(tag).append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY));
            changed = true;
        }
        if (changed) state.nameTag = out.append(original);
    }
}
