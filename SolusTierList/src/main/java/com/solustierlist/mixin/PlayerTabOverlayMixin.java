package com.solustierlist.mixin;

import com.solustierlist.RoleEntry;
import com.solustierlist.RoleManager;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tab list: "venzilmc ◆ HT1 [Owner]". */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {

    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void solustierlist$append(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        Component name = cir.getReturnValue();
        if (name == null) return;
        RoleEntry e = RoleManager.findInName(name.getString());
        if (e == null) return;
        Component tag = RoleManager.tierTag(e);
        if (tag == null && !e.hasRole()) return;
        MutableComponent out = name.copy();
        if (tag != null) out.append(" ").append(tag);
        if (e.hasRole()) out.append(" ").append(RoleManager.coloredRole(e, "[%s]"));
        cir.setReturnValue(out);
    }
}
