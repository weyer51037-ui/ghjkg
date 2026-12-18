package com.solustierlist.mixin;

import com.solustierlist.RoleEntry;
import com.solustierlist.RoleManager;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tab list: "venzilmc [Owner]". */
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {

    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void solustierlist$appendRole(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        Text name = cir.getReturnValue();
        if (name == null) return;
        RoleEntry role = RoleManager.findInName(name.getString());
        if (role == null) return;
        cir.setReturnValue(name.copy().append(" ").append(RoleManager.coloredRole(role, "[%s]")));
    }
}
